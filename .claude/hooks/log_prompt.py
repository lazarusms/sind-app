"""Hook UserPromptSubmit: grava cada prompt em logs/prompts.jsonl (auditoria)."""
import json
import os
import sys
from datetime import datetime

dados = json.load(sys.stdin)
pasta = os.path.join(os.environ.get("CLAUDE_PROJECT_DIR", "."), "logs")
os.makedirs(pasta, exist_ok=True)
registro = {
    "quando": datetime.now().isoformat(timespec="seconds"),
    "sessao": dados.get("session_id"),
    "pasta": dados.get("cwd"),
    "prompt": dados.get("prompt"),
}
with open(os.path.join(pasta, "prompts.jsonl"), "a", encoding="utf-8") as f:
    f.write(json.dumps(registro, ensure_ascii=False) + "\n")
sys.exit(0)
