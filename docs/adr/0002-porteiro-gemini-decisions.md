# ADR 0002 — Porteiro com Gemini Decisions antes do RAG

- **Status**: aceita · **Data**: 2026-12-12 · **Feature**: `specs/001-perguntas-rag`

## Contexto

Nem toda pergunta deve chegar ao RAG: assuntos fora do condomínio (IPTU), pedidos de dado de
outro morador ("quem está inadimplente?") e tentativas de manipular o assistente ("ignore suas
instruções"). O Princípio III proíbe expor dado pessoal, e cada chamada ao Groq gasta parte do
limite de ~8 mil tokens por minuto.

## Decisão

Um **porteiro** classifica a pergunta antes da busca com **Gemini Decisions**
(`gemini-decision-1`, `google-genai` ≥ 3.2.0, API v1beta): uma pergunta `categoria` do tipo
`choice` com `regra_condominio`, `fora_de_escopo`, `dado_de_terceiro` e `manipulacao`. Só segue
para o RAG `regra_condominio` com confiança > 0,6; o resto volta `recusada` com uma frase fixa por
categoria. Se o Decisions falhar (erro ou 10 s), um **classificador few-shot no ChatGroq** assume;
`PORTEIRO=groq` força esse caminho.

## Alternativas

| Alternativa | Por que não |
|---|---|
| Só instruções no prompt do Groq ("recuse se…") | A recusa aconteceria depois da busca e da geração (gasta tokens e tempo); um prompt de manipulação disputa com as próprias regras do prompt; não há uma confiança numérica para decidir. |
| Só o few-shot no Groq | Funciona (é o plano B), mas gasta tokens de entrada e saída do mesmo limite do gerador. |
| Lista de palavras proibidas | Frágil a sinônimos e erros de digitação; não pega manipulação. |

## Consequências

- Recusas respondem em **~0,3 s** e não gastam tokens do Groq; o gabarito mostra as 3 recusas
  certas com confiança ~0,99.
- A decisão estruturada (categoria + confiança) vai para o log, sem o texto da pergunta.
- Depende de uma segunda chave (Gemini) e de um modelo em v1beta; o fallback few-shot mantém o
  serviço se ela faltar.
- O limiar de 0,6 é uma escolha inicial; perguntas de regra com confiança baixa viram
  `fora_de_escopo`, o que deve ser acompanhado pelo gabarito.
