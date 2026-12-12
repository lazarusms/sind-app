---
description: "Tasks da feature 002-app-conecta-backend"
---

# Tasks: App conecta ao backend do Sind

**Input**: `specs/002-app-conecta-backend/` (spec, plan, research, data-model, contracts, quickstart)

**Tests**: pedidos pela spec (FR-012) e pela constituição (Princípio VI).

**Paths**: relativos a `app-android/app/`.

## Phase 1: Setup

- [x] T001 `build.gradle.kts`: `buildFeatures.buildConfig = true`; `buildConfigField` `SIND_API_URL` (debug `http://10.0.2.2:8000`, release `""`) e `USAR_BACKEND` (debug: `!sind.fake`, release: `false`) conforme research R3
- [x] T002 [P] `src/main/AndroidManifest.xml`: permissão `INTERNET` (trocar o comentário "sem INTERNET")
- [x] T003 [P] `src/debug/AndroidManifest.xml` + `src/debug/res/xml/network_security_config.xml`: texto puro só para `10.0.2.2` e `localhost` (research R4)

## Phase 2: Foundational

- [x] T004 `src/main/java/br/com/sind/core/model/Models.kt`: `EventoPergunta.Recusada(motivo, mensagem)` (data-model › Mapeamento)
- [x] T005 `src/main/java/br/com/sind/data/remote/PerguntasApi.kt`: DTOs conforme data-model.md › PerguntaDto.pergunta (só o texto, nada mais — FR-001), ResultadoDto.status/resposta/procurados/motivo/mensagem, RespostaDto.fontes, FonteDto.*, AlteracaoDto.*, LocalProcuradoDto.*; `Json` (research R2); `mapear(ResultadoDto): EventoPergunta`; interface `TransporteHttp` + implementação `HttpUrlConnectionTransporte` (research R1); `SindApiException`
- [x] T006 `src/main/java/br/com/sind/data/SindRepository.kt`: comentário de `perguntar` (POST /perguntas, sem SSE, eventos possíveis)

## Phase 3: User Story 1 — resposta com fonte (P1) 🎯 MVP

- [x] T007 [US1] `src/main/java/br/com/sind/data/remote/RemoteSindRepository.kt`: `perguntar()` com animação (research R5) + chamada + mapeamento; cache de fontes; `artigo()` do cache ou do fake (research R6); demais métodos delegam ao `FakeSindRepository`
- [x] T008 [US1] `src/main/java/br/com/sind/SindApplication.kt`: `AppContainer` escolhe Remote × Fake por `BuildConfig`
- [x] T009 [P] [US1] `src/test/java/br/com/sind/data/remote/PerguntasApiTest.kt`: decodifica o exemplo `respondida_com_alteracao` e `respondida` do contrato da 001 → `Respondida` com fontes/alteração; campo desconhecido ignorado

## Phase 4: User Story 2 — "Não encontrei" e recusa (P1)

- [x] T010 [US2] `src/main/java/br/com/sind/ui/chat/ChatViewModel.kt`: `EstadoTurno.Recusado(motivo, mensagem)` e mapeamento de `EventoPergunta.Recusada`
- [x] T011 [US2] `src/main/java/br/com/sind/ui/chat/ChatComponents.kt`: `RefusalBlock` (skill `sind-design-system`; títulos de data-model › Títulos da recusa; região viva; sem botão)
- [x] T012 [US2] `src/main/java/br/com/sind/ui/chat/ChatScreen.kt`: renderizar `EstadoTurno.Recusado`
- [x] T013 [P] [US2] `PerguntasApiTest.kt`: exemplos `sem_resposta` e os 3 `recusada_*` do contrato; motivo desconhecido

## Phase 5: User Story 3 — espera e erro (P2)

- [x] T014 [US3] `RemoteSindRepository.kt`/`PerguntasApi.kt`: HTTP ≠ 200, IOException, timeout, JSON inválido e status desconhecido → `SindApiException` (research R7)
- [x] T015 [P] [US3] `src/test/java/br/com/sind/data/remote/RemoteSindRepositoryTest.kt`: transporte falso com 503, 422, 500, corpo inválido, falha de conexão → fluxo termina em exceção; sucesso emite `Consultando` antes do resultado; `artigo()` acha fonte da API no cache

## Phase 6: User Story 4 — modo fictício (P3)

- [x] T016 [US4] Conferir `-Psind.fake=true` gera `USAR_BACKEND=false` (task T001) e documentar no README

## Phase 7: Polish

- [x] T017 `./gradlew :app:testDebugUnitTest :app:assembleDebug :app:assembleRelease` e conferir que o manifesto mesclado do release não tem `networkSecurityConfig`/texto puro (FR-010)
- [x] T018 Ponta a ponta no emulador (quickstart.md §2) com screenshots em `app-android/docs/demo/`, se houver emulador
- [x] T019 [P] `app-android/README.md`: status e como rodar com o backend

## Phase 8: Achado no teste ponta a ponta

- [x] T020 [US3] `src/debug/AndroidManifest.xml` + `MainActivity.kt`: permissão `ACCESS_LOCAL_NETWORK` (Android 17) pedida na abertura só com backend (spec FR-010a, research R8)
- [x] T021 [US3] `ui/chat/ChatViewModel.kt`: registrar a causa da falha no logcat (tag `Sind`) para diagnóstico

## Dependencies

T001–T003 → T004–T006 → US1 (T007–T009) → US2 (T010–T013) e US3 (T014–T015) → US4 → Polish.

## Parallel examples

T002 ∥ T003; T009 ∥ T010–T012; T013 ∥ T015; T019 ∥ T018.

## Implementation Strategy

MVP = Setup + Foundational + US1. Depois US2 (recusa), US3 (erros), US4 e polish.
