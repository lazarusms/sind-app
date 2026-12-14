# Quickstart: validar a feature 003

1. Backend: `cd backend && uv run python ingest.py` (gera `faiss_index/documentos.json`) e
   `SIND_DEMO=1 uv run uvicorn app.main:app --port 8000`.
2. `curl -s localhost:8000/documentos/reg | head -c 300` → JSON com `blocos` (ref, pagina, texto).
3. App: `cd app-android && ./gradlew :app:testDebugUnitTest :app:installDebug`.
4. No emulador: pergunte "Posso ter cachorro no apartamento?" → "Ver no documento" abre a
   Convenção na página 4 com "TRECHO CITADO" no Art. 9º § 3º e o grifo amarelo.
5. Voltar (seta do topo ou voltar do Android) → conversa; voltar de novo → início com sugestões.
6. Abrir Ajustes e voltar: as telas deslizam de lado, sem texto sobreposto.

Capturas: `app-android/docs/demo/07-*.png`, `08-*.png`, `09-*.png`.
