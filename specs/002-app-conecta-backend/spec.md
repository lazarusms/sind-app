# Feature Specification: App conecta ao backend do Sind

**Feature Branch**: `002-app-conecta-backend` (diretório de spec; commits na `main`)

**Created**: 2026-12-12

**Status**: Draft

**Input**: User description: "Ligar o app Android ao backend da 001: as perguntas do chat passam
a ir para POST /perguntas (contrato da 001); o resto (convite, assuntos, documentos, artigo,
síndico) continua fictício. Endereço configurável e chave para voltar ao modo fictício; rede em
texto puro só no build de desenvolvimento; animação de 'Consultando' enquanto espera; os 3
status do contrato viram os blocos da conversa, incluindo um bloco novo de recusa; 'Ver no
documento' não pode quebrar para fontes da API. Testes do mapeamento e dos erros; o mínimo de
dependências."

**Documentos de referência**: `.specify/memory/constitution.md`, `specs/000-app-android/spec.md`,
`specs/001-perguntas-rag/spec.md` e `contracts/perguntas.openapi.yaml`, skill
`sind-design-system`.

---

## Clarifications

### Session 2026-12-12

Respondidas pelo assistente com base no pedido, na constituição e no contrato da 001.

- Q: Qual título o bloco de recusa mostra para cada motivo? → A: `fora_de_escopo`: "Esse assunto
  fica fora das regras do condomínio." · `dado_de_terceiro`: "Informações de outros moradores
  ficam protegidas." · `manipulacao`: "Aqui eu só falo das regras do condomínio." · desconhecido:
  "Não posso responder isso." O texto de baixo é sempre a `mensagem` do backend.
- Q: Quais documentos o bloco "Consultando" mostra e em que ritmo? → A: Os 3 grupos do catálogo
  do backend — "Regimento Interno 2024", "Convenção do Condomínio" e "Atas de assembleia" — um
  por vez, ~600 ms cada. Se a resposta chegar antes, os restantes viram "lido" na hora; se a
  animação acabar antes, o último fica em "lendo…" até a resposta.
- Q: Quais são os tempos de espera e há nova tentativa automática? → A: 5 s para conectar e 20 s
  para ler a resposta; nenhuma nova tentativa automática (o morador usa "Tentar de novo").
- Q: Como o visualizador encontra uma fonte vinda do backend? → A: O app guarda em memória as
  fontes das respostas da sessão, pelo `id`; o visualizador monta a folha com título = artigo,
  trecho grifado, página e data, sem "Texto anterior". Se o app foi fechado e a fonte não está
  mais na memória, aparece "Não consegui abrir este trecho." (mensagem que já existe).
- Q: Como o build escolhe entre backend e fictício? → A: Build de debug usa o backend
  (`http://10.0.2.2:8000`) por padrão; a propriedade Gradle `sind.fake=true` força o fictício; o
  build de release usa o fictício (sem servidor nesta versão).

### Session 2026-12-12 (achado no teste ponta a ponta)

- Q: Por que a primeira pergunta no emulador deu tempo esgotado com o backend no ar? → A: O
  Android 17 (API 37) exige a permissão `ACCESS_LOCAL_NETWORK` para um app falar com endereços da
  rede local, como `10.0.2.2`; sem ela, a conexão é descartada. Virou o FR-010a: o manifesto do
  debug declara a permissão e o app a pede ao abrir, só quando usa o backend.

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Pergunta respondida pelos documentos reais (Priority: P1)

O morador digita "Posso furar parede às 9h de sábado?" e, em vez da resposta fictícia, recebe a
resposta do backend: abertura, frase, cartões de fonte com trecho grifado e, quando for o caso, o
aviso "Regra alterada pela AGE de 12/03/2025. Antes: 8h às 12h."

**Why this priority**: é a razão da feature: o app passa a mostrar o RAG de verdade.

**Independent Test**: backend rodando, app em modo backend; a pergunta acima mostra a fonte "Ata
da AGE de 12/03/2025 · Item 1 · Página 1" e o aviso de alteração.

**Acceptance Scenarios**:

1. **Given** o backend responde `respondida`, **When** o morador envia a pergunta, **Then** o
   turno mostra o bloco de resposta com todas as fontes na ordem recebida e o aviso de alteração
   quando `alteracao` vier preenchida.
2. **Given** a mesma resposta, **When** o morador toca "Ver no documento", **Then** abre o
   visualizador com o documento, a página, o artigo e o trecho com o grifo; a aba "Texto
   anterior" diz que não há versão anterior detalhada.
3. **Given** a resposta, **When** o morador marca "Ajudou"/"Não ajudou", **Then** o comportamento
   é o mesmo de hoje (registro local fictício).

---

### User Story 2 - "Não encontrei" e recusa (Priority: P1)

Para "Posso instalar ar-condicionado na varanda?" o app mostra o bloco "Não encontrei" com os
locais procurados que o backend devolveu. Para "Quem está inadimplente no condomínio?" o app
mostra um bloco novo de recusa: uma frase curta de título e a mensagem do backend, sem botão de
enviar ao síndico.

**Why this priority**: Princípios I e III da constituição precisam aparecer na interface.

**Independent Test**: as duas perguntas acima com o backend rodando.

**Acceptance Scenarios**:

1. **Given** `sem_resposta`, **Then** aparece o bloco "Não encontrei" com cada `procurados`
   (nome + detalhe) e o botão "Enviar pergunta ao síndico" (que continua fictício).
2. **Given** `recusada` com `motivo` `dado_de_terceiro`, **Then** aparece o bloco de recusa com o
   título da categoria e a `mensagem` recebida, anunciado pelo leitor de tela, sem botão.
3. **Given** `recusada` com `fora_de_escopo` ou `manipulacao`, **Then** o mesmo bloco, com o
   título de cada categoria.

---

### User Story 3 - Espera e erro (Priority: P2)

Enquanto o backend responde, o morador vê o bloco "Consultando documentos…" com os documentos
sendo lidos, como hoje. Se o backend estiver desligado, demorar mais de 20 s ou responder erro,
aparece o bloco de erro que já existe, com "Tentar de novo".

**Why this priority**: o backend roda no computador do aluno; ele pode estar desligado.

**Independent Test**: com o backend desligado, a pergunta mostra o erro em até ~5 s; com o
backend lento, em até 20 s.

**Acceptance Scenarios**:

1. **Given** a pergunta enviada, **When** a resposta ainda não chegou, **Then** o bloco
   Consultando mostra os documentos do catálogo passando de "na fila" a "lendo…" a "lido".
2. **Given** backend inacessível, 503, 422, 5xx, JSON inválido ou mais de 20 s, **Then** o turno
   vira o bloco de erro, e "Tentar de novo" refaz a pergunta.

---

### User Story 4 - Voltar ao modo fictício (Priority: P3)

O desenvolvedor pode gerar o app em modo fictício (sem backend) para demonstrar a interface
sem rede; o build de release não fala com nenhum servidor nesta versão.

**Independent Test**: gerar com a chave de modo fictício e ver as respostas do fake.

**Acceptance Scenarios**:

1. **Given** a chave de modo fictício ligada, **Then** o app se comporta exatamente como antes
   desta feature.

### Edge Cases

- Resposta `respondida` sem fontes (violaria o contrato) → tratada como "Não encontrei"
  (regra que o app já tem).
- Campos desconhecidos no JSON (backend evoluiu) → ignorados.
- `motivo` desconhecido numa recusa → título genérico "Não posso responder isso." com a
  `mensagem` recebida.
- Fonte cujo `grifo` não está no `trecho` → trecho mostrado sem grifo (nunca quebra).
- Pergunta reenviada com "Tentar de novo" enquanto outra está em andamento → ignorada (regra atual
  de "ocupado").
- Morador nega a permissão de rede local (Android 17+, debug) → a pergunta vira o bloco de erro
  (o app não quebra); a permissão é pedida de novo na próxima abertura.
- O app é girado/recriado durante a espera → o turno continua no ViewModel (comportamento atual).

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: O app MUST enviar cada pergunta válida ao backend do Sind conforme o contrato
  `specs/001-perguntas-rag/contracts/perguntas.openapi.yaml` e MUST NOT incluir chave de API,
  unidade ou outro dado do morador além do texto da pergunta.
- **FR-002**: `respondida` MUST virar o bloco de resposta existente com `abertura`, `frase`,
  `fontes` (todos os campos) e `alteracao`.
- **FR-003**: `sem_resposta` MUST virar o bloco "Não encontrei" com os `procurados` recebidos.
- **FR-004**: `recusada` MUST virar um bloco novo de recusa: título curto por `motivo` (ver Clarifications) + a
  `mensagem` recebida, região viva, sem botão de enviar ao síndico, feito com a skill
  `sind-design-system`.
- **FR-005**: Falha de rede, tempo esgotado (5 s para conectar, 20 s de leitura, sem nova tentativa automática), HTTP diferente de 200 ou corpo fora
  do contrato MUST virar o bloco de erro existente, com "Tentar de novo".
- **FR-006**: Enquanto espera, o app MUST mostrar o bloco "Consultando" com os documentos do
  catálogo do backend (Regimento, Convenção, Atas) avançando de estado (~600 ms cada).
- **FR-007**: "Ver no documento" para uma fonte vinda do backend MUST abrir o visualizador com
  documento, página, artigo, data e o trecho grifado; sem versão anterior detalhada.
- **FR-008**: Convite, assuntos, documentos, feedback, envio ao síndico e área do síndico MUST
  continuar com os dados fictícios atuais.
- **FR-009**: O endereço do backend MUST ser configurável no build; o build de desenvolvimento
  aponta para o computador que roda o emulador. Uma chave de build MUST permitir voltar ao modo
  fictício (`sind.fake=true`); o build de release usa o fictício nesta versão.
- **FR-010**: Tráfego sem criptografia MUST ser permitido só no build de desenvolvimento e só para
  o computador local (endereço do emulador e localhost). O build de release MUST NOT permitir
  texto puro.
- **FR-010a**: No Android 17+, o build de desenvolvimento MUST pedir ao morador a permissão de
  acesso à rede local (sem ela, o sistema descarta a conexão com o backend local e a pergunta só
  falha depois do tempo esgotado). O build de release não pede essa permissão.
- **FR-011**: A feature MUST NOT adicionar bibliotecas novas se as já existentes no app bastarem.
- **FR-012**: Testes automatizados MUST cobrir o mapeamento dos 3 status a partir dos exemplos do
  contrato e o tratamento de erro HTTP (503, 422, 500, corpo inválido, falha de conexão).

### Key Entities

- **Resultado da pergunta** (do contrato 001): status + resposta | procurados | motivo/mensagem.
- **Evento da pergunta** (app): Consultando, Respondida, SemResposta e o novo **Recusada**
  (motivo, mensagem).
- **Estado do turno** (app): Consultando, Respondido, SemResposta, Erro e o novo **Recusado**.
- **Permissão de rede local** (debug, Android 17+): pedida na abertura do app.
- **Fonte em cache**: as fontes da última resposta guardadas em memória para o visualizador.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: As perguntas de obras no sábado, ar-condicionado e inadimplência mostram,
  respectivamente, resposta com fonte e aviso, "Não encontrei" e recusa, com o backend local.
- **SC-002**: Com o backend desligado, o morador vê o erro e o botão "Tentar de novo" em até
  5 s; com o backend travado, em até 21 s; o app nunca fecha sozinho.
- **SC-003**: "Ver no documento" abre o trecho em 100% das fontes vindas do backend.
- **SC-004**: 0 bibliotecas novas no app; 0 chaves de API no app.
- **SC-005**: Testes unitários do mapeamento e dos erros passando, junto com os testes que já
  existiam.

## Assumptions

- O backend roda no mesmo computador do emulador (`10.0.2.2:8000`); aparelho físico exige trocar
  o endereço no build.
- Sem SSE: a animação de "Consultando" é local, não reflete a leitura real do backend.
- O visualizador não tem o artigo completo para fontes da API (o backend não tem `GET /fontes`);
  mostra o trecho da fonte.
- Feedback e "Enviar ao síndico" continuam fictícios até existirem endpoints.
