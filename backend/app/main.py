"""API do Sind (contracts/perguntas.openapi.yaml).

Rodar (em backend/):  uv run uvicorn app.main:app --port 8000
"""

import logging
import time
from contextlib import asynccontextmanager

from fastapi import Depends, FastAPI
from fastapi.responses import JSONResponse

from app import config, demo
from app.indice import IndiceAusente, carregar, documentos
from app.modelos import DocumentoCompleto, ItemBiblioteca, PerguntaIn, Resultado
from app.porteiro import Porteiro, PorteiroIndisponivel
from app.prompts import MENSAGENS_RECUSA
from app.rag import MotorRAG, responder
from app.registro import registrar

logging.basicConfig(level=logging.INFO, format="%(levelname)s %(name)s: %(message)s")
log = logging.getLogger("sind.api")

_porteiro = Porteiro()
_motor = MotorRAG()


def get_porteiro() -> Porteiro:
    return _porteiro


def get_motor() -> MotorRAG:
    return _motor


@asynccontextmanager
async def ciclo(app: FastAPI):
    # Carrega embeddings e índice na subida, para a 1ª pergunta não pagar esse tempo.
    try:
        carregar()
    except IndiceAusente as e:
        log.warning("%s", e)
    yield


app = FastAPI(title="Sind — API de perguntas", version="0.1.0", lifespan=ciclo)


def _erro_503(detalhe: str, retry_after: int | None = None) -> JSONResponse:
    headers = {"Retry-After": str(retry_after)} if retry_after else None
    return JSONResponse(
        status_code=503,
        content={"erro": "indisponivel", "detalhe": config.mascarar(detalhe)[:200]},
        headers=headers,
    )


@app.post("/perguntas", response_model=Resultado, response_model_exclude_none=True)
def perguntar(
    entrada: PerguntaIn,
    porteiro: Porteiro = Depends(get_porteiro),
    motor: MotorRAG = Depends(get_motor),
):
    inicio = time.perf_counter()
    evento: dict = {"tamanho": len(entrada.pergunta)}
    demo.pergunta(entrada.pergunta)  # FR-018: só console, só com SIND_DEMO=1

    def fim(resultado: Resultado | None, status: str) -> None:
        evento["status"] = status
        evento["ms"] = round((time.perf_counter() - inicio) * 1000)
        registrar(evento)
        if resultado is not None:
            demo.resultado(resultado, evento["ms"])

    # 1) Porteiro
    t_porteiro = time.perf_counter()
    try:
        c = porteiro.classificar(entrada.pergunta)
        demo.porteiro(c, (time.perf_counter() - t_porteiro) * 1000)
    except PorteiroIndisponivel as e:
        demo.erro("Porteiro indisponível", e)
        fim(None, "indisponivel")
        return _erro_503(f"Porteiro indisponível: {e}")
    evento["porteiro"] = {
        "classificador": c.classificador,
        "categoria": c.categoria,
        "confianca": round(c.confianca, 3),
    }
    if not c.aceita:
        motivo = c.categoria if c.categoria != "regra_condominio" else "fora_de_escopo"
        resultado = Resultado(status="recusada", motivo=motivo, mensagem=MENSAGENS_RECUSA[motivo])
        fim(resultado, "recusada")
        return resultado

    # 2) RAG
    try:
        resultado, info = responder(motor, entrada.pergunta)
    except IndiceAusente as e:
        fim(None, "indisponivel")
        return _erro_503(str(e))
    except Exception as e:  # noqa: BLE001 — Groq/rede fora do ar ou limite de taxa
        retry = None
        resposta_http = getattr(e, "response", None)
        if resposta_http is not None:
            try:
                retry = int(float(resposta_http.headers.get("retry-after", 0))) or None
            except (TypeError, ValueError):
                retry = None
        log.warning("Falha na geração: %s", type(e).__name__)
        fim(None, "indisponivel")
        return _erro_503(f"Serviço de IA indisponível ({type(e).__name__})", retry)
    evento.update(info)
    if resultado.resposta:
        evento["fontes"] = [f"{f.documento}:{f.artigo}" for f in resultado.resposta.fontes]
        evento["alteracao"] = resultado.resposta.alteracao is not None
    fim(resultado, resultado.status)
    return resultado


@app.get("/documentos", response_model=list[ItemBiblioteca])
def biblioteca():
    """Emenda 003: os documentos que o Sind consulta, com resumo e artigos alterados por ata."""
    from app.documentos import POR_ID
    from app.rag import RE_ALTERA

    try:
        docs = documentos()
    except IndiceAusente as e:
        return _erro_503(str(e))
    alteracoes = [
        (m.group(1), m.group(3).strip())
        for d in docs.values()
        if d["tipo"] == "ata"
        for b in d["blocos"]
        if (m := RE_ALTERA.search(b["texto"]))
    ]
    itens = []
    for d in docs.values():
        refs = {b["ref"].split(",")[0] for b in d["blocos"]}
        n_art = len([r for r in refs if r.startswith("Art.")])
        n_itens = len([r for r in refs if r.startswith("Item")])
        resumo = f"{n_art} artigos" if n_art else f"{n_itens} itens"
        alterados = sorted(
            {art for art, alvo in alteracoes if d["documento"].lower() in alvo.lower()},
            key=lambda a: int("".join(ch for ch in a if ch.isdigit()) or 0),
        )
        itens.append(
            {
                "id": d["id"],
                "documento": d["documento"],
                "tipo": d["tipo"],
                "data": d["data"],
                "dataIso": POR_ID[d["id"]].data,
                "resumo": resumo,
                "alterados": alterados,
            }
        )
    return itens


@app.get("/documentos/{doc_id}", response_model=DocumentoCompleto)
def documento(doc_id: str):
    """Feature 003: texto completo de um documento, em blocos (artigo/item) com a página."""
    try:
        docs = documentos()
    except IndiceAusente as e:
        return _erro_503(str(e))
    if doc_id not in docs:
        return JSONResponse(status_code=404, content={"erro": "nao_encontrado"})
    return docs[doc_id]


@app.get("/saude")
def saude():
    try:
        ix = carregar()
        trechos = len(ix.docstore._dict)
        ok_indice = True
    except IndiceAusente:
        trechos, ok_indice = 0, False
    return {"ok": True, "indice": ok_indice, "trechos": trechos, "porteiro": _porteiro.modo}
