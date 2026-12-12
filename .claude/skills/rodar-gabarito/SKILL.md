---
name: rodar-gabarito
description: Use para avaliar o RAG do Sind contra o gabarito (backend/avaliacao/gabarito.yaml) — depois de mudar PDFs, chunking, embeddings, prompt, porteiro ou modelo, ou quando uma resposta da IA sair errada. Explica como rodar os dois níveis (recuperação sem LLM e ponta a ponta), como ler o resultado e como propor o ajuste na spec/chunk/prompt antes de mexer no código.
---

# Rodar o gabarito do Sind

O gabarito tem 12 perguntas com status e fonte esperados (`backend/avaliacao/gabarito.yaml`,
tabela em `specs/001-perguntas-rag/data-model.md`). São dois níveis, sempre nesta ordem.

## 0. Pré-requisitos

- Em `backend/`. Índice gerado: `uv run python ingest.py` (refaça sempre que um PDF, o
  chunking ou o modelo de embeddings mudar; ~40 s em CPU).
- Testes de contrato verdes (rápidos, sem rede): `uv run pytest -m contrato -q`.

## 1. Recuperação (sem LLM, sem cota)

```bash
uv run pytest -m recuperacao -q -s
```

Mede se a fonte esperada está entre os 3 trechos do FAISS para as 8 perguntas respondíveis.
Imprime `Placar de recuperação: N/8`. Meta da spec (SC-002): ≥ 7/8; hoje: 8/8.
Cada falha mostra o que era esperado e o que veio (documento, página, artigos).

## 2. Ponta a ponta (gasta cota do Groq e do Gemini)

```bash
uv run pytest -m llm -s -q
```

Porteiro + RAG + Groq reais, com pausa de 20 s entre perguntas (`PAUSA_GABARITO=30` para
aumentar se aparecer 429/503). Leva ~5 min. Compara `status`, `motivo`, `fontes[0]`
(documento + artigo) e se há `alteracao` — nunca o texto exato do horário.
Imprime `Status corretos: N/12; tempo médio X ms` e grava o detalhe em
`backend/logs/avaliacao.json`. Meta (SC-003): ≥ 11/12.

## 3. Ler o resultado e decidir onde corrigir

Princípio V da constituição: **o erro vira item do gabarito ou mudança de spec antes do código.**

| Sintoma | Nível | Onde mexer primeiro |
|---|---|---|
| Fonte esperada fora dos 3 trechos | recuperação | PDF/fonte (skill `documento-condominio`), depois blocos/separadores em `ingest.py`; só então embedding (alternativa registrada: `intfloat/multilingual-e5-base` com `query:`/`passage:`) |
| Recuperou certo, mas `sem_resposta` | llm | regras/exemplos em `app/prompts.py` |
| `respondida` com fonte errada | llm | regra 3/4 do prompt; conferir `segmentos` do trecho |
| Faltou `alteracao` | llm | texto da ata ("que previa/permitia … das Xh às Yh") e `RE_ALTERA` em `app/rag.py` |
| Recusa errada (`motivo`) | llm | critérios em `CRITERIOS_PORTEIRO` (`app/prompts.py`) |
| 503 / 429 | llm | cota: aumente `PAUSA_GABARITO` e rode de novo; não é erro de lógica |

Para cada falha, proponha ao Mathaus, nesta ordem: (1) o item novo ou ajustado no
`gabarito.yaml`, (2) a mudança na spec/research (`specs/001-perguntas-rag/`) se a regra
mudou, (3) só depois a mudança de chunk/prompt/código. Rode de novo os dois níveis e
registre o placar antes/depois na mensagem de commit.

## Nunca

- Não abra o arquivo de chaves do backend (o hook bloqueia); os testes leem as chaves sozinhos
  e pulam o nível `llm` se faltar alguma.
- Não edite o gabarito só para o teste passar: mude-o só quando a regra esperada mudar.
