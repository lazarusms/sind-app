---
description: "Tasks da feature 001-perguntas-rag"
---

# Tasks: Perguntas com RAG (backend do Sind)

**Input**: `specs/001-perguntas-rag/` (spec, plan, research, data-model, contracts, quickstart)

**Tests**: pedidos pela spec (FR-016, User Story 5) e pela constituição (Princípio VI).

**Paths**: tudo em `backend/` (ver Project Structure no plan.md). `app-android/` não é tocado.

## Phase 1: Setup

- [x] T001 Criar `backend/pyproject.toml` (Python 3.12, dependências do plan.md, grupo dev pytest/httpx, markers `contrato`, `recuperacao`, `llm`) e `backend/app/__init__.py`
- [x] T002 [P] Acrescentar `backend/logs/` ao `.gitignore` da raiz (o `backend/faiss_index/` já está)
- [x] T003 [P] Criar `backend/.env.example` só com os nomes das variáveis (GROQ_API_KEY, HF_TOKEN, GEMINI_API_KEY, GROQ_MODEL, PORTEIRO), sem valores

## Phase 2: Foundational

- [x] T004 `backend/app/config.py`: carregar `backend/.env` com python-dotenv, constantes (K=3, LIMIAR=0.6, TIMEOUT_PORTEIRO=10, caminhos de dados/índice/log, GROQ_MODEL padrão `openai/gpt-oss-120b`, PORTEIRO padrão `decisions`) e função que mascara valores de chave em mensagens
- [x] T005 [P] `backend/app/documentos.py`: catálogo dos 5 PDFs conforme data-model.md › Catálogo de documentos (id, documento, tipo, data) e helper `data_br()`
- [x] T006 [P] `backend/app/modelos.py`: Pydantic conforme data-model.md › PerguntaIn.pergunta, Resposta.abertura/frase/fontes/alteracao, Fonte.* (Fonte.grifo ⊂ Fonte.trecho é validado no pós-processamento), Alteracao.*, LocalProcurado.*, e o envelope Resultado (status/resposta/procurados/motivo/mensagem) em camelCase
- [x] T007 `backend/ingest.py`: PyPDFLoader por arquivo do catálogo, remoção do rodapé, metadados (doc_id, documento, tipo, data, pagina 1-based, ordem), RecursiveCharacterTextSplitter 1000/200 com os separadores do research R1, `ref` por regex (research R3), HuggingFaceEmbeddings mxbai (research R1/R2), FAISS.save_local em `backend/faiss_index`, e `catalogo.json` com contagem de artigos por documento para `procurados`; imprime resumo
- [x] T008 [P] `backend/app/registro.py`: append JSONL em `backend/logs/perguntas.jsonl` com os campos do research R10, sem texto da pergunta
- [x] T009 [P] `backend/tests/conftest.py`: markers, fixture `client` (TestClient), fixture que pula `recuperacao` sem índice e `llm` sem chaves

## Phase 3: User Story 1 — Pergunta com resposta e fonte (P1) 🎯 MVP

**Goal**: pergunta de regra → `respondida` com fonte verificável. **Independent Test**: itens 3–7 do gabarito.

- [x] T010 [P] [US1] `backend/app/prompts.py`: persona, regras (usar só os trechos, citar `trecho_id`, mais recente vence, não repetir nomes/unidades, JSON do research R4) e 2 exemplos few-shot
- [x] T011 [US1] `backend/app/rag.py`: carregar FAISS, retriever k=3, formatar trechos com cabeçalho `[T1 · documento · ref · p. N · data]` ordenados por data, cadeia LCEL `prompt | ChatGroq | JsonOutputParser`, 1 nova tentativa em JSON inválido
- [x] T012 [US1] `backend/app/rag.py`: pós-processamento — trocar `trecho_id` pelos metadados (data-model.md › Fonte.id, Fonte.documento, Fonte.artigo, Fonte.pagina, Fonte.atualizadoEm, Fonte.trecho), corrigir `Fonte.grifo` (FR-012a), limitar Resposta.abertura/Resposta.frase, filtro de dado pessoal
- [x] T013 [US1] `backend/app/main.py`: FastAPI com `POST /perguntas` e `GET /saude` conforme `contracts/perguntas.openapi.yaml`, erros 422/503 do research R9, registro por pergunta
- [x] T014 [P] [US1] `backend/tests/test_contrato.py`: 422 para 4 e 301 caracteres; formato `respondida` validado contra o contrato com porteiro e LLM falsos; LLM falso que repete "bloco B apto 302" na frase → dado removido (FR-012)

## Phase 4: User Story 2 — Regra alterada por ata (P1)

**Goal**: valor mais recente + `alteracao`. **Independent Test**: itens 2 e 8 do gabarito.

- [x] T015 [US2] `backend/app/rag.py`: regra do research R5 — ata posterior que cita o artigo vira `fontes[0]`, preencher Alteracao.ata (do catálogo) e Alteracao.antes (do LLM ou do padrão "que previa/permitia … das X às Y" da ata)
- [x] T016 [P] [US2] `backend/tests/test_contrato.py`: caso com trechos regimento + ata falsos → ata em `fontes[0]` e `alteracao` preenchida

## Phase 5: User Story 3 — Não encontrei (P2)

**Goal**: `sem_resposta` com `procurados`. **Independent Test**: item 9.

- [x] T017 [US3] `backend/app/rag.py`: `encontrado=false`, nenhuma fonte válida ou 2ª falha de JSON → `sem_resposta` com LocalProcurado.nome/LocalProcurado.detalhe lidos do `catalogo.json`
- [x] T018 [P] [US3] `backend/tests/test_contrato.py`: LLM falso sem fonte válida → `sem_resposta`

## Phase 6: User Story 4 — Porteiro (P2)

**Goal**: recusa sem RAG. **Independent Test**: itens 10–12.

- [x] T019 [US4] `backend/app/porteiro.py`: produz data-model.md › Classificacao.classificador/Classificacao.categoria/Classificacao.confianca/Classificacao.aceita; Gemini Decisions (research R6) com timeout 10 s; fallback few-shot ChatGroq (research R7); `PORTEIRO=groq` força o fallback; ambos falham → exceção que vira 503
- [x] T020 [US4] `backend/app/main.py`: recusa com Recusada.motivo e Recusada.mensagem (frases fixas da spec › Clarifications) sem chamar o retriever; confiança ≤ 0,6 → `fora_de_escopo`
- [x] T021 [P] [US4] `backend/tests/test_contrato.py`: porteiro falso devolve cada categoria → `recusada` e retriever não chamado; Decisions falso que falha → fallback usado

## Phase 7: User Story 5 — Avaliação (P3)

**Goal**: gabarito e duas suítes. **Independent Test**: `pytest -m recuperacao` e `pytest -m llm`.

- [x] T022 [P] [US5] `backend/avaliacao/gabarito.yaml`: os 12 itens de data-model.md › Gabarito
- [x] T023 [US5] `backend/tests/test_recuperacao.py`: para cada item respondível, a fonte aceita está entre os 3 trechos (documento + artigo, aceitando artigo-pai para parágrafos); imprime placar
- [x] T024 [US5] `backend/tests/test_avaliacao.py`: ponta a ponta com TestClient, compara status/motivo/fontes[0]/alteracao, pausa de 20 s antes de cada item que chama o Groq, grava tempos em `backend/logs/avaliacao.json`; ao fim, confere que nenhuma linha de `perguntas.jsonl` contém o texto das perguntas (SC-005)

## Phase 8: Polish

- [x] T025 Rodar `ingest.py`, as 3 suítes e os curls do quickstart.md; registrar placar e tempos
- [x] T026 Congelar versões com `uv lock` (`backend/uv.lock`)
- [x] T027 [P] Skill `.claude/skills/rodar-gabarito/SKILL.md` e hook PostToolUse de `ruff format` em `.claude/settings.json` (harness)

## Dependencies

Setup → Foundational (T004–T009) → US1 (T010–T014) → US2 e US3 (dependem do `rag.py` da US1) ;
US4 depende só de T004/T006/T013 ; US5 depende do índice (T007) e de US1–US4 para o nível `llm`.

## Parallel examples

- Foundational: T005, T006, T008, T009 juntos.
- US1: T010 e T014 em paralelo com T011.
- US4 pode ser feita em paralelo com US2/US3 (arquivos diferentes, exceto `main.py` em T020).

## Implementation Strategy

MVP = Setup + Foundational + US1 (pergunta com fonte). Depois US2 (diferencial), US4 (privacidade),
US3, e por fim a avaliação completa (US5) e o polish.
