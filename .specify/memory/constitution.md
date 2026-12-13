# Constituição do Sind (síndico digital)

O Sind responde ao morador, de forma curta e com a fonte, perguntas sobre as regras do
condomínio (convenção, regimento interno e atas de assembleia).

## Core Principles

### I. Resposta com fonte ou "não encontrei" (INEGOCIÁVEL)

- Toda resposta MUST citar documento, artigo (ou item de ata), página e data da versão vigente.
- Se os trechos recuperados não sustentam a resposta, o Sind MUST dizer que não encontrou e
  indicar onde procurou; MUST NOT inventar regra nem completar com conhecimento geral.
- Uma resposta sem fonte é um defeito, não uma resposta parcial.

Justificativa: o valor do produto é a confiança; uma regra inventada causa conflito real entre
vizinhos.

### II. Chaves só no backend

- Nenhuma chave de API (Groq, Gemini, Hugging Face ou outra) MUST aparecer no app Android nem em
  arquivo versionado no Git.
- As chaves vivem apenas em `backend/.env`, que está no `.gitignore`; o app fala só com o backend.

Justificativa: APK e repositório são públicos na prática; chave exposta é chave vazada.

### III. Privacidade do morador

- Nenhuma resposta MUST conter nome, unidade, telefone, débito ou outro dado pessoal de morador,
  mesmo que esteja num documento indexado.
- Documentos de exemplo MUST ser fictícios (Residencial Jardim das Palmeiras) e sem dados de
  moradores reais.

Justificativa: atas costumam citar pessoas e inadimplentes; o Sind fala de regras, não de pessoas.

### IV. Regra mais recente vence, e a mudança é avisada

- Quando uma ata altera um artigo, a resposta MUST usar o texto mais recente e MUST avisar a
  alteração (qual ata, data e valor anterior).
- Documentos e trechos MUST carregar data para que a precedência seja verificável.

Justificativa: o morador que leu o regimento antigo precisa saber que a regra mudou.

### V. Spec antes do código

- Quando a IA errar (resposta errada, fonte errada, alucinação), a correção MUST começar pela spec
  (critério de aceite, caso de teste ou regra do prompt) e só depois pelo código.
- Toda feature nasce em `specs/` pelo fluxo Spec Kit (specify → plan → tasks → implement).

Justificativa: corrigir só o código esconde o erro; corrigir a spec impede que ele volte.

### VI. Critério de aceite e teste

- Nenhuma feature MUST entrar sem critério de aceite escrito e teste que o verifique.
- Para o RAG, os testes MUST incluir perguntas com resposta conhecida (artigo e página esperados),
  uma pergunta sem resposta nos documentos e uma regra alterada por ata.

Justificativa: sem teste não há como saber se a troca de modelo, prompt ou chunking piorou algo.

## Stack e Restrições

- **App**: app Android existente em Kotlin/Jetpack Compose (`app-android/`, descrito em
  `specs/000-app-android/spec.md`); hoje usa `FakeSindRepository`, a ser trocado pela API.
- **Backend**: Python com FastAPI e LangChain.
- **RAG** (como no Colab da aula): `PyPDFLoader`; `RecursiveCharacterTextSplitter` com
  `chunk_size=1000` e `chunk_overlap=200`; embeddings Hugging Face `intfloat/multilingual-e5-base` (prefixos `query:`/`passage:`; trocado do
  `mxbai-embed-large-v1` da aula em 2026-12-13 por evidência do gabarito, research R16);
  índice FAISS; recuperação com `k=3`; geração com `ChatGroq` (gpt-oss) encadeado em LCEL.
- **Porteiro**: Gemini Decisions (`gemini-decision-1`) decide, antes do RAG, se a pergunta é
  sobre regras do condomínio, se deve ir ao síndico ou se deve ser recusada.
- **Documentos**: PDFs com texto selecionável em `backend/dados/`, no formato da skill
  `documento-condominio`.
- **Fora de escopo**: multi-condomínio, OCR de documentos escaneados, deploy em nuvem.

## Fluxo de Desenvolvimento

- Toda mudança de comportamento passa por `specs/<NNN-feature>/` (spec, plan, tasks).
- O harness do projeto (CLAUDE.md, hooks, MCP, skills) MUST ser respeitado; hooks que bloqueiam
  leitura de `.env` não devem ser contornados.
- Antes de um commit: testes do backend verdes e nenhuma chave no diff.
- Cada erro relevante da IA vira um caso de teste antes da correção (Princípio V).

## Governance

Esta constituição prevalece sobre outras práticas do projeto. Emendas são feitas com
`/speckit-constitution`, registradas no Git e versionadas em SemVer: MAJOR para remover ou
redefinir um princípio, MINOR para adicionar princípio ou seção, PATCH para redação. Planos
(`/speckit-plan`) e análises (`/speckit-analyze`) MUST verificar a conformidade com os princípios;
qualquer exceção precisa ser justificada por escrito na spec da feature.

**Version**: 1.1.0 | **Ratified**: 2026-12-12 | **Last Amended**: 2026-12-13
