# Research: Perguntas com RAG (backend do Sind)

Fase 0. Cada item: decisão, por quê, alternativas.

## R1. Pipeline RAG igual ao Colab da aula

- **Decision**: `PyPDFLoader` por arquivo → metadados do catálogo (`documento`, `tipo`, `data`) +
  `page` (0-based do loader, convertido para 1-based) → `RecursiveCharacterTextSplitter(
  chunk_size=1000, chunk_overlap=200, separators=["\nArt. ", "\nItem ", "\n§ ", "\n\n", "\n", " "],
  keep_separator=True)` → `HuggingFaceEmbeddings("mixedbread-ai/mxbai-embed-large-v1",
  encode_kwargs={"normalize_embeddings": True})` → `FAISS.from_documents` → `save_local(
  "backend/faiss_index")`. Na consulta, `FAISS.load_local(..., allow_dangerous_deserialization=True)`
  (índice gerado por nós) e `as_retriever(search_kwargs={"k": 3})`.
- **Rationale**: é o que a disciplina ensinou e o que será avaliado; os separadores fazem cada
  artigo/item cair inteiro num trecho (a skill `documento-condominio` garante artigos < 800
  caracteres).
- **Alternatives**: Chroma (não visto na aula); chunking semântico (complexidade sem ganho com
  documentos curtos e bem formatados).

## R2. Prefixo de consulta do mxbai

- **Decision**: usar o prompt de consulta recomendado pelo modelo
  ("Represent this sentence for searching relevant passages: ") só na pergunta, via
  `query_encode_kwargs={"prompt": ...}`; documentos sem prefixo.
- **Rationale**: o mxbai é treinado assim; melhora a recuperação de perguntas curtas.
- **Alternatives**: sem prefixo (como no Colab). Se a suíte `recuperacao` passar igual sem
  prefixo, fica sem, para ficar idêntico ao Colab — decisão tomada pelo teste.
- **Resultado (2026-12-12)**: mesmo placar com e sem prefixo (7/8 com trecho por página, 8/8 com
  trecho por artigo). Decisão final: **sem prefixo**, igual ao Colab.

## R3. Referência do artigo/item por regex

- **Decision**: após o split, para cada trecho, `ref` = primeiro match de
  `^(Art\. \d+º?)` / `^(§ \d+º|Parágrafo único)` / `^(Item \d+)` por linha; se o trecho começa num
  parágrafo, herda o último `Art.` visto no mesmo documento (ex.: "Art. 14, § 2º"). Trechos sem
  match (preâmbulo, abertura de ata) recebem `ref = "Preâmbulo"`/`"Abertura"`.
  O rodapé do PDF ("Residencial ... · Página N") é removido antes do split.
- **Rationale**: a fonte precisa de "artigo" estável e verificável sem depender do LLM.
- **Alternatives**: pedir ao LLM o artigo (viola Princípio I: pode alucinar).

## R4. Montagem das fontes: LLM escolhe, código preenche

- **Decision**: cada trecho entra no prompt com cabeçalho `[T1 · Regimento Interno 2024 · Art. 14 ·
  p. 7 · 10/02/2024]`. O LLM devolve JSON
  `{"encontrado": bool, "abertura", "frase", "fontes": [{"trecho_id": "T1", "grifo": "..."}],
  "alteracao": {"ata", "antes"} | null}`. O código troca `trecho_id` pelos metadados reais e o
  texto do trecho; descarta ids inexistentes.
- **Rationale**: Princípio I — documento/página/data nunca vêm do texto livre do modelo; o JSON
  fica pequeno (economiza tokens no limite de 8k/min).
- **Alternatives**: LLM escreve a `Fonte` inteira (mais tokens e risco de página errada).

## R5. Regra mais recente (Princípio IV)

- **Decision**: os trechos entram no prompt ordenados por data (mais recente primeiro) e a regra 4
  do prompt manda usar o mais recente e preencher `alteracao`. O pós-processamento reforça: se uma
  das fontes é ata com data posterior a outra fonte de regimento/convenção e o texto da ata cita o
  artigo dessa fonte, a ata vira `fontes[0]` e `alteracao.ata` = "AGE de DD/MM/AAAA" (do catálogo);
  `antes` vem do LLM e, se faltar, do padrão "que previa/permitia ... (valor)" na própria ata.
- **Rationale**: o LLM resolve o caso geral; o código garante o caso testado.
- **Alternatives**: tabela fixa de alterações (não generaliza para atas novas).

## R6. Porteiro com Gemini Decisions

- **Decision**: `genai.Client(api_key=GEMINI_API_KEY, http_options={"api_version": "v1beta"})`,
  `client.decisions.create(model="gemini-decision-1", input=pergunta, questions={"categoria":
  {"type": "choice", "instructions": ..., "criteria": {4 categorias com descrição}}})`; usa
  `answers["categoria"].choice` e `.confidence`. Timeout 10 s. Formato já validado por
  `backend/testar_chaves.py` (resposta `regra_condominio`, confiança 0,99).
- **Rationale**: classificação estruturada com confiança, sem gastar tokens do Groq.
- **Alternatives**: só o few-shot no Groq (vira o fallback, `PORTEIRO=groq`).

## R7. Fallback few-shot no ChatGroq

- **Decision**: mesmo `ChatGroq` com prompt curto: 4 categorias, 6 exemplos (1–2 por categoria),
  saída JSON `{"categoria", "confianca"}` via `JsonOutputParser`, `max_tokens` baixo. Usado quando
  `PORTEIRO=groq` ou quando o Decisions falha (exceção/timeout).
- **Rationale**: few-shot visto em aula; mantém o sistema funcionando sem a chave do Gemini.

## R8. Gerador ChatGroq

- **Decision**: `ChatGroq(model=os.getenv("GROQ_MODEL", "openai/gpt-oss-120b"), temperature=0.1,
  max_tokens=600)`; para o gpt-oss, pedir esforço de raciocínio baixo (`reasoning_effort="low"`,
  se a versão do langchain-groq instalada aceitar — conferir na implementação) para gastar menos
  tokens. Cadeia LCEL: `{"contexto": retriever | formatar, "pergunta": passthrough} | prompt |
  llm | JsonOutputParser()` e validação Pydantic do JSON (R4).
- **Rationale**: Colab da aula; temperatura baixa para respostas estáveis.
- **Alternatives**: gpt-oss-20b (mais barato; fica configurável por `GROQ_MODEL`).

## R9. Erros e limites

- **Decision**: 422 validação; 503 para índice ausente, chave ausente, Groq/Decisions fora ou
  429 do Groq (com `Retry-After` repassado quando existir); 500 só para bug. Corpo de erro
  `{"erro": "...", "detalhe": "..."}` sem chave nem pergunta.
- **Rationale**: o app já tem o estado "Erro de consulta" para não-200.

## R10. Log por pergunta

- **Decision**: `backend/logs/perguntas.jsonl`, uma linha: `ts`, `tamanho`, `porteiro`
  (classificador, categoria, confiança), `recuperados` (documento + ref), `status`, `ms`,
  `tentativas_llm`. Nunca o texto da pergunta nem da resposta.
- **Rationale**: Princípio III e FR-015; suficiente para depurar recuperação e para o SC-007.

## R11. Avaliação

- **Decision**: `gabarito.yaml` com 12 itens (ver data-model). `test_recuperacao.py` parametrizado
  pelos 8 itens respondíveis: aceita se algum dos 3 trechos tem `documento` e `ref` iguais a uma
  das fontes aceitas. `test_avaliacao.py` (marker `llm`, pulado sem chaves) chama o serviço via
  `TestClient`, compara `status`, `motivo` e `fontes[0]` (documento + artigo), `alteracao` não
  nula quando esperada; `time.sleep(20)` entre itens que chamam o Groq.
- **Rationale**: Princípio VI; comparar fonte/status evita testes frágeis por texto de horário.

## R12. Um trecho por artigo (ajuste após a 1ª rodada do gabarito)

- **Decision**: antes do `RecursiveCharacterTextSplitter` (que continua 1000/200 com os mesmos
  separadores), cada página é dividida em blocos de um artigo com seus parágrafos, ou um item de
  ata (`blocos_por_artigo` em `app/indice.py`). Resultado: 70 trechos (antes 29).
- **Rationale**: as páginas têm menos de 1000 caracteres, então o splitter sozinho gerava 1
  trecho por página com 2–4 artigos misturados. Na pergunta do lixo, os Arts. 23–25 juntos
  diluíram o embedding e a fonte ficou fora do top-3 (recuperação 7/8). Com 1 artigo por trecho:
  8/8, com e sem prefixo de consulta.
- **Alternatives**: chunk_size menor (não resolve: páginas de 300 caracteres continuariam
  inteiras); trocar para `intfloat/multilingual-e5-base` com `query:`/`passage:` (desnecessário:
  o ajuste de chunk bastou; fica registrado como próximo passo se a recuperação cair abaixo
  de 7/8 com documentos novos).

## R13. Embeddings em CPU e float32

- **Decision**: `HuggingFaceEmbeddings(model_kwargs={"device": "cpu", "model_kwargs":
  {"dtype": "float32"}})`, configurável por `EMBEDDINGS_DEVICE`.
- **Rationale**: o torch instalado não tem kernel para a GPU desta máquina ("no kernel image is
  available"); em CPU o modelo carregava em float16 e a ingestão levava 138 s; em float32, 34 s.

## R14. Aviso de alteração só quando o valor citado mudou (correção, Princípio V)

- **Decision**: a ata continua podendo ser `fontes[0]`, mas `alteracao` só é preenchida quando a
  resposta (abertura + frase) cita algum valor (horário, prazo, número) que aparece na redação
  nova da ata e não aparece no valor anterior (`antes`). Sem valor alterado na resposta →
  `alteracao: null`. A regra 4 do prompt diz o mesmo ao modelo.
- **Rationale**: na 1ª rodada, "obra no domingo" trouxe "alterado pela AGE de 12/03/2025 (antes
  8h às 12h)", o que confunde: a proibição de domingo é a mesma desde 2024.
- **Alternatives**: confiar só no modelo (ele já tinha errado esse caso); tabela fixa de partes
  alteradas (não generaliza).

## R15. Modo demonstração no console (FR-018)

- **Decision**: `app/demo.py` com `rich` (painéis e tabelas coloridos), ativado por
  `SIND_DEMO=1`. Dados de cada etapa: probabilidades das 4 categorias vêm de
  `answers["categoria"].probabilities` do Gemini Decisions; similaridade dos trechos vem de
  `FAISS.similarity_search_with_score` (distância L2 ao quadrado de vetores normalizados →
  similaridade = 1 − d/2), calculada só no modo demo; tokens vêm de `usage_metadata` do
  `AIMessage`; o raciocínio vem de `ChatGroq(reasoning_format="parsed")`, que devolve o
  pensamento do gpt-oss em `additional_kwargs["reasoning_content"]` (testado em 2026-12-13) sem
  mudar o conteúdo da resposta. Só no modo demo.
- **Rationale**: o vídeo precisa mostrar que a IA realmente roda (pedido do Mathaus), sem
  persistir a pergunta (Princípio III) e sem mudar contrato ou gabarito.
- **Alternatives**: SSE para o app (fora do escopo da 001); log em arquivo com a pergunta
  (viola FR-015); LangSmith/tracing externo (mais uma conta e dados saindo da máquina).

## R16. Perguntas livres: encerramento separado, cabeçalho no trecho e embeddings multilíngues

Achado: o Mathaus leu as atas e perguntou com as próprias palavras ("manutenção dos elevadores",
"convidados na piscina"); deu "Não encontrei". Princípio V: viraram itens do gabarito (14–21) junto
com 12 perguntas naturais sobre artigos (22–33). Recuperação antes: **21/29**.

Experimento (mesmo índice, 29 perguntas respondíveis, % = fonte certa entre os k trechos):

| embeddings | encerramento separado | cabeçalho do documento no trecho | k=3 | k=4 | k=5 |
|---|---|---|---|---|---|
| mxbai-embed-large-v1 (aula) | não | não | 21 | 21 | 23 |
| mxbai | sim | não | 24 | 24 | 24 |
| mxbai + prompt de consulta | sim | sim | 25 | 25 | 25 |
| **multilingual-e5-base** (`query:`/`passage:`) | não | não | 27 | 28 | 28 |
| **multilingual-e5-base** | sim | sim | **29** | **29** | **29** |

- **Decision**: `intfloat/multilingual-e5-base` com prefixos `query: ` na pergunta e `passage: `
  no trecho; encerramento da ata em trecho próprio; cada trecho indexado começa com
  "documento (tipo, data) · artigo"; **k continua 3** (aumentar k não ajudou o e5 e só aumentaria
  tokens no Groq, que tem limite de 8 mil/min). Porteiro: critérios ajustados (FR-003a).
- **Rationale**: o mxbai foi treinado sobretudo em inglês; as perguntas e os documentos são em
  português. O e5 multilíngue é menor (~1,1 GB contra ~1,3 GB) e acertou todas. O cabeçalho
  ajuda perguntas que citam "assembleia", "ata" ou "regimento".
- **Alternatives**: k=5 com mxbai (25/29, mais tokens); `multilingual-e5-large` (não foi preciso).
- **Consequência**: a constituição foi emendada (v1.1.0) porque ela fixava o mxbai.
