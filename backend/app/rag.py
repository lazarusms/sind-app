"""RAG do Sind: retriever k=3 → ChatPromptTemplate → ChatGroq → JsonOutputParser (Colab da aula),
seguido de um pós-processamento determinístico que garante os Princípios I, III e IV.
"""

import logging
import re
import time
import unicodedata

from langchain_core.documents import Document
from pydantic import ValidationError

from app import config, demo
from app.documentos import POR_ID, data_br
from app.indice import artigo_pai, carregar, catalogo_contagens
from app.modelos import (
    Alteracao,
    Fonte,
    FonteLLM,
    LocalProcurado,
    Resposta,
    Resultado,
    SaidaLLM,
)
from app.prompts import PROMPT_RAG

log = logging.getLogger("sind.rag")


# ---------------------------------------------------------------- contexto para o prompt


def ordenar_por_data(docs: list[Document]) -> list[Document]:
    """Mais recente primeiro (Princípio IV); empate mantém a ordem de similaridade."""
    return sorted(docs, key=lambda d: d.metadata["data"], reverse=True)


def formatar_contexto(docs: list[Document]) -> str:
    partes = []
    for i, d in enumerate(docs, start=1):
        m = d.metadata
        refs = ", ".join(m.get("refs") or [m.get("ref", "")])
        partes.append(
            f"[T{i} · {m['documento']} · {refs} · p. {m['pagina']} · {data_br(m['data'])}]\n"
            f"{d.page_content}"
        )
    return "\n\n".join(partes)


# ---------------------------------------------------------------- motor (retriever + LLM)


class MotorRAG:
    """Retriever + cadeia LCEL. Separado do pós-processamento para os testes trocarem por fakes."""

    def __init__(self):
        self._llm_cadeia = None

    def recuperar(self, pergunta: str) -> list[Document]:
        retriever = carregar().as_retriever(search_kwargs={"k": config.K})
        return retriever.invoke(pergunta)

    def _cadeia(self):
        if self._llm_cadeia is None:
            from langchain_core.output_parsers import JsonOutputParser
            from langchain_core.runnables import RunnablePassthrough
            from langchain_groq import ChatGroq

            extra = {"reasoning_format": "parsed"} if demo.ATIVO else {}  # R15: só no modo demo
            llm = ChatGroq(
                model=config.GROQ_MODEL,
                temperature=0.1,
                max_tokens=1200,
                timeout=30,
                max_retries=1,
                reasoning_effort="low",
                **extra,
            )
            # LCEL: prompt | modelo | parser (como no Colab); a mensagem crua segue junto
            # só para o modo demo mostrar tokens e raciocínio.
            self._llm_cadeia = (
                PROMPT_RAG | llm | {"saida": JsonOutputParser(), "msg": RunnablePassthrough()}
            )
        return self._llm_cadeia

    def gerar(self, pergunta: str, docs: list[Document]) -> dict:
        r = self._cadeia().invoke({"contexto": formatar_contexto(docs), "pergunta": pergunta})
        self.ultima_msg = r["msg"]
        return r["saida"]


# ---------------------------------------------------------------- pós-processamento


def _norm(s: str) -> str:
    return re.sub(r"\s+", " ", s).strip()


def _chave(s: str) -> str:
    s = unicodedata.normalize("NFD", s.lower())
    s = "".join(c for c in s if unicodedata.category(c) != "Mn")
    return re.sub(r"[^a-z0-9]", "", s)


def _slug(ref: str) -> str:
    s = unicodedata.normalize("NFD", ref.lower())
    s = "".join(c for c in s if unicodedata.category(c) != "Mn")
    s = s.replace("§", "par").replace("º", "")
    s = re.sub(r"paragrafo unico", "par-unico", s)
    return re.sub(r"[^a-z0-9]+", "-", s).strip("-")


def _escolher_segmento(doc: Document, f: FonteLLM) -> dict:
    segmentos = doc.metadata.get("segmentos") or [
        {"ref": doc.metadata["ref"], "texto": _norm(doc.page_content)}
    ]
    grifo = _chave(f.grifo)
    if grifo:
        for s in segmentos:
            if grifo in _chave(s["texto"]):
                return s
    if f.artigo:
        alvo = _chave(f.artigo)
        for s in segmentos:
            if _chave(s["ref"]) == alvo:
                return s
        for s in segmentos:
            if _chave(artigo_pai(s["ref"])) == _chave(artigo_pai(f.artigo)):
                return s
    uteis = [s for s in segmentos if s["ref"] not in ("Preâmbulo", "Abertura")]
    return (uteis or segmentos)[0]


RE_VALOR = re.compile(r"\d+\s*h|\d+\s*horas|\d+ \(|\d+%")


def corrigir_grifo(trecho: str, grifo: str, abertura: str = "") -> str:
    """FR-012a: o grifo precisa ser pedaço literal do trecho."""
    g = _norm(grifo)
    if g and g in trecho:
        return g
    # mesmo texto com diferença só de espaços/quebras → acha a forma literal no trecho
    if g:
        padrao = r"\s+".join(re.escape(p) for p in g.split(" "))
        m = re.search(padrao, trecho, flags=re.IGNORECASE)
        if m:
            return m.group(0)
    frases = [f.strip() for f in re.split(r"(?<=[.;:])\s+", trecho) if f.strip()]
    valores = [v.replace(" ", "") for v in RE_VALOR.findall(abertura)]
    for frase in frases:
        if valores and any(v in frase.replace(" ", "") for v in valores):
            return frase
    return trecho


def _fonte(doc: Document, seg: dict, grifo: str, abertura: str) -> Fonte:
    m = doc.metadata
    trecho = _norm(seg["texto"])
    return Fonte(
        id=f"{m['doc_id']}-{_slug(seg['ref'])}",
        documento=m["documento"],
        artigo=seg["ref"],
        pagina=int(m["pagina"]),
        atualizadoEm=data_br(m["data"]),
        trecho=trecho,
        grifo=corrigir_grifo(trecho, grifo, abertura),
        documentoId=m["doc_id"],
    )


# --- Princípio IV: ata posterior que altera um artigo

RE_ALTERA = re.compile(
    r"altera[çc][ãa]o d[oa] (Art\. \d+º?)(?:, (§ \d+º))?,? d[oa] ([^,]+?)(?:,|\s+que)"
)
RE_ANTES = re.compile(r"que (?:previa|permitia)[^.]*?(\d{1,2}h às \d{1,2}h)")


RE_VALORES = re.compile(r"\d+\s*h\b|\d+\s*horas?|\d+\s*dias?|\d+\s*%|R\$\s*[\d.,]+")


def _valores(texto: str) -> set[str]:
    return {v.replace(" ", "").lower() for v in RE_VALORES.findall(texto)}


def valor_alterado(resposta: str, texto_ata: str, antes: str) -> bool:
    """A resposta cita um valor que está na redação nova da ata e não estava no valor anterior?"""
    citados = _valores(resposta)
    return bool(citados & (_valores(texto_ata) - _valores(antes)))


def _alteracoes(docs: list[Document]) -> list[dict]:
    """Itens de ata entre os trechos recuperados que alteram um artigo de outro documento."""
    achadas = []
    for d in docs:
        if d.metadata["tipo"] != "ata":
            continue
        for seg in d.metadata.get("segmentos") or []:
            m = RE_ALTERA.search(seg["texto"])
            if not m:
                continue
            antes = RE_ANTES.search(seg["texto"])
            achadas.append(
                {
                    "doc": d,
                    "seg": seg,
                    "artigo": m.group(1),
                    "documento_alterado": m.group(3).strip(),
                    "antes": antes.group(1) if antes else "",
                }
            )
    return achadas


# --- Princípio III: dados pessoais

RE_PESSOAIS = [
    # unidade = (bloco X) + apto/apartamento/unidade + número; "bloco B" sozinho fica (FR-012)
    re.compile(
        r"\b(?:(?:bloco|bl\.?)\s*[A-Z]\b,?\s*)?(?:apto|apartamento|ap\.?|unidade)\s*\d+\w*",
        re.IGNORECASE,
    ),
    re.compile(r"\(?\d{2}\)?\s?9?\d{4}-?\d{4}"),
]
RE_NOMES_ATA = re.compile(
    r"(?:presidida|secretariada) (?:pel[oa]|por) (?:síndic[oa] )?"
    r"([A-ZÁÉÍÓÚÂÊÔ][a-záéíóúâêôãõç]+(?: [A-ZÁÉÍÓÚÂÊÔ][a-záéíóúâêôãõç]+)+)"
)


def remover_dados_pessoais(texto: str, docs: list[Document]) -> str:
    nomes = set()
    for d in docs:
        nomes.update(RE_NOMES_ATA.findall(_norm(d.page_content)))
    for nome in nomes:
        texto = texto.replace(nome, "")
    for padrao in RE_PESSOAIS:
        texto = padrao.sub("", texto)
    return re.sub(r"\s{2,}", " ", re.sub(r"\s+([,.;])", r"\1", texto)).strip(" ,")


def _limitar(texto: str, n: int) -> str:
    texto = _norm(texto)
    if len(texto) <= n:
        return texto
    corte = texto[: n - 1].rsplit(" ", 1)[0]
    return corte.rstrip(",;:") + "…"


def procurados() -> list[LocalProcurado]:
    cont = catalogo_contagens()
    docs = sorted(cont.values(), key=lambda c: {"regimento": 0, "convencao": 1}.get(c["tipo"], 2))
    itens = [
        LocalProcurado(nome=c["documento"], detalhe=f"{c['artigos']} artigos")
        for c in docs
        if c["tipo"] != "ata"
    ]
    atas = [c for c in docs if c["tipo"] == "ata"]
    if atas:
        anos = sorted(c["data"][:4] for c in atas)
        itens.append(
            LocalProcurado(
                nome=f"{len(atas)} atas de assembleia",
                detalhe=anos[0] if anos[0] == anos[-1] else f"{anos[0]} a {anos[-1]}",
            )
        )
    return itens


def sem_resposta() -> Resultado:
    return Resultado(status="sem_resposta", procurados=procurados())


def montar_resultado(saida_bruta: dict | None, docs: list[Document]) -> Resultado:
    """Converte a saída do LLM num Resultado do contrato, usando só metadados dos trechos."""
    if not saida_bruta:
        return sem_resposta()
    try:
        saida = SaidaLLM.model_validate(saida_bruta)
    except ValidationError:
        return sem_resposta()
    if not saida.encontrado or not saida.fontes or not saida.abertura.strip():
        return sem_resposta()

    ids = {f"T{i}": d for i, d in enumerate(docs, start=1)}
    abertura = remover_dados_pessoais(saida.abertura, docs)
    fontes: list[tuple[Fonte, Document]] = []
    for f in saida.fontes:
        doc = ids.get(f.trecho_id.strip().upper())
        if doc is None:
            continue  # fonte inventada: descartada (Princípio I)
        fonte = _fonte(doc, _escolher_segmento(doc, f), f.grifo, abertura)
        if all(x.id != fonte.id for x, _ in fontes):
            fontes.append((fonte, doc))
    if not fontes:
        return sem_resposta()

    # Princípio IV: "alteracao" só quando uma ata recuperada, posterior ao documento citado,
    # altera o artigo citado (ou quando o próprio modelo citou essa ata).
    alteracao = None
    for alt in _alteracoes(docs):
        ata_doc = alt["doc"]
        alterados = [
            (x, d)
            for x, d in fontes
            if artigo_pai(x.artigo) == alt["artigo"]
            and d.metadata["documento"].lower() in alt["documento_alterado"].lower()
            and d.metadata["data"] < ata_doc.metadata["data"]
        ]
        citou_ata = any(d is ata_doc and x.artigo == alt["seg"]["ref"] for x, d in fontes)
        if not alterados and not citou_ata:
            continue
        ata = next(
            ((x, d) for x, d in fontes if d is ata_doc and x.artigo == alt["seg"]["ref"]), None
        ) or (_fonte(ata_doc, alt["seg"], "", abertura), ata_doc)
        fontes = [ata] + [(x, d) for x, d in fontes if x.id != ata[0].id]
        antes = (saida.alteracao.antes if saida.alteracao and saida.alteracao.antes else "") or alt[
            "antes"
        ]
        antes = re.sub(r"^(?:das|de|entre)\s+", "", _norm(antes))
        # R14: só avisa se o valor citado na resposta é um dos que a ata mudou.
        if valor_alterado(f"{saida.abertura} {saida.frase}", alt["seg"]["texto"], antes):
            alteracao = Alteracao(ata=POR_ID[ata_doc.metadata["doc_id"]].nome_ata, antes=antes)
        break

    frase = remover_dados_pessoais(saida.frase, docs)
    return Resultado(
        status="respondida",
        resposta=Resposta(
            abertura=_limitar(abertura, 40),
            frase=_limitar(frase, 160),
            fontes=[x for x, _ in fontes],
            alteracao=alteracao,
        ),
    )


def _similaridades(pergunta: str, docs: list[Document]) -> list[tuple[Document, float]]:
    """Só no modo demo: similaridade de cada trecho recuperado (research R15)."""
    try:
        pares = carregar().similarity_search_with_score(pergunta, k=config.K)
        sim = {d.metadata.get("ordem"): 1 - float(s) / 2 for d, s in pares}
    except Exception:  # noqa: BLE001 — falso de teste ou índice indisponível
        sim = {}
    return [(d, sim.get(d.metadata.get("ordem"), float("nan"))) for d in docs]


def responder(motor: MotorRAG, pergunta: str) -> tuple[Resultado, dict]:
    """Recupera, gera (1 nova tentativa em JSON inválido) e monta o resultado."""
    t0 = time.perf_counter()
    docs = ordenar_por_data(motor.recuperar(pergunta))
    if demo.ATIVO:
        demo.recuperacao(_similaridades(pergunta, docs), (time.perf_counter() - t0) * 1000)
    info = {
        "recuperados": [f"{d.metadata['doc_id']}:{d.metadata.get('ref', '')}" for d in docs],
        "tentativas_llm": 0,
    }
    saida = None
    for _ in range(2):
        info["tentativas_llm"] += 1
        t1 = time.perf_counter()
        try:
            saida = motor.gerar(pergunta, docs)
            demo.geracao(
                config.GROQ_MODEL,
                getattr(motor, "ultima_msg", None),
                (time.perf_counter() - t1) * 1000,
                info["tentativas_llm"],
            )
            SaidaLLM.model_validate(saida)
            break
        except Exception as e:
            from langchain_core.exceptions import OutputParserException

            if not isinstance(e, (OutputParserException, ValidationError)):
                raise
            log.warning("Saída do LLM inválida (%s); tentando de novo", type(e).__name__)
            demo.erro("JSON inválido, tentando de novo", e)
            saida = None
    return montar_resultado(saida, docs), info
