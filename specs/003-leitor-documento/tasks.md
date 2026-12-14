# Tasks: Documento completo no app, voltar ao início e transições

## Phase 1: Contrato e backend (US1)

- [x] T001 [US1] `specs/001-perguntas-rag/contracts/perguntas.openapi.yaml`: `GET /documentos/{id}`, schemas `DocumentoCompleto`/`BlocoDocumento`, campo opcional `Fonte.documentoId`
- [x] T002 [US1] `backend/ingest.py`: gravar `faiss_index/documentos.json` com os segmentos de cada documento (ref, pagina, texto) na ordem
- [x] T003 [US1] `backend/app/modelos.py` + `backend/app/indice.py`: modelos e carga de `documentos.json`
- [x] T004 [US1] `backend/app/rag.py`: preencher `Fonte.documentoId`
- [x] T005 [US1] `backend/app/main.py`: `GET /documentos/{id}` (404/503)
- [x] T006 [P] [US1] `backend/tests/test_contrato.py`: `documentoId` na fonte; `GET /documentos/reg` contém "Art. 14, § 2º" na página 7; 404

## Phase 2: App — leitor (US1)

- [x] T007 [US1] `core/model/Models.kt`: `Fonte.documentoId`, `DocumentoCompleto`, `BlocoDocumento`
- [x] T008 [US1] `data/SindRepository.kt` + `FakeSindRepository.kt`: `documentoCompleto(id)` (fake = null)
- [x] T009 [US1] `data/remote/PerguntasApi.kt` + `RemoteSindRepository.kt`: DTOs e GET; `TransporteHttp.get`
- [x] T010 [US1] `ui/navigation/Route.kt` + `ui/SindApp.kt`: `Route.Documento`; escolha Documento × Source
- [x] T011 [US1] `ui/documento/DocumentReaderScreen.kt` (skill `sind-design-system`)
- [x] T012 [P] [US1] testes: decodificar documento, `documentoId` na fonte, GET 404 → null/erro

## Phase 3: Voltar ao início (US2)

- [x] T013 [US2] `ui/chat/ChatViewModel.kt`: `voltarAoInicio()`
- [x] T014 [US2] `ui/chat/ChatScreen.kt`: botão no topo + `BackHandler(turnos não vazios)`

## Phase 4: Transições (US3)

- [x] T015 [US3] `ui/SindApp.kt`: `transitionSpec`/`popTransitionSpec`/`predictivePopTransitionSpec` com deslizar lateral

## Phase 5: Polish

- [x] T016 Rodar testes do backend (contrato/recuperação/llm) e do app; `assembleDebug`
- [x] T017 Emulador: screenshots do documento aberto no artigo, voltar ao início e navegação
- [x] T018 README do app e quickstart

## Phase 6: Emenda 14/12 — Biblioteca real (US4)

- [x] T019 [US4] contrato (001): `GET /documentos` (lista)
- [x] T020 [US4] `backend/app/main.py` + `indice.py`: lista do catálogo com resumo e artigos alterados; teste de contrato
- [x] T021 [US4] app: `Documento.abrivel`; `RemoteSindRepository.documentos()` (GET); Biblioteca abre o leitor; linha do início
- [x] T022 [US4] testes do app e do backend; emulador; commit
