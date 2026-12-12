"""Log por pergunta em JSONL (research R10). Nunca grava o texto da pergunta nem da resposta."""

import json
from datetime import UTC, datetime

from app import config


def registrar(evento: dict) -> None:
    linha = {"ts": datetime.now(UTC).isoformat(timespec="seconds"), **evento}
    config.LOGS.mkdir(parents=True, exist_ok=True)
    with config.LOG_PERGUNTAS.open("a", encoding="utf-8") as f:
        f.write(json.dumps(linha, ensure_ascii=False) + "\n")
