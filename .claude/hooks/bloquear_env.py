"""Hook PreToolUse: impede a IA de ler, buscar ou editar arquivos .env.

Sai com código 2 para bloquear; a mensagem em stderr volta para a IA.
.env.example continua liberado.
"""
import json
import re
import sys

PADRAO = re.compile(r"(^|[\s/'\"=])[\w.-]*\.env(?!\.example)(\.[\w-]+)?($|[\s'\";|&)])")

dados = json.load(sys.stdin)
entrada = dados.get("tool_input", {}) or {}
alvos = [str(entrada.get(k, "")) for k in ("file_path", "path", "notebook_path", "command", "pattern", "glob")]

for alvo in alvos:
    if alvo and PADRAO.search(alvo):
        print("Bloqueado pelo hook do projeto: arquivos .env guardam chaves de API "
              "e a IA não pode ler nem editar. Use os nomes das variáveis "
              "(GROQ_API_KEY, HF_TOKEN, GEMINI_API_KEY) sem abrir o arquivo.", file=sys.stderr)
        sys.exit(2)
sys.exit(0)
