# Implementation Plan: Perguntas com RAG (backend do Sind)

**Branch**: `001-perguntas-rag` (diretório de spec; commits na `main`) | **Date**: 2026-12-12 | **Spec**: [spec.md](spec.md)

**Input**: Feature specification from `specs/001-perguntas-rag/spec.md`

## Summary

Um serviço FastAPI local expõe `POST /perguntas`. A pergunta passa por três etapas:
validação (Pydantic, 5–300 caracteres), porteiro (Gemini Decisions `gemini-decision-1`, com
alternativa few-shot no ChatGroq) e RAG no formato do Colab da aula (PyPDFLoader →
RecursiveCharacterTextSplitter 1000/200 → embeddings `multilingual-e5-base` (era mxbai; R16) → FAISS, k=3 →
ChatPromptTemplate com persona, regras e 2 exemplos → ChatGroq `openai/gpt-oss-120b` →
JsonOutputParser → Pydantic). Um pós-processamento determinístico garante que as fontes venham dos
metadados dos trechos recuperados (nunca do texto livre do modelo), aplica a precedência da regra
mais recente e converte respostas sem fonte em `sem_resposta`. A resposta usa os nomes do
`core/model` do app mais `status`. A avaliação usa um gabarito de 12 perguntas e duas suítes
pytest: recuperação (sem LLM) e ponta a ponta (com pausas pelo limite do Groq).

## Technical Context

**Language/Version**: Python 3.12, gerenciado com `uv` (`backend/pyproject.toml`)

**Primary Dependencies**: fastapi, uvicorn, pydantic v2, python-dotenv, langchain-core,
langchain-community (PyPDFLoader, FAISS), langchain-text-splitters, langchain-huggingface
(HuggingFaceEmbeddings), sentence-transformers, faiss-cpu, pypdf, langchain-groq (ChatGroq),
google-genai>=3.2.0 (Decisions, api v1beta), pyyaml; dev: pytest, httpx

**Storage**: arquivos — PDFs em `backend/dados/`, índice FAISS em `backend/faiss_index/`
(ignorado no Git), log JSONL em `backend/logs/perguntas.jsonl` (ignorado no Git)

**Testing**: pytest com 3 níveis — `contrato` (sem rede: porteiro e LLM falsos), `recuperacao`
(embeddings + FAISS reais, sem LLM), `llm` (ponta a ponta, chaves reais, pausa entre perguntas)

**Target Platform**: Linux, máquina de desenvolvimento (uvicorn em `127.0.0.1:8000`; o emulador
Android acessa por `10.0.2.2:8000` numa feature futura)

**Project Type**: web-service (API) de um app mobile existente

**Performance Goals**: resposta em até 10 s por pergunta com o índice pronto (SC-006); recusa em
até 3 s (só o porteiro)

**Constraints**: Groq gratuito ~8 mil tokens/min → prompt enxuto (3 trechos de até 1000
caracteres + persona + 2 exemplos ≈ 2,5 mil tokens) e pausa de 20 s entre perguntas na avaliação;
chaves só em `backend/.env`; logs sem texto da pergunta

**Scale/Scope**: 1 condomínio, 5 PDFs (27 páginas, 70 trechos — um por artigo/item, research R12), uso de demonstração

## Constitution Check

*GATE: Must pass before Phase 0 research. Re-check after Phase 1 design.*

| Princípio | Como o plano cumpre | Status |
|---|---|---|
| I. Fonte ou "não encontrei" | `Fonte` montada a partir dos metadados do trecho recuperado (documento, artigo, página, data); sem fonte válida → `sem_resposta` com `procurados` | ✅ |
| II. Chaves só no backend | `config.py` lê `backend/.env` via dotenv; `.env` já no `.gitignore`; app não recebe chave; log e erros mascaram valores | ✅ |
| III. Privacidade | porteiro recusa `dado_de_terceiro`; prompt proíbe repetir nomes/unidades; filtro final remove padrões de unidade/telefone; log sem pergunta; PDFs fictícios | ✅ |
| IV. Mais recente vence | cada trecho leva `data`; prompt recebe os trechos ordenados por data com cabeçalho; pós-processamento preenche `alteracao` quando há ata posterior sobre o mesmo artigo | ✅ |
| V. Spec antes do código | erros da IA viram linha nova no `gabarito.yaml` antes da correção | ✅ |
| VI. Critério de aceite e teste | cada user story tem cenário no gabarito; suítes `contrato`, `recuperacao` e `llm` | ✅ |
| Stack | exatamente a da constituição; nenhum componente extra além de FastAPI/uvicorn/pytest | ✅ |
| Fora de escopo | sem multi-condomínio, OCR, deploy, SSE | ✅ |

Sem violações → Complexity Tracking vazio.

**Re-check pós-design (Fase 1)**: o contrato em `contracts/` mantém os nomes do app; a única adição
é `status`, `motivo`, `mensagem` e `procurados` no envelope. Continua ✅.

## Project Structure

### Documentation (this feature)

```text
specs/001-perguntas-rag/
├── spec.md
├── plan.md                      # este arquivo
├── research.md                  # Fase 0: decisões técnicas
├── data-model.md                # Fase 1: entidades, metadados, gabarito
├── quickstart.md                # Fase 1: como rodar e validar
├── contracts/
│   └── perguntas.openapi.yaml   # Fase 1: contrato de POST /perguntas com exemplos
├── checklists/requirements.md
└── tasks.md                     # Fase 2 (/speckit-tasks) — NÃO criado aqui
```

### Source Code (repository root)

```text
backend/
├── pyproject.toml          # dependências (uv)
├── .env                    # chaves (fora do Git)  GROQ_API_KEY, HF_TOKEN, GEMINI_API_KEY,
│                           #                       GROQ_MODEL, PORTEIRO
├── ingest.py               # roda 1x: PDFs → trechos com metadados → FAISS em faiss_index/
├── app/
│   ├── main.py             # FastAPI: POST /perguntas, GET /saude
│   ├── config.py           # leitura do .env, constantes (k, limiar 0,6, timeouts)
│   ├── modelos.py          # Pydantic: PerguntaIn, Fonte, Alteracao, LocalProcurado, Resultado
│   ├── documentos.py       # catálogo: arquivo → nome, tipo, data (fonte única dos metadados)
│   ├── porteiro.py         # Decisions + fallback few-shot Groq → Classificacao
│   ├── rag.py              # retriever k=3, cadeia LCEL, pós-processamento das fontes
│   ├── prompts.py          # persona, regras, 2 exemplos few-shot, prompt do porteiro Groq
│   └── registro.py         # log JSONL por pergunta, sem texto da pergunta
├── avaliacao/
│   └── gabarito.yaml       # 12 perguntas com status e fonte esperados
├── tests/
│   ├── conftest.py         # markers: contrato, recuperacao, llm
│   ├── test_contrato.py    # validação, formato dos 3 status, recusa sem RAG (fakes)
│   ├── test_recuperacao.py # fonte esperada entre os 3 trechos (sem LLM)
│   └── test_avaliacao.py   # ponta a ponta com pausa de 20 s (marker llm)
├── dados/                  # já existe: 5 PDFs, fontes/*.md, gerar_pdfs.py
├── faiss_index/            # gerado (ignorado)
└── logs/                   # gerado (ignorado)
```

**Structure Decision**: Mobile + API. O app continua em `app-android/` (não é tocado nesta
feature); o backend fica em `backend/` como um projeto Python único com `app/` (serviço),
`ingest.py` (etapa offline, como a célula de ingestão do Colab) e `tests/`.

## Fluxo de uma pergunta

```text
POST /perguntas {"pergunta"}
  │
  ├─ Pydantic: 5–300 chars (aparado) ──✗──► 422
  │
  ├─ porteiro (PORTEIRO=decisions → Gemini Decisions; erro/10 s → few-shot Groq)
  │     categoria ≠ regra_condominio ou confiança ≤ 0,6 ──► 200 {status: recusada, motivo, mensagem}
  │     ambos falham ──► 503
  │
  ├─ FAISS.similarity_search(k=3) ──► 3 trechos com metadados
  │
  ├─ LCEL: {contexto, pergunta} | ChatPromptTemplate | ChatGroq | JsonOutputParser
  │     JSON inválido → 1 nova tentativa → senão sem_resposta
  │
  ├─ pós-processamento (determinístico)
  │     fontes do modelo → casadas por "ref" com os trechos recuperados; inválidas descartadas
  │     grifo literal? senão frase com o valor / trecho inteiro
  │     ata posterior sobre o mesmo artigo → ata vira fontes[0] e preenche alteracao
  │     sem fonte válida ou modelo disse "nao_encontrado" → sem_resposta + procurados
  │     filtro de dado pessoal na abertura/frase
  │
  ├─ registro: 1 linha JSONL (sem pergunta)
  └─► 200 {status: respondida, resposta}  |  200 {status: sem_resposta, procurados}
```

## Complexity Tracking

Nenhuma violação da constituição.
