# Data Model: App conecta ao backend do Sind

## DTOs (espelho do contrato 001; `data/remote/PerguntasApi.kt`)

| DTO | Campos | Regra |
|---|---|---|
| `PerguntaDto` | `pergunta: String` | 5–300 caracteres (já validado por `core/validation/Pergunta`) |
| `ResultadoDto` | `status: String`, `resposta: RespostaDto?`, `procurados: List<LocalProcuradoDto>?`, `motivo: String?`, `mensagem: String?` | `status` ∈ {respondida, sem_resposta, recusada}; outro → erro |
| `RespostaDto` | `abertura`, `frase`, `fontes: List<FonteDto>`, `alteracao: AlteracaoDto?` | `fontes` vazio → SemResposta |
| `FonteDto` | `id`, `documento`, `artigo`, `pagina: Int`, `atualizadoEm`, `trecho`, `grifo` | todos obrigatórios |
| `AlteracaoDto` | `ata`, `antes` | |
| `LocalProcuradoDto` | `nome`, `detalhe` | |

## Mapeamento para o domínio (`core/model`)

| status | Evento |
|---|---|
| `respondida` | `EventoPergunta.Respondida(Resposta(abertura, frase, fontes→Fonte, alteracao→Alteracao))` |
| `sem_resposta` | `EventoPergunta.SemResposta(procurados→LocalProcurado)` |
| `recusada` | **novo** `EventoPergunta.Recusada(motivo, mensagem)` |
| outro / corpo inválido | `SindApiException` |

## Estado do turno (`ui/chat/ChatViewModel.kt`)

```text
Consultando ──► Respondido | SemResposta | Recusado(motivo, mensagem) | Erro(mensagem)
Erro ── "Tentar de novo" ──► Consultando
```

`EstadoTurno.Recusado` não tem feedback nem envio ao síndico.

## Títulos da recusa (spec › Clarifications)

| motivo | título |
|---|---|
| fora_de_escopo | Esse assunto fica fora das regras do condomínio. |
| dado_de_terceiro | Informações de outros moradores ficam protegidas. |
| manipulacao | Aqui eu só falo das regras do condomínio. |
| outro | Não posso responder isso. |
