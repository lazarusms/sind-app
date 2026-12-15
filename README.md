<p align="center">
  <img src="docs/img/sind-logo.svg" alt="Sind" height="96">
  &nbsp;&nbsp;&nbsp;&nbsp;
  <img src="docs/img/utfpr-logo.png" alt="UTFPR" height="72">
</p>

# Sind: consulta às regras do condomínio com RAG

Trabalho da disciplina de Inteligência Artificial, Universidade Tecnológica Federal do Paraná (UTFPR).

## Resumo

As regras de um condomínio ficam distribuídas entre convenção, regimento interno e atas de
assembleia, e uma ata pode alterar uma regra anterior. O Sind é um aplicativo Android em que o
morador pergunta em linguagem natural e recebe uma resposta curta com a fonte (documento, artigo,
página e data). As respostas são geradas com Retrieval-Augmented Generation (RAG): o sistema
recupera os trechos relevantes e o modelo responde apenas com base neles; sem trecho que sustente
a resposta, o app informa que não encontrou.

<p align="center">
  <img src="docs/img/telas.png" alt="Quatro telas do app: início com assuntos e perguntas prontas; resposta com a fonte e o aviso de regra alterada; documento aberto no trecho citado; resposta de não encontrado com os documentos consultados e a opção de enviar a pergunta ao síndico." width="100%">
  <br>
  <sub>Início · Resposta com fonte · Trecho no documento · Sem resposta</sub>
</p>

## Arquitetura

<p align="center">
  <img src="docs/img/arquitetura.png" alt="Fluxograma do Sind. Ingestão: PDFs, chunks, embeddings e FAISS. Consulta: app, porteiro, busca de 3 trechos, GPT-OSS no Groq, validação e resposta com fonte; o porteiro recusa antes da busca dados de outros moradores, assuntos fora de escopo e manipulação." width="100%">
</p>

Na ingestão, executada uma vez por `ingest.py`, os cinco PDFs fictícios são divididos por artigo
em 73 trechos, convertidos em vetores com `intfloat/multilingual-e5-base` e
indexados no FAISS. Na consulta, o porteiro (Gemini Decisions) classifica a pergunta e recusa,
antes da busca, dados de outros moradores, assuntos fora de escopo e tentativas de manipulação.
As demais seguem para a busca dos três trechos mais próximos, a geração com GPT-OSS 120B no Groq
e a validação com Pydantic. A fonte exibida vem dos metadados do trecho, não do texto do modelo.
As decisões de projeto estão em [docs/adr](docs/adr).

## Metodologia

O projeto foi construído com o Claude Code, seguindo Spec-Driven Development.

- **Spec Kit.** A [constituição](.specify/memory/constitution.md) fixa seis princípios, como
  resposta sempre com fonte e privacidade do morador. Cada parte passou por especificação, plano,
  tarefas e implementação: [000](specs/000-app-android/spec.md) (app),
  [001](specs/001-perguntas-rag/spec.md) (backend com RAG),
  [002](specs/002-app-conecta-backend/spec.md) (integração) e
  [003](specs/003-leitor-documento/spec.md) (leitor de documentos).
- **Harness.** Regras do projeto em [CLAUDE.md](app-android/CLAUDE.md), [hooks](.claude/hooks)
  que bloqueiam a leitura das chaves de API, formatam o código e registram os prompts, e o MCP
  Context7 para documentação atualizada das bibliotecas.
- **Skills.** [documento-condominio](.claude/skills/documento-condominio/SKILL.md),
  [rodar-gabarito](.claude/skills/rodar-gabarito/SKILL.md) e
  [sind-design-system](.claude/skills/sind-design-system/SKILL.md).
- **Avaliação.** O [gabarito](backend/avaliacao/gabarito.yaml) tem 35 perguntas com o resultado
  esperado. Na recuperação, a fonte correta estava entre os três trechos em 21 de 29 perguntas;
  após os ajustes registrados em [research.md (R16)](specs/001-perguntas-rag/research.md), passou
  a 31 de 31. Na avaliação ponta a ponta, as 35 perguntas tiveram o resultado esperado.

## Estrutura do repositório

```
app-android/        aplicativo Android (Kotlin, Jetpack Compose)
backend/            API FastAPI, ingestão, índice FAISS e testes
  dados/            os 5 PDFs fictícios
  avaliacao/        gabarito
specs/              especificações, planos e tarefas (Spec Kit)
.specify/memory/    constituição
.claude/            hooks e skills
docs/adr/           registros de decisão de arquitetura
docs/               slides da apresentação
```

## Execução

Requisitos: Python com [uv](https://docs.astral.sh/uv/), Android Studio com um emulador, e chaves
de API do Groq, do Gemini e do Hugging Face.

Backend:

```bash
cd backend
cp .env.example .env              # preencher GROQ_API_KEY, GEMINI_API_KEY e HF_TOKEN
uv run python ingest.py           # opcional: o índice já está em faiss_index/
SIND_DEMO=1 uv run uvicorn app.main:app --port 8000
```

A variável `SIND_DEMO=1` mostra no terminal cada etapa da pergunta (porteiro, busca, geração e
validação); sem ela, o servidor roda normalmente.

Aplicativo, com o emulador aberto:

```bash
cd app-android
export JAVA_HOME=~/.local/share/android-studio/jbr
./gradlew :app:installDebug
```

No emulador, o app acessa o backend em `http://10.0.2.2:8000`, endereço que corresponde ao
computador hospedeiro.

Testes do backend:

```bash
cd backend
uv run pytest -m contrato -q          # contrato da API, sem rede
uv run pytest -m recuperacao -q -s    # recuperação contra o gabarito, sem modelo de linguagem
uv run pytest -m llm -q -s            # ponta a ponta (consome cota das APIs)
```

## Limitações

- Os documentos são fictícios e representam um único condomínio.
- O índice é gerado localmente; não há envio de documentos pelo síndico.
- O convite, a lista de assuntos, o retorno sobre as respostas e a área do síndico ainda usam
  dados locais no app; apenas as perguntas e os documentos vêm do backend.
- O sistema depende de serviços externos (Groq e Gemini) nos planos gratuitos, sujeitos a limite
  de uso.

## Apresentação

Os slides estão em [docs/sind-apresentacao.pdf](docs/sind-apresentacao.pdf).
