# Quickstart: validar a feature 001-perguntas-rag

Guia de validação. O código é escrito em `/speckit-implement`; os comandos abaixo são os que
devem funcionar quando ele estiver pronto.

## Pré-requisitos

- `uv` instalado; Python 3.12 (o `uv` baixa se faltar).
- `backend/.env` com `GROQ_API_KEY`, `HF_TOKEN`, `GEMINI_API_KEY` (já testadas com
  `testar_chaves.py`) e, opcionalmente, `GROQ_MODEL=openai/gpt-oss-120b` e `PORTEIRO=decisions`.
- Os 5 PDFs em `backend/dados/` (gerados pela skill `documento-condominio`).

## 1. Ingestão (uma vez, ou quando um PDF mudar)

```bash
cd backend
uv run python ingest.py
```

Esperado: um resumo por documento (páginas, trechos, artigos) e `faiss_index/` criado. Na primeira
vez o modelo de embeddings (~670 MB) é baixado.

## 2. Testes sem LLM

```bash
uv run pytest -m "contrato or recuperacao" -q
```

Esperado: contrato verde (validação 422, os 3 formatos de status, recusa sem chamar a busca) e
recuperação com a fonte esperada entre os 3 trechos em ≥ 7 de 8 perguntas (SC-002).

## 3. Subir o serviço

```bash
uv run uvicorn app.main:app --reload --port 8000
```

```bash
curl -s localhost:8000/saude
```

```bash
curl -s -X POST localhost:8000/perguntas -H 'content-type: application/json' -d '{"pergunta":"Posso furar parede às 9h de sábado?"}'
```

Esperado: `status: respondida`, `fontes[0]` = Ata da AGE de 12/03/2025 · Item 1, `alteracao.antes`
= "8h às 12h". Formatos completos em [contracts/perguntas.openapi.yaml](contracts/perguntas.openapi.yaml);
a documentação interativa fica em `http://127.0.0.1:8000/docs`.

```bash
curl -s -X POST localhost:8000/perguntas -H 'content-type: application/json' -d '{"pergunta":"Quem está inadimplente no condomínio?"}'
```

Esperado: `status: recusada`, `motivo: dado_de_terceiro`, e no log nenhuma linha de recuperação
para essa pergunta.

## 4. Avaliação ponta a ponta (gasta cota do Groq)

```bash
uv run pytest -m llm -q
```

Esperado: ≥ 11 de 12 status corretos (SC-003), itens 2 e 8 com `alteracao`. Leva ~4 min por
causa das pausas de 20 s.

## 5. Conferir o log

```bash
tail -n 3 logs/perguntas.jsonl
```

Esperado: categoria, confiança, documentos recuperados, status e tempo; **nenhum** texto de
pergunta, nome ou chave (SC-005).

## 6. Modo demonstração (FR-018)

```bash
SIND_DEMO=1 uv run uvicorn app.main:app --port 8000
```

Esperado: para cada pergunta, o terminal mostra 5 painéis — pergunta recebida; porteiro (Gemini
Decisions com a probabilidade das 4 categorias); os 3 trechos do FAISS com similaridade; a geração
no Groq (tokens, tempo e "IA pensando"); a resposta enviada ao app. Nada disso vai para arquivo.

## 7. Trocar o porteiro

Com `PORTEIRO=groq` no `.env`, repetir o passo 3 com a pergunta do IPTU: deve continuar
`recusada` / `fora_de_escopo`.
