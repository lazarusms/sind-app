# Contrato: como o app consome POST /perguntas

**Fonte única do contrato HTTP**: [`specs/001-perguntas-rag/contracts/perguntas.openapi.yaml`](../../001-perguntas-rag/contracts/perguntas.openapi.yaml).
Este arquivo não repete o schema; define só o lado do app.

## Requisição

`POST {SIND_API_URL}/perguntas` · `Content-Type: application/json; charset=utf-8` ·
corpo `{"pergunta": "<texto já validado e aparado>"}`. Nada além do texto (sem unidade, sem
chave). Timeouts: conexão 5 s, leitura 20 s.

## Resposta → interface

| HTTP | status | Bloco na conversa |
|---|---|---|
| 200 | respondida (com ≥ 1 fonte) | `AnswerBlock` (fontes, aviso de alteração, feedback) |
| 200 | respondida (sem fontes) | `NoAnswerBlock` (procurados vazio) |
| 200 | sem_resposta | `NoAnswerBlock` com `procurados` |
| 200 | recusada | `RefusalBlock` (título por motivo + `mensagem`) |
| 200 | outro / JSON inválido | `ErrorBlock` |
| 422, 503, 5xx, sem conexão, timeout | — | `ErrorBlock` com "Tentar de novo" |

Os exemplos `respondida`, `sem_resposta`, `recusada_*` do contrato da 001 são os casos dos
testes `PerguntasApiTest`.
