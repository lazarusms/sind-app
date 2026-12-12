# Feature Specification: App Android do Sind (estado atual, só interface)

**Feature Branch**: `000-app-android` (spec retroativa: descreve o código que já existe em `app-android/`, versão 0.1.0)

**Created**: 2026-12-11

**Status**: Draft (retrato do código atual; nada foi alterado no app)

**Input**: User description: "Leia o código em app-android (sem alterar nada), o README e o Sind-especificacao-de-interface.pdf. Escreva specs/000-app-android/spec.md usando o template, descrevendo o app como ele está hoje: telas, fluxos, validações, o que vem do FakeSindRepository e as pendências. Marque onde o código diverge do PDF."

**Fontes lidas**: `Sind-especificacao-de-interface.pdf` (v1, 10/12/2026, 18 páginas), `app-android/README.md`, `app-android/CLAUDE.md` e todo o código em `app-android/app/src/main` e `app/src/test`.

**Convenção de marcação**:

- **⚠ DIVERGE DO PDF**: o código faz diferente do que o PDF pede.
- **＋ ALÉM DO PDF**: o código tem algo que o PDF não menciona. Não é erro, mas precisa entrar na spec ou sair do app.
- **🧪 FAKE**: o comportamento ou o dado vem do `FakeSindRepository` e vai mudar quando houver backend.
- A tabela completa de divergências fica na seção [Divergências entre o código e o PDF](#divergências-entre-o-código-e-o-pdf).

---

## Visão geral

O Sind é um app em que o morador pergunta sobre as regras do condomínio e recebe uma resposta curta, sempre com a fonte (documento, artigo, página e trecho grifado). O app Android implementa hoje **só a interface** das 10 telas do PDF. Todos os dados são fictícios ("Residencial Jardim das Palmeiras") e vêm do `FakeSindRepository`, em memória. O app não pede a permissão `INTERNET`.

- **⚠ DIVERGE DO PDF**: o PDF descreve um app **Flutter (iOS e Android)** e traz os tokens prontos em Dart (`lib/theme/sind_tokens.dart`). O código é **Android nativo**: Kotlin 2.5, Jetpack Compose (Material 3, sem layouts XML), Navigation 3, DataStore, minSdk 26, targetSdk 37. Os tokens do PDF foram portados para `core/designsystem`. É uma decisão de projeto, mas o PDF ainda não registra isso.

### Mapa das telas

| # (PDF) | Tela | Código | Rota |
|---|---|---|---|
| 01 | Abertura | `ui/splash/SplashScreen.kt` | `Route.Splash` |
| 02 | Entrar no condomínio | `ui/join/JoinScreen.kt` + `JoinViewModel.kt` | `Route.Join` |
| 03 | Início (chat vazio) | `ui/chat/ChatScreen.kt` (`HomeContent`) | `Route.Chat` |
| 04 | Consultando documentos | `ui/chat/ChatComponents.kt` (`ConsultingBlock`) | turno dentro de `Route.Chat` |
| 05 | Resposta com fonte | `AnswerBlock` + `SourceCard` | turno dentro de `Route.Chat` |
| 06 | Sem resposta | `NoAnswerBlock` | turno dentro de `Route.Chat` |
| 07 | Visualizador de fonte | `ui/source/SourceViewerScreen.kt` | `Route.Source(fonteId, grifo)` |
| 08 | Biblioteca de documentos | `ui/library/LibraryScreen.kt` | `Route.Library` |
| 09 | Ajustes (menu) | `ui/settings/SettingsScreen.kt` | `Route.Settings` |
| 10 | Área do síndico | `ui/sindico/SindicoScreen.kt` + `SindicoViewModel.kt` | `Route.Sindico` |
| — | Erro de consulta | `ErrorBlock` (＋ ALÉM DO PDF) | turno dentro de `Route.Chat` |

As telas 04, 05 e 06 não são telas separadas: são **turnos de uma conversa** na mesma tela do Início. Cada pergunta vira um turno (bolha do morador + bloco de estado). Quando existe pelo menos um turno, o conteúdo do Início (saudação, documentos, assuntos, sugestões) some e fica só a linha do condomínio no topo.

### Fluxo de navegação (como está em `ui/SindApp.kt`)

| De | Ação | Para | Pilha |
|---|---|---|---|
| Abertura | Começar | Entrar | substitui a pilha |
| Abertura (com unidade salva) | espera ~800 ms | Início | substitui a pilha |
| Entrar | Entrar (válido) | Início | substitui a pilha |
| Início | sugestão / enviar | turno Consultando → Resposta, Sem resposta ou Erro | mesma tela |
| Resposta | Ver no documento | Visualizador de fonte | empilha |
| Início, Visualizador, Ajustes, Área do síndico | ícone Documentos | Biblioteca | empilha |
| Início, Visualizador, Biblioteca | ícone Menu | Ajustes | empilha |
| Área do síndico | ícone Menu | volta (desempilha) | ＋ ALÉM DO PDF |
| Ajustes | Área do síndico | Área do síndico | empilha |
| Ajustes | Sair → confirmar | Entrar | substitui a pilha |
| Telas internas | Voltar (barra ou gesto) | tela anterior | desempilha |

O fluxo bate com a tabela "Fluxo e regras" do PDF (página 17). As diferenças são a confirmação ao sair e o atalho Menu nas telas internas, marcados abaixo.

---

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Entrar no condomínio com o código de convite (Priority: P1)

Na primeira vez, o morador vê a Abertura, toca em Começar, digita o código de convite, escolhe bloco, apartamento e perfil e entra. Nas próximas vezes, o app pula direto para o Início.

**Why this priority**: sem unidade vinculada não existe Início, e as respostas dependem do condomínio. É a porta de entrada do app.

**Independent Test**: instalar o app limpo, tocar em Começar, digitar `PALM-7K2Q`, escolher bloco B, apto 302, Inquilino, tocar em Entrar e ver "Bom dia/Boa tarde/Boa noite, apto 302." Fechar e abrir de novo: o app vai sozinho para o Início.

**Comportamento atual**

*Abertura (01)*

- Mostra o selo "PROTÓTIPO · DADOS FICTÍCIOS" no topo (＋ ALÉM DO PDF), o logo "Sind." 92 sp com ponto amarelo, "SÍNDICO DIGITAL" e o slogan em itálico.
- Margens 96 topo, 28 laterais, 48 base, somadas à área segura (igual ao PDF).
- Sem unidade salva: botão primário "Começar".
- Com unidade salva: no lugar do botão fica um espaço vazio de 52 dp e, ~800 ms depois, o app vai para o Início. O PDF não diz se o botão aparece nesse caso.
- A splash do sistema (`core-splashscreen`) fica na tela até as preferências do DataStore carregarem, para não piscar o tema errado.

*Entrar no condomínio (02)*

- Logo 34 sp, título "Entrar no condomínio" e subtítulo "Use o código ou o QR code que o síndico enviou."
- **Código de convite**: campo com rótulo visível, placeholder "Ex.: PALM-7K2Q", espaçamento de letras 0,06em, teclado em maiúsculas, sem autocorreção. Ao lado fica o botão QR (52×52).
- Embaixo do campo há uma linha de status que o leitor de tela anuncia (região viva). Ela mostra uma destas mensagens:
  - "Verificando código…" (secondary);
  - ✓ nome do condomínio em success 15/600;
  - o aviso do QR;
  - ou a dica "Teste: PALM-7K2Q (morador) ou PALM-ADM1 (síndico)" (＋ ALÉM DO PDF; 🧪 FAKE).
- **Bloco**: botões iguais com altura 48 e raio 10. O selecionado tem fundo highlight, borda ink 1,5 e texto `onHighlight`. Os blocos vêm do condomínio validado. Antes da validação, o app mostra A, B e C.
- **Apartamento**: campo numérico (52), placeholder "Ex.: 302".
- **Você é**: controle segmentado com "Inquilino" e "Proprietário". O padrão é Inquilino. A opção ativa tem fundo card e borda lineStrong.
- **Entrar**: botão primário fixo na base, acima do teclado.
  - Ele fica sempre habilitado, para que um toque mostre o que falta.
  - Enquanto salva, fica desabilitado e mostra "Entrando…".
  - Ao entrar, salva a unidade no DataStore (condomínio, bloco, apto, perfil, `isSindico`) e substitui a pilha pelo Início.
- **QR**: só mostra o aviso "Leitura de QR ainda não disponível. Digite o código." (⚠ DIVERGE DO PDF: o PDF pede abrir a câmera e preencher o código.)

**Acceptance Scenarios**:

1. **Given** o app instalado sem unidade salva, **When** o morador abre o app, **Then** vê a Abertura com o botão "Começar", e tocar nele leva para Entrar no condomínio sem possibilidade de voltar para a Abertura.
2. **Given** o campo de código vazio, **When** o morador digita `palm-7k2q`, **Then** o campo mostra `PALM-7K2Q`. Cerca de 400 ms depois de parar de digitar aparece "Verificando código…" e, ~450 ms depois (🧪 FAKE), "✓ Residencial Jardim das Palmeiras" em verde.
3. **Given** o morador digita `PALM-XXXX`, **When** a verificação termina, **Then** o campo fica com borda warning e mostra "Código não encontrado. Confira com o síndico."
4. **Given** um código válido e nenhum bloco escolhido, **When** o morador toca em Entrar, **Then** nada é salvo e aparece "Escolha o bloco.", além dos erros que faltarem no apartamento.
5. **Given** código válido, bloco, apartamento `302` e perfil escolhidos, **When** o morador toca em Entrar, **Then** o botão mostra "Entrando…", a unidade é salva e o Início abre com "…, apto 302."
6. **Given** uma unidade salva, **When** o app é aberto de novo, **Then** a Abertura aparece sem o botão Começar e o Início abre após ~800 ms.
7. **Given** o morador digitou `PALM-ADM1`, **When** entra, **Then** a unidade fica marcada como síndico (`isSindico = true`) e os Ajustes mostram "Área do síndico".

---

### User Story 2 - Perguntar e receber uma resposta com a fonte (Priority: P1)

No Início, o morador toca numa pergunta sugerida ou escreve a sua. O app mostra quais documentos está lendo e depois a resposta curta com o cartão de fonte, o trecho grifado e, quando for o caso, o aviso de que uma ata mudou a regra.

**Why this priority**: é a proposta de valor do produto ("A regra ao pé da letra.").

**Independent Test**: depois de entrar, tocar em "Posso furar parede às 9h de sábado?". Ver o bloco "Consultando documentos…" com 3 documentos avançando e depois "Sim." com o cartão do Regimento Interno 2024, Art. 14, §2º, Página 7, o grifo e o aviso "Regra alterada pela AGE de 12/03/2025. Antes: 8h às 12h."

**Comportamento atual**

*Início (03)*

- Barra superior com o logo "Sind." 30 sp e os ícones Documentos e Menu (44×44).
- Linha do condomínio (caption) com o selo "FICTÍCIO" (borda lineStrong, raio 4).
- Saudação Fraunces 100 34 sp, definida pela hora em que a tela foi composta:
  - 5h–11h: "Bom dia";
  - 12h–17h: "Boa tarde";
  - restante: "Boa noite".

  O PDF diz só "pelo horário"; as faixas foram escolhidas no código.
- Subtítulo "Pergunte sobre as regras do prédio. Eu respondo com a fonte." (＋ ALÉM DO PDF).
- Linha de documentos: ✓ success + "Regimento 2024 · Convenção · 6 atas" + "ver". Tocar abre a Biblioteca.
  - ⚠ Esse texto é **fixo no código**. A Biblioteca do fake tem **7 atas**, uma delas "Processando".
- Assuntos: rótulo "ASSUNTOS" e chips em `FlowRow`, que quebram linha. O chip ativo tem fundo highlight, borda ink 1,5 e ícone de check (ajuste de contraste do PDF aplicado). Tocar num chip troca as sugestões sem recarregar a tela.
- Sugestões: linhas de no mínimo 56 com chevron. Tocar envia a pergunta direto.
- Barra de pergunta fixa na base, acima do teclado:
  - campo pílula (mín. 48, até 4 linhas, fundo card, borda lineStrong);
  - placeholder "Pergunte sobre uma regra…";
  - botão enviar circular 48 ink, com seta paper e rótulo "Enviar pergunta". Ele fica com 40% de opacidade quando não dá para enviar.

*Consultando (04)*

- Bolha do morador à direita (máx. 85%, fundo bubble, raio 16/16/4/16).
- Bloco com borda tracejada lineStrong, título "Consultando documentos…" em Fraunces itálico. O leitor de tela anuncia o bloco (região viva).
- Antes do primeiro evento aparece "Procurando os trechos mais relevantes…" (＋ ALÉM DO PDF).
- Uma linha por documento, com bolinha de 10:
  - lido: bolinha success cheia;
  - lendo…: bolinha highlight;
  - na fila: só o contorno lineStrong e o texto em secondary.
- A lista vem dos eventos do repositório. No fake, são os 3 documentos "mais relevantes", e cada um leva 650 ms (🧪 FAKE).

*Resposta com fonte (05)*

- Abertura em Fraunces 500 20 ("Sim.", "Não.", "Até 48 horas antes."…) e a frase em 17, sem bolha.
- Um cartão de fonte por item de `fontes` (empilhados):
  - rótulo FONTE e "Atualizado em {data}";
  - documento 17/600;
  - "{artigo} · Página {n}";
  - trecho com filete e grifo (`HighlightedText`: padding 1×3, raio 2/6/3/6, o grifo quebra linha junto com o texto);
  - link sublinhado "Ver no documento" com alvo de 44.
- O leitor de tela lê o cartão como "Fonte: {documento}, Artigo 14, parágrafo 2º, página 7. Trecho: …" (⚠ DIVERGE DO PDF: acrescenta a página; o PDF diz "Fonte: Regimento Interno 2024, Artigo 14, parágrafo 2º. Trecho: …").
- Aviso de alteração, só quando `alteracao` existe: ícone alert 18 + "Regra alterada pela {ata}. Antes: {antes}." em warning.
- Feedback: pílulas "Ajudou" e "Não ajudou" (44). A selecionada fica com fundo highlight e borda ink.
  - "Não ajudou" mostra "Vou avisar o síndico." e registra a pergunta na fila do síndico.
  - "Ajudou" mostra "Obrigado pelo retorno." (＋ ALÉM DO PDF).
- A resposta é anunciada ao leitor de tela quando chega (região viva).
- Regra de segurança no ViewModel: se uma `Respondida` chegar com `fontes` vazia, ela vira "Sem resposta" (sem lista de onde procurou).

*Erro (＋ ALÉM DO PDF)*

- Se o fluxo do repositório lançar uma exceção, o turno mostra o ícone alert + "Não consegui consultar agora. Verifique a conexão e tente de novo." e o botão secundário "Tentar de novo". O botão apaga o turno e pergunta de novo.

**Acceptance Scenarios**:

1. **Given** o Início sem turnos, **When** o morador toca no chip "Pets", **Then** as sugestões mudam para as de Pets e o chip mostra fundo amarelo, borda e check.
2. **Given** o Início, **When** o morador envia "Posso fazer obra no domingo?", **Then** aparece a bolha, depois o bloco Consultando com 3 documentos avançando de "na fila" para "lendo…" e "lido", e por fim "Não." com o grifo em "vedados aos domingos e feriados" (🧪 FAKE).
3. **Given** uma resposta com fonte na tela, **When** o morador toca em "Não ajudou", **Then** a pílula fica selecionada, aparece "Vou avisar o síndico." e a pergunta entra (ou soma +1 morador) em "Sem resposta" na Área do síndico.
4. **Given** uma pergunta em consulta, **When** o morador tenta enviar outra pergunta ou tocar numa sugestão, **Then** nada acontece até o turno atual terminar.
5. **Given** o repositório falha, **When** o turno termina, **Then** aparece a mensagem de erro com "Tentar de novo", e o toque refaz a mesma pergunta.

---

### User Story 3 - Pergunta sem resposta vai para o síndico (Priority: P2)

Quando os documentos não cobrem a pergunta, o app diz que não encontrou, mostra onde procurou e oferece enviar a pergunta ao síndico.

**Why this priority**: garante a regra central "sem fonte, não há resposta" e fecha o ciclo com o síndico.

**Independent Test**: perguntar "Qual a cor do portão?", ver o bloco "Sem resposta", tocar em "Enviar pergunta ao síndico" e ver a confirmação. Entrar como síndico (`PALM-ADM1`) e ver a pergunta na lista "Sem resposta" da Área do síndico.

**Comportamento atual (06)**

- Frase fixa "Não encontrei isso nos documentos do condomínio." (Fraunces 500 20) e a explicação "Prefiro não adivinhar. O síndico pode responder e, se virar regra, ela entra aqui com a fonte."
- Cartão "ONDE PROCUREI" com ✓ secondary, o nome e o detalhe de cada item. No fake, os itens são fixos (🧪 FAKE):
  - Regimento Interno 2024 · 48 artigos;
  - Convenção do Condomínio · 62 artigos;
  - 6 atas de assembleia · 2023 a 2025.

  O cartão some se a lista vier vazia.
- Botão primário "Enviar pergunta ao síndico". Ao tocar, ele fica desabilitado com "Enviando…" (~500 ms no fake) e depois é trocado por um cartão com borda success 1,5, ✓ e "Enviada ao síndico. A resposta chega aqui, nesta conversa."
- A pergunta entra na fila do síndico. Se já existir uma pergunta igual (sem diferenciar maiúsculas nem acentos), o app soma +1 morador e muda o "quando" para "agora" (🧪 FAKE).

**Acceptance Scenarios**:

1. **Given** uma pergunta que não bate com nenhuma regra do fake, **When** a consulta termina, **Then** aparece o bloco Sem resposta com o cartão "Onde procurei".
2. **Given** o bloco Sem resposta, **When** o morador toca em "Enviar pergunta ao síndico", **Then** o botão vira "Enviando…" e depois a confirmação com borda verde. Não é possível enviar de novo pelo mesmo turno.
3. **Given** a pergunta foi enviada, **When** o síndico responde na Área do síndico, **Then** a pergunta sai da lista do síndico. **A resposta não chega à conversa do morador** (ver pendências).

---

### User Story 4 - Ver a fonte no documento (Priority: P2)

A partir de uma resposta, o morador abre o artigo completo em "papel", com o trecho grifado, e pode comparar com o texto anterior quando uma ata mudou a regra.

**Why this priority**: dá confiança na resposta. O morador confere a regra "ao pé da letra".

**Independent Test**: na resposta sobre furar parede no sábado, tocar em "Ver no documento", ver o Art. 14 com o grifo, abrir a aba "Texto anterior" e ver o §2º antigo riscado com a nota da AGE.

**Comportamento atual (07)**

- Barra com voltar + "Documento" e os ícones Documentos e Menu.
- Abas "Texto vigente" e "Texto anterior" (`Role.Tab`, ~44 de altura). A ativa tem sublinhado de 3 dp highlight e texto ink. A aba escolhida sobrevive a mudanças de configuração.
- Fundo desk. A folha usa `docPaper` (sempre clara), raio 2, as duas sombras do PDF e padding 22×24.
  - Os tons de texto dentro da folha são fixos (docInk, docText2, docSecondary, docLine), para continuarem legíveis no modo escuro.
- Cabeçalho com documento e "Página n" + divisória. Depois vêm o título do artigo (Fraunces 500 20), os parágrafos de contexto (docText2) e o parágrafo citado com grifo.
- O grifo vem da **rota**: a mesma fonte pode responder perguntas diferentes com grifos diferentes. Se o grifo não estiver dentro do texto citado, o app usa o grifo padrão do artigo.
- Aba "Texto anterior":
  - com versão anterior: o texto antigo riscado em warning claro fixo (#A4532A) + a nota, por exemplo "Texto de 10/02/2024, alterado pela AGE de 12/03/2025.";
  - sem versão anterior: "Este trecho não tem versão anterior: está igual desde a aprovação."
- Rodapé com o artigo e "Atualizado em {data}".
- Estados de carregamento: "Abrindo documento…" e, quando o repositório devolve null ou falha, "Não consegui abrir este trecho." (＋ ALÉM DO PDF).
- 🧪 FAKE: só `reg-14-2` (obras) e `reg-25` (lixo) têm contexto e versão anterior. As outras fontes usam o próprio artigo como título e não têm versão anterior.
- ⚠ DIVERGE DO PDF (pendente): o PDF diz "No app real, abrir o PDF na página e rolar até o trecho". Hoje a folha é montada a partir do texto do artigo, não do PDF.

**Acceptance Scenarios**:

1. **Given** a resposta "Sim." sobre obras, **When** o morador toca em "Ver no documento", **Then** abre o Art. 14 com "obras e serviços que produzam ruído são permitidos das 9h às 13h" grifado.
2. **Given** a resposta "Não." sobre domingo, **When** abre a mesma fonte, **Then** o grifo fica em "vedados aos domingos e feriados".
3. **Given** a fonte da piscina (Ata de 22/06/2023), **When** o morador abre "Texto anterior", **Then** vê "Este trecho não tem versão anterior: está igual desde a aprovação."
4. **Given** o modo escuro ligado, **When** o visualizador abre, **Then** o fundo fica escuro (desk), a folha continua clara e o grifo continua amarelo.

---

### User Story 5 - Consultar a biblioteca de documentos (Priority: P3)

O morador vê a lista de convenção, regimento e atas com data e status.

**Why this priority**: é útil, mas secundária. A resposta já traz a fonte.

**Independent Test**: tocar no ícone Documentos e conferir a ordem e os status dos 9 documentos.

**Comportamento atual (08)**

- Barra com voltar + "Documentos" e Menu. Não há o ícone Documentos nessa barra, porque já é a tela de documentos.
- Linha de contexto fixa: "Residencial Jardim das Palmeiras (fictício) · {n} documentos". ⚠ O nome do condomínio está **fixo no código**, em vez de vir da unidade.
- Ordem calculada no app (`ordenarDocumentos`): convenção, regimento e atas da mais nova à mais antiga (pela data ISO).
- Cada item tem no mínimo 64 de altura, nome 17/600, descrição em caption e status à direita (bolinha 8 + palavra 13/600):
  - Vigente: bolinha success cheia, texto secondary;
  - Revogado em parte: bolinha vazia warning, texto warning;
  - Processando: bolinha vazia secondary, texto secondary.
- Tocar num item **não faz nada**. Itens "Processando" ficam desabilitados. Isso segue o protótipo do PDF ("não implementado no protótipo"). O comportamento final, abrir o visualizador na primeira página, está pendente.
- Estado de carregamento: "Carregando documentos…".

**Acceptance Scenarios**:

1. **Given** o Início, **When** o morador toca no ícone Documentos ou na linha de documentos, **Then** vê 9 documentos, com a Convenção primeiro, o Regimento em seguida e as atas de 28/11/2025 até 16/01/2023.
2. **Given** a Biblioteca, **When** o morador olha o Regimento Interno 2024, **Then** vê "Revogado em parte" em warning, com bolinha vazia.

---

### User Story 6 - Ajustar texto, tema e sair do condomínio (Priority: P2)

O morador vê os dados da unidade, liga o texto grande e o modo escuro, abre os documentos e sai do condomínio.

**Why this priority**: acessibilidade (texto grande) e controle da conta.

**Independent Test**: abrir o Menu, ligar "Texto grande" e ver o corpo passar de 17 para 20 sp no app todo. Ligar "Modo escuro", fechar e reabrir o app e ver que as duas opções continuam ligadas.

**Comportamento atual (09)**

- Barra com voltar + "Ajustes" e o ícone Documentos. Não há o ícone Menu, porque esta já é a tela do menu.
- Cartão da unidade: nome do condomínio 17/600 + "Bloco B · Apto 302 · Inquilino". Para síndicos, o app acrescenta " · Síndico" (＋ ALÉM DO PDF).
- Switch "Texto grande" ("Letras maiores em todo o app"): troca a escala tipográfica pelos valores de "texto grande" do PDF (17→20, 15→18, 13→15, 20→24, 28→32, 34→38). Os logos e os números do resumo do síndico não mudam. O ajuste de fonte do sistema continua valendo por cima.
- Switch "Modo escuro": o padrão é seguir o sistema, com a descrição "Seguindo o sistema". Depois de tocar, a escolha fica fixa e a descrição vira "Papel escuro, o grifo continua".
  - Não há como voltar para "seguir o sistema" sem limpar os dados do app.
  - Os switches seguem o PDF: linha de 60, trilho 50×30, botão 24 e trilho highlight quando ligado. O código acrescenta borda e `Role.Switch`.
- Links:
  - "Documentos do condomínio";
  - "Área do síndico", que só aparece quando `isSindico`;
  - "Sair do condomínio" em warning.
- Sair abre a confirmação "Sair do condomínio?" / "Para voltar, você vai precisar do código de convite de novo." com os botões Sair (warning) e Cancelar (＋ ALÉM DO PDF).
  - Confirmar apaga a unidade do DataStore e substitui a pilha por Entrar. A conversa em memória é descartada.
  - Texto grande e modo escuro continuam salvos.

**Acceptance Scenarios**:

1. **Given** o morador entrou com `PALM-7K2Q`, **When** abre os Ajustes, **Then** não vê "Área do síndico".
2. **Given** o morador ligou o Texto grande, **When** reabre o app, **Then** o app continua com o texto grande.
3. **Given** os Ajustes, **When** o morador toca em "Sair do condomínio" e confirma, **Then** volta para Entrar no condomínio, e o botão Voltar não leva de volta ao Início.

---

### User Story 7 - Área do síndico: enviar PDF, responder pendentes e ver o resumo (Priority: P3)

O síndico envia um PDF de regras ou atas, acompanha o processamento, responde as perguntas que ficaram sem resposta e vê o resumo dos últimos 7 dias.

**Why this priority**: necessária para o produto real, mas hoje tudo é simulado.

**Independent Test**: entrar com `PALM-ADM1`, abrir Ajustes → Área do síndico e tocar em "Simular com exemplo". Ver as 3 etapas avançarem. Responder uma pendente com pelo menos 10 caracteres e ver a pendente sair da lista.

**Comportamento atual (10)**

- Barra com voltar + "Área do síndico", Documentos e Menu. Menu aqui faz o mesmo que voltar.
- Cartão "Enviar documento" com:
  - o botão tracejado "Escolher PDF" com ícone de upload, que abre o seletor do sistema filtrado em `application/pdf`;
  - a dica "Atas, regimento, convenção ou regras de áreas comuns. PDF até 20 MB.";
  - o erro de arquivo em warning, quando houver.
- Antes do envio, o cartão também mostra o link "Simular com exemplo" (＋ ALÉM DO PDF; 🧪 FAKE). Ele simula "Ata da AGE de 04/12/2026.pdf" com 6 páginas.
- O PDF escolhido passa pela inspeção local (`PdfInspector`): nome, MIME, tamanho e número de páginas, este último via `PdfRenderer`. Depois vêm as validações de `ArquivoPdf`.
- Progresso em 3 etapas com bolinha de 12 e região viva:
  - "Lendo o PDF ({n} páginas)";
  - "Dividindo em trechos (1 trecho por artigo)";
  - "Indexado".

  Cada etapa mostra "feito", "em andamento" ou nada.
- 🧪 FAKE: as etapas avançam em 0 / 1,1 s / 2,3 s, como no protótipo do PDF.
- O documento enviado **não aparece** na Biblioteca.
- "Sem resposta": lista das pendentes com a pergunta 17, "{n} morador(es) · {quando}", o botão secundário "Responder" (44) e uma divisória. Lista vazia mostra "Nenhuma pergunta pendente."
- Responder abre um diálogo "Responder morador" com:
  - a pergunta entre aspas;
  - o campo "Sua resposta" (3 a 6 linhas, contador {n}/1000);
  - a nota "Anexar como regra/ata: tela a definir.";
  - os botões Enviar ("Enviando…") e Cancelar.

  O diálogo não fecha enquanto envia. Ao concluir, a pendente sai da lista.
- "Últimos 7 dias":
  - 3 números (Fraunces 300, 30) dentro de caixas com borda: 128 perguntas · 117 com fonte · 11 sem resposta;
  - barras por assunto (8 dp, raio 4, fundo bubble, preenchimento ink). O leitor de tela lê cada barra como "{assunto}: {n}%";
  - a nota "Números fictícios." (🧪 FAKE).
- Acesso: a tela só é alcançável pelo link dos Ajustes, que só aparece para síndicos. A rota em si não verifica o perfil.

**Acceptance Scenarios**:

1. **Given** a Área do síndico, **When** o síndico escolhe um PDF com mais de 20 MB, **Then** vê "O PDF passa de 20 MB. Divida em partes menores." e nenhum envio começa.
2. **Given** a Área do síndico, **When** o síndico escolhe um PDF protegido por senha, **Then** vê "Não consegui abrir o PDF. Ele pode estar corrompido ou protegido por senha."
3. **Given** um PDF válido de 12 páginas, **When** o envio começa, **Then** o app mostra "Lendo o PDF (12 páginas)" em andamento, depois "Dividindo em trechos" e por fim as 3 etapas como "feito".
4. **Given** o diálogo de resposta aberto, **When** o síndico envia "ok", **Then** aparece "Escreva uma resposta com pelo menos 10 caracteres." e nada é enviado.
5. **Given** um morador enviou "Qual a cor do portão?" ao síndico, **When** o síndico abre a área, **Then** a pergunta aparece no topo com "1 morador · agora".

---

### Edge Cases

Comportamentos atuais que valem registrar (alguns são defeitos):

- **Substring no "RAG fictício"** (🧪 FAKE): a regra procura palavras-chave como **substring** do texto normalizado. Isso gera respostas erradas:
  - "Qual a localização da academia?" contém "cao" (de "localizacao") e responde sobre **pets**;
  - "carpete" e "competição" contêm "pet";
  - "dia" casa com "diária", "média" etc.

  Não afeta o app real, mas engana quem testa o protótipo.
- **Sugestões que caem em "Sem resposta"** (🧪 FAKE): de propósito, várias sugestões do Início não têm regra no fake e são as mesmas das pendentes do síndico:
  - "Posso instalar ar-condicionado na varanda?";
  - "Gato pode andar solto no corredor?" (a lista de pets não tem "gato");
  - "Preciso pagar taxa de mudança?";
  - "Onde descarto móveis velhos?".
- **Feedback alternado**: o morador pode trocar entre Ajudou e Não ajudou quantas vezes quiser.
  - Cada novo "Não ajudou" soma +1 morador à mesma pendente.
  - Voltar para "Ajudou" não tira a pergunta da fila.
- **Contagem de atas inconsistente**: o Início diz "6 atas" e o "Onde procurei" diz "6 atas de assembleia", mas a Biblioteca lista 7 atas (uma "Processando").
- **Código com hífen**: `CodigoConvite.normalizar` aceita até 14 caracteres (12 + 2 hífens). Hífens não contam para o mínimo e o máximo. A validação de formato (≥ 6 significativos) só dispara a consulta. O fake ignora os hífens ao comparar.
- **Código digitado durante a verificação**: a verificação anterior é cancelada (`collectLatest`). Ao trocar de código, o bloco escolhido é mantido se existir no novo condomínio.
- **Tocar em Entrar com o código ainda verificando**: aparece "Aguarde a verificação do código." no campo.
- **Pergunta passando de 300 caracteres**: o campo aceita até 350, para o contador mostrar o excesso em warning. O envio é bloqueado com "Pergunta longa demais: use até 300 caracteres."
- **Unidade ausente no Início** (não deveria acontecer): o código mostra "Residencial Jardim das Palmeiras" e "apto 302" como valores fixos de reserva.
- **Saudação**: é calculada uma vez por composição e não muda se o app ficar aberto de manhã até a tarde.
- **Conversa**: fica só em memória, presa à entrada `Route.Chat` da pilha. Ela sobrevive a ir e voltar da Biblioteca, do Visualizador e dos Ajustes, mas se perde ao fechar o processo ou ao sair do condomínio.
- **Grifo ausente no trecho**: se `grifo` não estiver dentro de `trecho`, o cartão mostra o texto sem grifo e sem aviso.
- **Envio de PDF repetido**: com um envio em andamento, ainda dá para escolher outro PDF. O novo envio substitui o estado do anterior, mas o fluxo antigo continua rodando até o fim.

---

## Requirements *(mandatory)*

### Functional Requirements

*Entrada e vínculo*

- **FR-001**: O app MUST mostrar a Abertura na inicialização. Sem unidade salva, ela tem o botão "Começar". Com unidade salva, vai sozinha para o Início após ~800 ms.
- **FR-002**: O app MUST vincular o morador a um condomínio por código de convite, bloco, apartamento e perfil (Inquilino/Proprietário), e MUST salvar a unidade no aparelho.
- **FR-003**: O app MUST validar o código no "servidor" (`SindRepository.validarConvite`) depois de 400 ms sem digitação. Enquanto isso, mostra "Verificando código…" e, no fim, o nome do condomínio em success ou o erro em warning.
- **FR-004**: O botão QR MUST abrir a câmera e preencher o código. **Hoje só mostra um aviso.** ⚠ DIVERGE DO PDF.

*Perguntas e respostas*

- **FR-005**: O Início MUST mostrar a saudação pelo horário com o número do apartamento, a linha de documentos, os chips de assunto e as sugestões do assunto ativo.
- **FR-006**: O app MUST mostrar o progresso da consulta documento por documento (na fila / lendo… / lido), refletindo os eventos do repositório.
- **FR-007**: Toda resposta MUST ter pelo menos uma fonte com documento, artigo, página, data e trecho com grifo. Resposta sem fonte MUST virar "Sem resposta" (garantido no `ChatViewModel`).
- **FR-008**: Quando uma ata mudou a regra, o app MUST mostrar "Regra alterada pela {ata}. Antes: {antes}."
- **FR-009**: O morador MUST poder dar feedback (Ajudou / Não ajudou). "Não ajudou" MUST registrar a pergunta para o síndico.
- **FR-010**: Sem resposta, o morador MUST poder enviar a pergunta ao síndico, e o botão MUST ser trocado pela confirmação.
- **FR-011**: O app MUST bloquear uma nova pergunta enquanto a anterior está em consulta.
- **FR-012**: Se a consulta falhar, o app MUST mostrar o erro e a opção "Tentar de novo" (＋ ALÉM DO PDF).

*Fonte e documentos*

- **FR-013**: "Ver no documento" MUST abrir o artigo em folha clara, com o trecho grifado e as abas Texto vigente / Texto anterior.
- **FR-014**: A Biblioteca MUST listar os documentos na ordem convenção, regimento, atas da mais nova à mais antiga, com o status em palavra e bolinha.
- **FR-015**: Tocar num documento da Biblioteca MUST abrir o visualizador na primeira página. **Não implementado** (o protótipo também não fazia).

*Ajustes*

- **FR-016**: Texto grande e modo escuro MUST ficar salvos no aparelho. O padrão do modo escuro é seguir o sistema.
- **FR-017**: "Área do síndico" MUST aparecer só para perfis de síndico ou administradora (hoje: convite `PALM-ADM1`).
- **FR-018**: Sair do condomínio MUST apagar a unidade e voltar para Entrar (hoje com confirmação, ＋ ALÉM DO PDF).

*Área do síndico*

- **FR-019**: O síndico MUST poder escolher um PDF, que é validado localmente antes do envio, e acompanhar as 3 etapas de processamento.
- **FR-020**: O síndico MUST ver as perguntas sem resposta com o número de moradores e quando foram feitas, e MUST poder respondê-las.
- **FR-021**: A resposta do síndico SHOULD poder virar regra ou ata. **Tela a definir no PDF; não implementada.**
- **FR-022**: A resposta do síndico MUST chegar à conversa do morador ("A resposta chega aqui, nesta conversa"). **Não implementado.**
- **FR-023**: O síndico MUST ver o resumo dos últimos 7 dias (3 números + barras por assunto).

### Validações locais (`core/validation`)

O backend continua sendo a autoridade: tudo isto precisa ser validado de novo no servidor. Os erros só aparecem depois que o campo foi tocado ou depois de tocar em Entrar. A exceção é o código inválido, que aparece assim que o servidor responde.

| Campo | Regra | Mensagem |
|---|---|---|
| Código de convite (filtro ao digitar) | Caixa alta automática; só A–Z, 0–9 e hífen; no máximo 14 caracteres | — |
| Código de convite | Vazio | "Digite o código que o síndico enviou." |
| Código de convite | Menos de 6 caracteres sem contar o hífen | "O código tem pelo menos 6 caracteres." |
| Código de convite | Mais de 12 caracteres sem contar o hífen | "Código longo demais. Confira com o síndico." |
| Código de convite | Servidor não encontrou | "Código não encontrado. Confira com o síndico." |
| Código de convite | Entrar antes do fim da verificação | "Aguarde a verificação do código." |
| Bloco | Obrigatório | "Escolha o bloco." |
| Apartamento (filtro) | Só dígitos, até 5 | — |
| Apartamento | Vazio | "Informe o número do apartamento." |
| Apartamento | Começa com 0 | "Número inválido. Ex.: 302" |
| Pergunta (filtro) | Quebra de linha vira espaço; o campo aceita até 350 | — |
| Pergunta | Vazia (depois de `trim`) | "Escreva sua pergunta." |
| Pergunta | Menos de 5 caracteres | "Escreva um pouco mais para eu entender." |
| Pergunta | Mais de 300 caracteres | "Pergunta longa demais: use até 300 caracteres." |
| Pergunta | Sem nenhuma letra | "Escreva a pergunta com palavras." |
| Pergunta | Contador visível a partir de 250 caracteres; fica warning acima de 300 | — |
| Resposta do síndico | Menos de 10 caracteres (depois de `trim`) | "Escreva uma resposta com pelo menos 10 caracteres." |
| Resposta do síndico | Mais de 1000 (o campo aceita até 1050) | "Use até 1000 caracteres." |
| PDF | MIME diferente de `application/pdf` | "Envie um arquivo PDF." |
| PDF | Tamanho desconhecido | "Não consegui ler o arquivo." |
| PDF | 0 bytes | "O arquivo está vazio." |
| PDF | Mais de 20 MB | "O PDF passa de 20 MB. Divida em partes menores." |
| PDF | Não abre (corrompido ou com senha) | "Não consegui abrir o PDF. Ele pode estar corrompido ou protegido por senha." |
| PDF | 0 páginas | "O PDF não tem páginas." |
| PDF | Mais de 300 páginas | "O PDF tem mais de 300 páginas." |

O PDF só pede duas destas regras: "código válido (≥ 6 caracteres)" e "validar código no servidor; erro em warning abaixo do campo". **Todas as outras são ＋ ALÉM DO PDF** e precisam entrar na spec de interface (regra do `CLAUDE.md`: "Toda regra nova de UI ou de negócio entra primeiro na spec").

### O que vem do `FakeSindRepository` (🧪 FAKE)

`SindRepository` é a interface que o backend vai precisar cumprir. Os endpoints previstos estão nos comentários do código. `AppContainer` (em `SindApplication.kt`) cria o `FakeSindRepository`, e para ligar o backend basta trocar essa linha.

| Método | Endpoint previsto | O que o fake faz | Tempo simulado |
|---|---|---|---|
| `validarConvite` | `POST /convites/validar` | `PALM7K2Q` → morador; `PALMADM1` → síndico (sem hífen); o resto → `null`. Condomínio "Residencial Jardim das Palmeiras", blocos A, B e C, `ficticio = true` | 450 ms |
| `assuntos` | `GET /condominios/{id}/assuntos` | 6 assuntos fixos: Barulho e obras (3 sugestões), Áreas comuns (2), Mudança (2), Pets (2), Garagem (1), Lixo (2) | 0 |
| `perguntar` | `POST /perguntas` (SSE) | Normaliza o texto (minúsculas, sem acento) e procura a primeira das 8 regras cujos grupos de palavras **todos** batem. Lê 3 documentos (o principal da regra primeiro) e emite `Respondida` ou `SemResposta` | 650 ms por documento + 250 ms |
| `registrarFeedback` | `POST /perguntas/{id}/feedback` | "Não ajudou" põe a pergunta na fila do síndico | 150 ms |
| `enviarAoSindico` | `POST /perguntas/sem-resposta` | Põe a pergunta na fila; se ela se repetir, soma +1 morador | 500 ms |
| `documentos` | `GET /condominios/{id}/documentos` | 9 documentos: Convenção (Vigente), Regimento 2024 (Revogado em parte), 7 atas de 16/01/2023 a 28/11/2025 (uma Processando, uma Revogado em parte) | 200 ms |
| `artigo` | `GET /fontes/{id}` | Monta o artigo a partir da fonte; só `reg-14-2` e `reg-25` têm contexto e versão anterior | 200 ms |
| `pendentes` | `GET /sindico/pendentes` | `StateFlow` com 4 pendentes iniciais: ar-condicionado (3, há 2 dias), gato (1, ontem), móveis (2, hoje), taxa de mudança (1, hoje) | — |
| `responder` | `POST /sindico/pendentes/{id}/resposta` | Remove a pendente da lista. O texto da resposta é **descartado** | 400 ms |
| `resumoSemana` | `GET /sindico/resumo?dias=7` | 128 / 117 / 11 e 6 barras (Barulho e obras 82%, Áreas comuns 64%, Pets 41%, Garagem 33%, Mudança 22%, Lixo 18%) | 0 |
| `enviarDocumento` | `POST /documentos` + eventos | Emite Lendo → (1,1 s) Dividindo → (1,2 s) Indexado. Não guarda o documento | 2,3 s no total |

**Regras do "RAG fictício"** (em ordem; vale a primeira que bater):

| # | Gatilho (todos os grupos precisam bater) | Resposta | Fonte | Aviso de alteração |
|---|---|---|---|---|
| 1 | {domingo, feriado} + {obra, furar, reforma, barulho, ruido} | "Não." Obras com ruído são proibidas aos domingos e feriados. | Regimento 2024, Art. 14 §2º, p. 7 (grifo "vedados aos domingos e feriados") | — |
| 2 | {furar, furadeira, obra, reforma, barulho, ruido, martel} | "Sim." Permitidas aos sábados das 9h às 13h. | Regimento 2024, Art. 14 §2º, p. 7 | AGE de 12/03/2025. Antes: 8h às 12h |
| 3 | {churrasqueira, salao de festa, reserva} | "Até 48 horas antes." | Regimento 2024, Art. 22 §1º, p. 11 | — |
| 4 | {piscina} | "Das 8h às 22h." | Ata AGE 22/06/2023, Item 2, p. 2 | — |
| 5 | {mudanca, mudar, caminhao} + {horario, hora, quando, pode, dia} | "Em dias úteis, das 8h às 17h." | Regimento 2024, Art. 31, p. 14 | — |
| 6 | {cachorro, cao, caes, animal, animais, pet} | "Sim." Colo ou guia nas áreas comuns. | Convenção, Art. 9º §3º, p. 4 | — |
| 7 | {vaga, garagem, estacionar} + {visita, visitante} | "Não." Vagas só para moradores. | Regimento 2024, Art. 27, p. 13 | — |
| 8 | {lixo, reciclavel, reciclaveis, coleta} + {horario, hora, quando, descer} | "Das 19h às 22h." | Regimento 2024, Art. 25, p. 12 | AGE de 20/01/2025. Antes: 18h às 21h |

Fora do repositório, também são dados fixos de protótipo: o texto "Regimento 2024 · Convenção · 6 atas" no Início, o nome do condomínio na Biblioteca, o envio simulado "Ata da AGE de 04/12/2026.pdf" e a dica dos convites de teste em Entrar.

### Key Entities

Definidas em `core/model/Models.kt` e tratadas no código como o "contrato" com o backend.

- **Condominio**: id, nome, `ficticio`, lista de blocos.
- **Unidade**: condomínio, bloco, apto, perfil (Inquilino/Proprietário) e `isSindico`. É salva no DataStore, mas sem os blocos.
- **Assunto**: nome e perguntas sugeridas.
- **EventoPergunta**: eventos do RAG, nesta ordem: `Consultando(documentos)` → `Respondida(resposta)` ou `SemResposta(procurados)`.
- **DocumentoConsultado**: nome e estado (NaFila, Lendo, Lido).
- **Resposta**: abertura, frase, `fontes` (≥ 1) e `alteracao?`.
- **Fonte**: id, documento, artigo, página, `atualizadoEm`, trecho e grifo (a parte do trecho que responde).
- **Alteracao**: ata e valor anterior.
- **LocalProcurado**: nome e detalhe (por exemplo "48 artigos").
- **Documento**: id, nome, descrição, tipo (Convenção, Regimento, Ata), data ISO e status (Vigente, RevogadoEmParte, Processando).
- **Artigo**: o que o visualizador mostra: documento, página, título, contexto, citado, grifo, rodapé, `atualizadoEm` e `versaoAnterior?` (texto + nota).
- **PerguntaPendente**: id, texto, número de moradores e "quando" (texto livre, como "há 2 dias").
- **ResumoSemana**: perguntas, com fonte, sem resposta e lista (assunto, fração).
- **AppSettings** (preferências locais): `largeText`, `darkMode` (null = seguir o sistema) e `unidade`.

---

## Divergências entre o código e o PDF

### Divergências de comportamento ou de escopo

| # | Assunto | PDF | Código hoje |
|---|---|---|---|
| D-01 | Plataforma | Flutter, iOS e Android; tokens em Dart | Android nativo (Kotlin + Compose); tokens em `core/designsystem` |
| D-02 | QR (02) | "QR abre a câmera e preenche o código" | Só mostra o aviso "Leitura de QR ainda não disponível" |
| D-03 | Visualizador (07) | No app real, abrir o PDF na página e rolar até o trecho | Mostra o artigo montado a partir de texto, sem PDF |
| D-04 | Biblioteca (08) | Tocar num documento abre o visualizador na 1ª página | Toque sem efeito (o protótipo também não fazia) |
| D-05 | Sem resposta (06) | "A resposta chega aqui, nesta conversa." | A resposta do síndico é descartada e nunca chega ao morador; a conversa nem é salva |
| D-06 | Linha de documentos (03) | Reflete os documentos carregados | Texto fixo "Regimento 2024 · Convenção · 6 atas"; a Biblioteca tem 7 atas |
| D-07 | Linha de contexto (08) | "condomínio · total de documentos" | Nome do condomínio fixo no código, em vez de vir da unidade |
| D-08 | Leitor de tela no cartão de fonte | "Fonte: Regimento Interno 2024, Artigo 14, parágrafo 2º. Trecho: …" | Acrescenta ", página 7" |
| D-09 | Modo escuro (09) | Padrão: seguir o sistema | Segue o sistema até o primeiro toque; depois não há como voltar para "seguir o sistema" |
| D-10 | Área do síndico (09/10) | Só para perfis de síndico/administradora | O link é escondido, mas a rota `Sindico` não verifica o perfil; o perfil vem só do código do convite |
| D-11 | Opsz da Fraunces | `font-optical-sizing: auto` | Opsz fixo por estilo (144 nos logos e no display, igual ao tamanho nos outros), porque o Android não faz o automático |
| D-12 | Barra superior | Padding 48 (com a área segura)/8/8/12 | Altura da barra de status + 8/8/8, com o logo deslocado 12 |
| D-13 | Barra de pergunta | Padding 10/16/30; campo com raio 999 | Padding 10/16/14 + barra de navegação; raio 24 (equivale a uma pílula com 48 de altura, mas não cresce como pílula quando o campo fica com várias linhas) |
| D-14 | Texto grande | "Some-se o ajuste de fonte do sistema; testar até 200% sem cortar texto" | Escala aplicada; não há teste a 200% (sem testes de UI) |

### Acréscimos do código (＋ ALÉM DO PDF)

| # | O que o código acrescenta | Onde |
|---|---|---|
| A-01 | Selo "PROTÓTIPO · DADOS FICTÍCIOS" na Abertura | `SplashScreen` |
| A-02 | Dica dos convites de teste embaixo do campo de código | `JoinScreen` |
| A-03 | Opções do perfil "Inquilino" / "Proprietário" (o PDF mostra só o rótulo "Você é") | `Perfil` |
| A-04 | Subtítulo "Pergunte sobre as regras do prédio. Eu respondo com a fonte." | `HomeContent` |
| A-05 | "Procurando os trechos mais relevantes…" antes do primeiro documento | `ConsultingBlock` |
| A-06 | "Obrigado pelo retorno." depois de "Ajudou" | `AnswerBlock` |
| A-07 | Turno de erro com "Tentar de novo" | `ErrorBlock` |
| A-08 | Mensagens "Abrindo documento…", "Não consegui abrir este trecho." e "Carregando documentos…" | Visualizador, Biblioteca |
| A-09 | Confirmação ao sair do condomínio | `SettingsScreen` |
| A-10 | " · Síndico" no cartão da unidade | `SettingsScreen` |
| A-11 | "Simular com exemplo" na Área do síndico | `SindicoScreen` |
| A-12 | Rótulos "feito" e "em andamento" nas etapas do envio | `SindicoScreen` |
| A-13 | Diálogo "Responder morador" com contador e a nota "tela a definir" (o PDF deixa a tela a definir) | `SindicoScreen` |
| A-14 | Atalho Menu nas telas internas; na Área do síndico, Menu volta | `SindApp` |
| A-15 | Segmentado: opção ativa ganha borda lineStrong; switch ganha borda | `Components.kt` |
| A-16 | Todas as validações da tabela acima, exceto o mínimo de 6 no código | `core/validation` |

### Ajustes do PDF já aplicados (conformes)

- `lineStrong` #8F8B80 (claro) e #6E6D68 (escuro), para bordas de controle com contraste ≥ 3:1.
- O chip ativo, o bloco selecionado e a pílula de feedback ganham borda ink 1,5. O chip ativo também ganha um check, para não depender só do amarelo.
- O amarelo nunca é usado como cor de texto. O texto sobre o grifo usa `onHighlight`.
- A folha do documento fica sempre clara, com as duas sombras especificadas. O resto da interface é plano.
- Alvos de toque de no mínimo 44. Botão primário 52, campo de pergunta e botão enviar 48, linhas de 56, 60 e 64.
- Ícones de traço (Lucide, convertidos para `SindIcons.kt`). Sem robô, sparkles ou emoji.
- Regiões vivas em Consultando, Resposta, Sem resposta, status do código e progresso do envio. Ícones com rótulo (Documentos, Menu, Enviar pergunta, Voltar, Ler QR code).

---

## Pendências

Do README (seção "Pendências e próximos passos") e do código:

- [ ] **Backend**: criar `RemoteSindRepository` (Ktor ou Retrofit, com SSE para os eventos do RAG), trocar no `AppContainer` e adicionar a permissão `INTERNET`.
- [ ] **Leitura de QR**: CameraX + ML Kit (D-02).
- [ ] **Visualizador real**: abrir o PDF na página do trecho, tanto pela fonte quanto pela Biblioteca (D-03, D-04).
- [ ] **Área do síndico**: tela "anexar resposta como regra/ata", que o PDF deixa "a definir" (FR-021).
- [ ] **Resposta do síndico na conversa do morador** (D-05, FR-022): hoje não existe nem no fake.
- [ ] **Persistência**: histórico da conversa (hoje fica só em memória).
- [ ] **Testes de UI**: Compose UI test e screenshot tests. Hoje há só testes unitários: `ValidatorsTest` (6) e `FakeSindRepositoryTest` (8).
- [ ] **Ícone**: revisar o ícone do app e o favicon com a versão final do logo.
- [ ] **Dados fixos**: tirar do código o texto "6 atas" do Início e o nome do condomínio da Biblioteca (D-06, D-07).
- [ ] **Modo escuro**: permitir voltar para "seguir o sistema" (D-09).
- [ ] **Perfil de síndico**: verificar o perfil na rota `Sindico` e vir do backend, não só do convite (D-10).
- [ ] **Feedback**: definir o que acontece ao alternar Ajudou / Não ajudou (hoje cada "Não ajudou" soma +1 morador).
- [ ] **Documento enviado**: fazer o documento aparecer na Biblioteca como "Processando" e depois "Vigente".
- [ ] **Spec de interface**: registrar no PDF/spec os acréscimos A-01…A-16 e a troca de Flutter por Android nativo (D-01), ou removê-los do app.
- [ ] **Contrato de `/perguntas`**: o `CLAUDE.md` aponta para `specs/001-perguntas-rag/contracts/`, que ainda não existe.

Fora de escopo agora (segundo o `CLAUDE.md`): multi-condomínio, convite real, painel do síndico com dados reais e publicação na loja.

---

## Success Criteria *(mandatory)*

Critérios para considerar que esta spec descreve fielmente o app 0.1.0 e para avaliar as próximas etapas.

### Measurable Outcomes

- **SC-001**: As 10 telas do PDF podem ser alcançadas em uma sessão, seguindo só o fluxo da tabela "Fluxo de navegação", com os convites `PALM-7K2Q` e `PALM-ADM1`.
- **SC-002**: 100% das respostas mostradas ao morador têm pelo menos um cartão de fonte com documento, artigo, página, data e grifo. Nenhuma resposta aparece sem fonte.
- **SC-003**: Uma pergunta sugerida leva de ~2,2 s a ~3 s da sugestão até a resposta no fake (3 × 650 ms + 250 ms). Com o backend, o tempo de referência deve ser medido de novo.
- **SC-004**: Todas as regras da tabela "Validações locais" têm teste unitário ou cenário de aceitação. Hoje faltam testes unitários para as mensagens de código vazio e longo, bloco e "Aguarde a verificação".
- **SC-005**: Com "Texto grande" ligado e a fonte do sistema em 200%, nenhuma das 10 telas corta texto. Ainda não foi verificado (D-14).
- **SC-006**: Cada divergência D-01…D-14 e cada acréscimo A-01…A-16 termina numa de duas situações: registrado na spec de interface ou corrigido no app.

## Assumptions

- O PDF `Sind-especificacao-de-interface.pdf` v1 (10/12/2026) é a fonte da verdade da interface, como diz o `CLAUDE.md`. Quando o PDF e o código discordam, esta spec marca a divergência e não decide qual dos dois está certo.
- A troca de Flutter por Android nativo foi uma decisão consciente do projeto (o README e o `CLAUDE.md` já descrevem a stack nativa). Aqui ela aparece só como divergência a ser registrada no PDF.
- Os tempos do fake (400/450/650/250/500 ms, 1,1/2,3 s) imitam os do protótipo e não são metas de desempenho do backend.
- A descrição é estática (leitura de código). O app não foi executado e os testes não foram rodados para escrever esta spec.
- Os textos citados entre aspas foram copiados do código e do PDF.
