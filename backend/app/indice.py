"""Embeddings e índice FAISS compartilhados entre ingest.py e o serviço."""

import json
import re
from functools import lru_cache

from app import config

RODAPE = re.compile(r"^Residencial Jardim das Palmeiras \(documento fictício\).*Página \d+\s*$")
# Início de artigo: "Art. 14. Das obras" ou "Art. 9º Do uso" (não casa "Art. 14, § 2º, do ...").
RE_ARTIGO = re.compile(r"^Art\. (\d+)(º)?\.?\s")
RE_PARAGRAFO = re.compile(r"^(§ \d+º|Parágrafo único)")
RE_ITEM = re.compile(r"^Item (\d+)\.\s")


def limpar_pagina(texto: str) -> str:
    """Tira o rodapé que o gerador de PDFs põe em cada página."""
    return "\n".join(l for l in texto.splitlines() if not RODAPE.match(l.strip())).strip()


def segmentar(texto: str, tipo: str, artigo_atual: str | None = None) -> list[dict]:
    """Quebra um trecho em artigos / parágrafos / itens com a referência de cada um (research R3).

    `artigo_atual` é o último artigo visto antes deste trecho (para parágrafos que começam o trecho).
    Devolve [{"ref": "Art. 14, § 2º", "texto": "..."}]; linhas antes do primeiro marcador ficam
    num segmento "Preâmbulo" (convenção/regimento) ou "Abertura" (ata).
    """
    segmentos: list[dict] = []
    atual: dict | None = None
    for linha in texto.splitlines():
        linha = linha.strip()
        if not linha:
            continue
        ref = None
        if tipo == "ata":
            m = RE_ITEM.match(linha)
            if m:
                ref = f"Item {m.group(1)}"
            elif linha.startswith("Nada mais havendo"):
                ref = "Encerramento"  # R16: não grudar no último item
        else:
            m = RE_ARTIGO.match(linha)
            if m:
                artigo_atual = f"Art. {m.group(1)}{m.group(2) or ''}"
                ref = artigo_atual
            else:
                m = RE_PARAGRAFO.match(linha)
                if m:
                    ref = f"{artigo_atual}, {m.group(1)}" if artigo_atual else m.group(1)
            if ref is None and linha.startswith("CAPÍTULO"):
                atual = None  # título de capítulo não pertence a nenhum artigo
                continue
        if ref:
            atual = {"ref": ref, "texto": linha}
            segmentos.append(atual)
        elif atual is None:
            atual = {"ref": "Abertura" if tipo == "ata" else "Preâmbulo", "texto": linha}
            segmentos.append(atual)
        else:
            atual["texto"] += " " + linha
    return segmentos


def blocos_por_artigo(texto: str, tipo: str, artigo_atual: str | None = None) -> list[str]:
    """Agrupa os segmentos de uma página em blocos: artigo + parágrafos, ou item de ata."""
    blocos: list[list[str]] = []
    chave_atual = None
    for s in segmentar(texto, tipo, artigo_atual):
        chave = artigo_pai(s["ref"]) if s["ref"].startswith("Art.") else s["ref"]
        if chave != chave_atual:
            blocos.append([])
            chave_atual = chave
        blocos[-1].append(s["texto"])
    return ["\n".join(b) for b in blocos]


def artigo_pai(ref: str) -> str:
    return ref.split(",")[0]


@lru_cache(maxsize=1)
def embeddings():
    from langchain_huggingface import HuggingFaceEmbeddings

    return HuggingFaceEmbeddings(
        model_name=config.EMBEDDINGS_MODELO,
        # CPU por padrão: a GPU desta máquina não é suportada pelo torch instalado,
        # e ~80 trechos não precisam dela.
        model_kwargs={"device": config.EMBEDDINGS_DEVICE, "model_kwargs": {"dtype": "float32"}},
        encode_kwargs={"normalize_embeddings": True, "prompt": config.PREFIXO_TRECHO},
        query_encode_kwargs={"normalize_embeddings": True, "prompt": config.PREFIXO_CONSULTA},
    )


class IndiceAusente(RuntimeError):
    pass


@lru_cache(maxsize=1)
def carregar():
    """Carrega o FAISS gerado pelo ingest.py (índice nosso, por isso a desserialização é segura)."""
    from langchain_community.vectorstores import FAISS

    if not (config.INDICE / "index.faiss").exists():
        raise IndiceAusente("Índice não encontrado. Rode: uv run python ingest.py")
    return FAISS.load_local(str(config.INDICE), embeddings(), allow_dangerous_deserialization=True)


@lru_cache(maxsize=1)
def catalogo_contagens() -> dict:
    if not config.CATALOGO_JSON.exists():
        raise IndiceAusente("Catálogo não encontrado. Rode: uv run python ingest.py")
    return json.loads(config.CATALOGO_JSON.read_text(encoding="utf-8"))


@lru_cache(maxsize=1)
def documentos() -> dict:
    """Feature 003: texto completo de cada documento (gerado pelo ingest.py)."""
    if not config.DOCUMENTOS_JSON.exists():
        raise IndiceAusente("Documentos não encontrados. Rode: uv run python ingest.py")
    return json.loads(config.DOCUMENTOS_JSON.read_text(encoding="utf-8"))
