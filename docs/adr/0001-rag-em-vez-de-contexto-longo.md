# ADR 0001 — RAG em vez de contexto longo

- **Status**: aceita · **Data**: 2026-12-12 · **Feature**: `specs/001-perguntas-rag`

## Contexto

O morador pergunta sobre as regras do condomínio e o Sind precisa responder com **documento,
artigo, página e data** (Princípio I da constituição). Hoje são 5 PDFs fictícios (27 páginas,
~17 mil caracteres, ~5 mil tokens estimados); um condomínio real tem convenção, regimento e dezenas de atas.
O gerador é o ChatGroq no plano gratuito, limitado a **~8 mil tokens por minuto**.

## Decisão

Usar **RAG igual ao Colab da aula**: `PyPDFLoader` → `RecursiveCharacterTextSplitter`
(1000/200, separadores de artigo/item/parágrafo) → embeddings `multilingual-e5-base` (o
`mxbai-embed-large-v1` da aula foi trocado em 2026-12-13, research R16) → FAISS →
3 trechos por pergunta → `ChatPromptTemplate` | `ChatGroq` | `JsonOutputParser`. Cada trecho
carrega documento, artigo, página e data nos metadados, e a fonte da resposta sai desses
metadados, não do texto do modelo.

## Alternativas

| Alternativa | Por que não |
|---|---|
| Mandar todos os PDFs no prompt (contexto longo) | ~5 mil tokens de entrada por pergunta já hoje: 1 pergunta por minuto no limite do Groq, custo crescendo com cada ata nova; a página citada dependeria do modelo, sem metadado verificável. |
| NotebookLM | Ferramenta separada, sem integração simples com o nosso backend e o app; não controla o formato da resposta nem a regra "ata mais recente vence", e não é o pipeline ensinado na disciplina. |
| RAG com outro banco vetorial (Chroma etc.) | Sem ganho para ~70 trechos; FAISS é o da aula. |

## Consequências

- Prompt de ~2 mil tokens estimados por pergunta (3 trechos + persona + 2 exemplos): cabem
  algumas perguntas por minuto no plano gratuito; resposta em ~1,1 s em média.
- A citação é precisa porque vem dos metadados; uma fonte inventada pelo modelo é descartada.
- A qualidade passa a depender da recuperação, então ela é testada sozinha (gabarito nível 1).
  O primeiro teste deu 7/8; dividir em 1 trecho por artigo (29 → 70 trechos) levou a 8/8
  (research R12).
- Documento novo exige rodar `ingest.py` de novo (~35 s em CPU).
