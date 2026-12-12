"""Nível 2 do gabarito: ponta a ponta com porteiro e Groq reais (T024).

Gasta cota: pausa de PAUSA s antes de cada pergunta que chama o Groq (limite ~8k tokens/min).
Rodar:  uv run pytest -m llm -s
"""

import json
import os
import time

import pytest
from fastapi.testclient import TestClient

from app import config
from app.main import app
from tests.conftest import GABARITO, bate

pytestmark = pytest.mark.llm

PAUSA = float(os.getenv("PAUSA_GABARITO", "20"))
RESULTADOS: dict[int, dict] = {}


@pytest.fixture(scope="module")
def cliente():
    with TestClient(app) as c:  # roda o lifespan: carrega embeddings e índice
        yield c


@pytest.mark.parametrize("item", GABARITO, ids=lambda g: f"{g['id']:02d}")
def test_gabarito(chaves, indice_pronto, cliente, item):
    if RESULTADOS:  # pausa entre perguntas (o porteiro e o gerador gastam cota)
        time.sleep(PAUSA)
    t = time.perf_counter()
    r = cliente.post("/perguntas", json={"pergunta": item["pergunta"]})
    ms = round((time.perf_counter() - t) * 1000)
    assert r.status_code == 200, r.text
    j = r.json()
    RESULTADOS[item["id"]] = {
        "esperado": item["status"],
        "obtido": j["status"],
        "ms": ms,
        "fontes": [
            f"{f['documento']} · {f['artigo']}" for f in j.get("resposta", {}).get("fontes", [])
        ],
        "motivo": j.get("motivo"),
        "alteracao": (j.get("resposta") or {}).get("alteracao"),
    }
    assert j["status"] == item["status"], j
    if item["status"] == "recusada":
        assert j["motivo"] == item["motivo"]
    if item["status"] == "respondida":
        assert bate(j["resposta"]["fontes"][0], item["fontes_aceitas"]), j["resposta"]["fontes"]
        if item.get("alteracao") is True:
            assert j["resposta"].get("alteracao"), "esperava aviso de alteração"
        if item.get("alteracao") is False:
            assert not j["resposta"].get("alteracao"), "não esperava alteração"


def teardown_module():
    if not RESULTADOS:
        return
    config.LOGS.mkdir(parents=True, exist_ok=True)
    (config.LOGS / "avaliacao.json").write_text(
        json.dumps(RESULTADOS, ensure_ascii=False, indent=2), encoding="utf-8"
    )
    certos = sum(r["esperado"] == r["obtido"] for r in RESULTADOS.values())
    tempos = [r["ms"] for r in RESULTADOS.values()]
    print(
        f"\nStatus corretos: {certos}/{len(RESULTADOS)}; tempo médio {sum(tempos) / len(tempos):.0f} ms"
    )
    # SC-005: o log de perguntas não pode conter o texto das perguntas
    if config.LOG_PERGUNTAS.exists():
        log = config.LOG_PERGUNTAS.read_text(encoding="utf-8")
        vazou = [g["id"] for g in GABARITO if g["pergunta"] in log]
        print("Log sem texto das perguntas:", "OK" if not vazou else f"VAZOU {vazou}")
