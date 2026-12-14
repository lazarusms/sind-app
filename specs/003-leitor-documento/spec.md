# Feature Specification: Documento completo no app, voltar ao início e transições

**Feature Branch**: `003-leitor-documento` (diretório de spec; commits na `main`)

**Created**: 2026-12-13

**Status**: Draft

**Input**: Pedidos do Mathaus testando no emulador (13/12, 20:51): "sentindo falta de um botão
de retornar aqui"; "ter acesso ao documento já no app: clico em ver no documento e ele abre a
convenção mesmo, no artigo citado"; e o print mostrou o texto do menu "fantasma" por trás da
conversa.

**Documentos de referência**: constituição v1.1.0, `specs/000-app-android/spec.md`,
`specs/001-perguntas-rag/contracts/perguntas.openapi.yaml`, `specs/002-app-conecta-backend/spec.md`,
skill `sind-design-system`.

---

## Clarifications

### Session 2026-12-13

Respondidas pelo assistente com base nos pedidos e na constituição.

- Q: O que o "botão de retornar" da conversa faz, já que a conversa é a primeira tela? → A: Volta
  ao início: limpa a conversa e mostra de novo a saudação, os assuntos e as sugestões. Aparece na
  barra do topo só quando já existe pelo menos uma pergunta; o gesto/botão "voltar" do Android faz
  o mesmo nesse caso (em vez de fechar o app).
- Q: "Abrir o documento" é o PDF ou o texto? → A: O texto completo do documento, artigo por
  artigo, com o número da página de cada trecho, na "folha" clara que o app já usa. É acessível
  (leitor de tela, texto grande, modo escuro) e permite destacar o artigo citado; o PDF não.
- Q: O que fica destacado? → A: O artigo/item citado inteiro ganha uma faixa lateral e o rótulo
  "Trecho citado"; dentro dele, o `grifo` em amarelo. A tela já abre rolada até ele.
- Q: E no modo fictício (sem backend)? → A: Continua abrindo o visualizador de trecho atual.
- Q: O que causava o texto "fantasma"? → A: A transição padrão entre telas é um esmaecimento
  cruzado (crossfade): durante a animação, as duas telas aparecem sobrepostas e semitransparentes.
  No emulador sem GPU a animação é lenta e fica visível. Troca por deslizar lateral, sem
  transparência.

### Session 2026-12-14 (emenda: biblioteca real)

- Q: A Área do síndico vira real? → A: Não (decisão do Mathaus, 14/12): envio de PDF, pendentes
  e resumo continuam protótipo de interface; a ingestão é pelo `ingest.py`. Só a **Biblioteca**
  passa a mostrar os documentos reais do backend, e tocar num documento abre o leitor no início.
- Q: E a linha "Regimento 2024 · Convenção · 6 atas" do início? → A: Passa a ser montada da mesma
  lista (hoje: "Regimento 2024 · Convenção · 3 atas").

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Ver o documento inteiro no artigo citado (Priority: P1)

O morador recebe "Sim. Obras com ruído são permitidas aos sábados das 9h às 13h." e toca em "Ver
no documento". Abre a Ata da AGE de 12/03/2025 inteira, já rolada no Item 1, com o item marcado
como "Trecho citado" e o grifo em amarelo. Ele pode rolar e ler o documento todo.

**Independent Test**: com o backend, tocar "Ver no documento" em respostas da convenção, do
regimento e de uma ata; cada uma abre o documento certo no artigo/item certo.

**Acceptance Scenarios**:

1. **Given** uma resposta com fonte "Convenção do Condomínio · Art. 9º, § 3º", **When** toca "Ver no
   documento", **Then** abre a Convenção completa, rolada até o Art. 9º, com o § 3º marcado e o
   grifo em amarelo.
2. **Given** o documento aberto, **When** rola, **Then** vê todos os artigos/itens na ordem, cada
   um com a página.
3. **Given** o backend fora do ar ao abrir, **Then** mostra "Não consegui abrir o documento." e um
   botão para tentar de novo.

### User Story 2 - Voltar ao início da conversa (Priority: P1)

Depois de algumas perguntas, o morador toca o botão de voltar no topo (ou o voltar do Android) e
volta para o início: saudação, assuntos e perguntas sugeridas.

**Acceptance Scenarios**:

1. **Given** a conversa com perguntas, **Then** o topo mostra o botão "Voltar ao início".
2. **When** toca nele ou no voltar do Android, **Then** a conversa é limpa e aparecem as sugestões.
3. **Given** o início sem perguntas, **Then** não há botão de voltar e o voltar do Android sai do
   app (como hoje).

### User Story 3 - Trocar de tela sem texto sobreposto (Priority: P2)

Ao abrir ou fechar Ajustes, Documentos e o visualizador, as telas deslizam de lado; nenhuma fica
semitransparente por cima da outra.

### User Story 4 - Biblioteca com os documentos reais (Priority: P2)

Em "Documentos", o morador vê a Convenção, o Regimento Interno 2024 e as 3 atas que o Sind
realmente consulta, com data e status; tocar num deles abre o documento completo no início.

**Acceptance Scenarios**:

1. **Given** o backend, **Then** a Biblioteca lista 5 documentos (convenção, regimento, 3 atas) e o
   Regimento aparece "Revogado em parte" (Arts. 14 e 25 alterados por ata).
2. **When** toca num documento, **Then** abre o leitor no início do documento.
3. **Given** o modo fictício, **Then** a Biblioteca continua como antes (sem abrir).

### Edge Cases

- Fonte sem `documentoId` (modo fictício ou backend antigo) → abre o visualizador de trecho atual.
- `artigo` citado que não existe no documento → abre o documento no topo, sem marcação.
- Grifo que não está no texto do bloco → bloco marcado sem grifo.
- Documento desconhecido no backend → 404 → mensagem de erro com "Tentar de novo".

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: O backend MUST oferecer o texto completo de cada documento indexado, em blocos na
  ordem do documento, cada bloco com referência (artigo, parágrafo, item, preâmbulo, abertura,
  encerramento), página e texto.
- **FR-002**: Cada `Fonte` devolvida por `POST /perguntas` MUST incluir o identificador do
  documento (`documentoId`), sem mudar os campos existentes.
- **FR-003**: "Ver no documento" de uma fonte com `documentoId` MUST abrir o documento completo,
  rolado até o primeiro bloco do artigo/item citado, com os blocos citados marcados ("Trecho
  citado" + faixa lateral) e o grifo em amarelo.
- **FR-004**: Sem `documentoId`, "Ver no documento" MUST continuar abrindo o visualizador atual.
- **FR-005**: Com pelo menos uma pergunta na conversa, a barra do topo MUST mostrar "Voltar ao
  início", e ele e o voltar do Android MUST limpar a conversa e mostrar o início.
- **FR-006**: A navegação entre telas MUST usar deslizar lateral, sem telas semitransparentes
  sobrepostas.
- **FR-007**: Tudo segue a skill `sind-design-system` (tokens, toque ≥ 44 dp, região viva,
  marcação não só por cor).

- **FR-008**: O backend MUST listar os documentos indexados (id, nome, tipo, data, resumo e artigos
  alterados por ata, calculados dos próprios documentos); a Biblioteca do app MUST usar essa lista
  quando estiver ligada ao backend, e tocar num item MUST abrir o documento completo no início.
- **FR-009**: A linha de documentos do início MUST refletir a mesma lista.

### Key Entities

- **DocumentoCompleto**: id, documento, tipo, data, blocos.
- **BlocoDocumento**: ref (ex.: "Art. 9º, § 3º", "Item 2", "Preâmbulo"), pagina, texto.

## Success Criteria *(mandatory)*

- **SC-001**: Em 100% das fontes do gabarito (backend), o documento aberto contém um bloco com o
  artigo/item da fonte.
- **SC-002**: O morador chega ao artigo citado num toque, sem rolar.
- **SC-003**: Nenhuma captura de tela durante a navegação mostra duas telas sobrepostas.
- **SC-004**: Gabarito do backend e testes do app continuam passando.

## Assumptions

- Os documentos são os 5 PDFs fictícios; o texto vem da mesma ingestão do RAG.
- Sem busca dentro do documento nesta versão.
