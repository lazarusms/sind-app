# Implementation Plan: Documento completo no app, voltar ao início e transições

**Branch**: `003-leitor-documento` | **Date**: 2026-12-13 | **Spec**: [spec.md](spec.md)

## Summary

Backend: `ingest.py` grava `faiss_index/documentos.json` com os segmentos de cada PDF (ref,
página, texto) e o serviço expõe `GET /documentos/{id}`; `Fonte` ganha `documentoId`. App: nova
rota `Route.Documento(documentoId, artigo, grifo)` e tela `DocumentReaderScreen` (folha clara,
LazyColumn rolada até o artigo); `RemoteSindRepository.documentoCompleto()` faz o GET;
"Voltar ao início" na conversa com `BackHandler`; `NavDisplay` com deslizar lateral.

## Technical Context

- Backend: mesmo stack da 001 (FastAPI, Pydantic); sem dependência nova.
- App: Compose/Navigation 3 existentes; `BackHandler` (activity-compose, já no app); sem
  dependência nova. Transições conferidas na documentação do Navigation 3 via Context7
  (`transitionSpec`, `popTransitionSpec`, `predictivePopTransitionSpec`).

## Constitution Check

| Princípio | Como cumpre | Status |
|---|---|---|
| I. Fonte | leva do trecho ao documento original, com página | ✅ |
| II. Chaves | nenhum dado novo sensível | ✅ |
| III. Privacidade | o texto dos documentos fictícios já é público ao morador; nomes da ata (mesa) aparecem no documento completo, como no PDF original, mas nunca numa resposta | ✅ |
| IV. Mais recente | o documento alterado continua com o texto original; a resposta já cita a ata primeiro | ✅ |
| V/VI | spec antes do código; testes de backend e app | ✅ |

## Contrato

`specs/001-perguntas-rag/contracts/perguntas.openapi.yaml` (fonte única) ganha
`GET /documentos/{id}` e o campo opcional `Fonte.documentoId`. Detalhes em
[contracts/documentos.md](contracts/documentos.md).

## Project Structure

```text
backend/ingest.py                 # + documentos.json
backend/app/indice.py             # carregar documentos.json
backend/app/modelos.py            # Fonte.documentoId, DocumentoCompleto, BlocoDocumento
backend/app/rag.py                # preencher documentoId
backend/app/main.py               # GET /documentos/{id}
backend/tests/test_contrato.py    # documentoId + GET /documentos
app-android/app/src/main/java/br/com/sind/
  core/model/Models.kt            # Fonte.documentoId, DocumentoCompleto, BlocoDocumento
  data/SindRepository.kt          # documentoCompleto(id)
  data/FakeSindRepository.kt      # null (modo fictício)
  data/remote/PerguntasApi.kt     # DTOs + GET
  data/remote/RemoteSindRepository.kt
  ui/navigation/Route.kt          # Route.Documento
  ui/documento/DocumentReaderScreen.kt
  ui/SindApp.kt                   # rota, transições deslizantes
  ui/chat/ChatScreen.kt, ChatViewModel.kt   # Voltar ao início
app-android/app/src/test/.../data/remote/*Test.kt
```

## Complexity Tracking

Nenhuma violação.
