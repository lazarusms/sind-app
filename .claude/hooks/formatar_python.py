"""Hook PostToolUse: roda `uvx ruff format` no arquivo .py que a IA acabou de editar/criar.

Lê o caminho do JSON de entrada (tool_input.file_path). Nunca bloqueia: se o ruff falhar,
só avisa em stderr e sai com 0.
"""

import json
import subprocess
import sys

try:
    dados = json.load(sys.stdin)
except json.JSONDecodeError:
    sys.exit(0)

caminho = str((dados.get("tool_input") or {}).get("file_path") or "")
if not caminho.endswith(".py"):
    sys.exit(0)

try:
    r = subprocess.run(
        ["uvx", "ruff", "format", "--quiet", caminho],
        capture_output=True,
        text=True,
        timeout=60,
    )
    if r.returncode != 0:
        print(f"ruff format falhou em {caminho}: {r.stderr.strip()[:300]}", file=sys.stderr)
except (OSError, subprocess.TimeoutExpired) as e:
    print(f"ruff format não rodou: {e}", file=sys.stderr)
sys.exit(0)
