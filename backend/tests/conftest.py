import os
from pathlib import Path

import pytest
import yaml

from app import config

GABARITO = yaml.safe_load(
    (Path(__file__).resolve().parent.parent / "avaliacao" / "gabarito.yaml").read_text("utf-8")
)


def bate(fonte: dict, aceitas: list[dict]) -> bool:
    """Documento igual e artigo igual (ou artigo-pai igual)."""
    for a in aceitas:
        if fonte["documento"] != a["documento"]:
            continue
        art = fonte["artigo"]
        if art == a["artigo"] or art.split(",")[0] == a["artigo"]:
            return True
    return False


@pytest.fixture
def indice_pronto():
    if not (config.INDICE / "index.faiss").exists():
        pytest.skip("Índice ausente: rode `uv run python ingest.py`")


@pytest.fixture
def chaves():
    faltando = [n for n in config.NOMES_CHAVES if not os.getenv(n)]
    if faltando:
        pytest.skip(f"Chaves ausentes: {faltando}")
