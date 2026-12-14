"""Configuração do backend. As chaves vêm só do arquivo de ambiente em backend/ (Princípio II)."""

import os
from pathlib import Path

from dotenv import load_dotenv

BACKEND = Path(__file__).resolve().parent.parent
load_dotenv(BACKEND / ".env")

DADOS = BACKEND / "dados"
INDICE = BACKEND / "faiss_index"
CATALOGO_JSON = INDICE / "catalogo.json"
DOCUMENTOS_JSON = INDICE / "documentos.json"  # feature 003
LOGS = BACKEND / "logs"
LOG_PERGUNTAS = LOGS / "perguntas.jsonl"

# Multilíngue (research R16); era o mixedbread-ai/mxbai-embed-large-v1 da aula.
EMBEDDINGS_MODELO = "intfloat/multilingual-e5-base"
PREFIXO_CONSULTA = "query: "
PREFIXO_TRECHO = "passage: "
EMBEDDINGS_DEVICE = os.getenv("EMBEDDINGS_DEVICE") or "cpu"

CHUNK_SIZE = 1000
CHUNK_OVERLAP = 200
SEPARADORES = ["\nArt. ", "\nItem ", "\n§ ", "\n\n", "\n", " "]

K = 3
LIMIAR_PORTEIRO = 0.6
TIMEOUT_PORTEIRO = 10.0

GROQ_MODEL = os.getenv("GROQ_MODEL") or "openai/gpt-oss-120b"
PORTEIRO = (os.getenv("PORTEIRO") or "decisions").strip().lower()

NOMES_CHAVES = ("GROQ_API_KEY", "HF_TOKEN", "GEMINI_API_KEY")


def mascarar(texto: str) -> str:
    """Remove valores de chaves de qualquer mensagem antes de logar ou devolver."""
    for nome in NOMES_CHAVES:
        valor = os.getenv(nome)
        if valor:
            texto = texto.replace(valor, "***")
    return texto


def tem_chave(nome: str) -> bool:
    return bool(os.getenv(nome))
