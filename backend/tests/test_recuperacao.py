"""Nível 1 do gabarito: a fonte esperada está entre os 3 trechos recuperados? (sem LLM, T023)."""

import pytest

from app.indice import carregar
from app.rag import MotorRAG
from tests.conftest import GABARITO, bate

pytestmark = pytest.mark.recuperacao

RESPONDIVEIS = [g for g in GABARITO if g["status"] == "respondida"]
PLACAR: dict[int, bool] = {}


def candidatos(docs):
    """Cada trecho vira (documento, ref) para todos os artigos/itens que ele contém."""
    return [
        {"documento": d.metadata["documento"], "artigo": ref}
        for d in docs
        for ref in d.metadata.get("refs") or [d.metadata["ref"]]
    ]


@pytest.mark.parametrize("item", RESPONDIVEIS, ids=lambda g: f"{g['id']:02d}")
def test_fonte_entre_os_3(indice_pronto, item):
    carregar()
    docs = MotorRAG().recuperar(item["pergunta"])
    aceitas = item["fontes_aceitas"] + item.get("recuperacao_aceita", [])
    achou = any(bate(c, aceitas) for c in candidatos(docs))
    PLACAR[item["id"]] = achou
    recuperados = [
        f"{d.metadata['documento']} p.{d.metadata['pagina']} {d.metadata['refs']}" for d in docs
    ]
    assert achou, f"esperado {aceitas}; recuperados {recuperados}"


def teardown_module():
    if PLACAR:
        print(f"\nPlacar de recuperação: {sum(PLACAR.values())}/{len(PLACAR)}")
