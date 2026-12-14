# Sind · app Android

App do morador (e área do síndico) do **Sind, síndico digital**. Construído a partir da
*Especificação de Interface v1* (`~/Downloads/Sind-especificacao-de-interface.pdf`).

> **Status (feature 002):** no build **debug**, as perguntas do chat vão ao **backend do Sind**
> (`POST /perguntas`, RAG da feature 001) em `http://10.0.2.2:8000`. Convite, assuntos,
> biblioteca, feedback, envio ao síndico e área do síndico continuam **fictícios**
> (`FakeSindRepository`). O build de release e `-Psind.fake=true` usam só o fictício.
> Os documentos do condomínio são fictícios (Residencial Jardim das Palmeiras).

## Stack (versões estáveis verificadas em 10/12/2026)

| Item | Versão |
|---|---|
| Kotlin | 2.5.0 |
| Android Gradle Plugin | 9.5.3 (Kotlin embutido, sem o plugin `kotlin-android`) |
| Gradle | 9.9.4 |
| Compose BOM | 2026.12.00 (Material 3, foundation 1.13) |
| Navigation 3 | 1.2.2 |
| Lifecycle | 2.11.1 · DataStore 1.3.0 · Core Splashscreen 1.2.0 |
| compileSdk / targetSdk | 37.2 / 37 · minSdk 26 |
| JDK | 25 (o JBR do Android Studio); bytecode Java 17 |

A interface é 100% **Jetpack Compose**, sem layouts em XML. O tema não usa as cores padrão do
Material: os tokens da spec ficam em `core/designsystem`.

## Rodar com o backend (padrão do debug)

1. Suba o backend no mesmo computador do emulador (ver `../backend` e
   `../specs/001-perguntas-rag/quickstart.md`):

   ```bash
   cd ../backend && uv run uvicorn app.main:app --port 8000
   ```

   Para gravar o vídeo mostrando a IA trabalhando, use o modo demonstração:
   `SIND_DEMO=1 uv run uvicorn app.main:app --port 8000` (painéis só no terminal).

2. Instale o app no emulador:

   ```bash
   export JAVA_HOME=~/.local/share/android-studio/jbr
   ./gradlew :app:installDebug
   ```

3. Na primeira abertura (Android 17+), toque **Permitir** no pedido de acesso a dispositivos/rede
   local: sem ele o sistema bloqueia a conexão com `10.0.2.2` e toda pergunta dá erro.

Em aparelho físico, troque `SIND_API_URL` em `app/build.gradle.kts` pelo IP do computador na
rede (e acrescente esse IP em `src/debug/res/xml/network_security_config.xml`).

**Feature 003**: "Ver no documento" abre o documento inteiro (convenção, regimento ou ata) já
rolado no artigo citado, marcado como "Trecho citado" com o grifo; com perguntas na conversa, o
botão de voltar no topo (ou o voltar do Android) volta ao início com as sugestões.

**Modo fictício** (sem backend): `./gradlew :app:installDebug -Psind.fake=true`.

**Testes**: `./gradlew :app:testDebugUnitTest` (validação, fake, contrato de `/perguntas` e
erros HTTP). Capturas do teste ponta a ponta em `docs/demo/`.

Ou abra a pasta `app-android` no Android Studio e clique em Run.

**Convites de teste**
- `PALM-7K2Q` entra como morador.
- `PALM-ADM1` entra como síndico e libera a "Área do síndico" nos Ajustes.

**Perguntas que o fake responde** (modo fictício)
- Obras: furar, barulho, domingo.
- Churrasqueira e reserva, piscina, mudança.
- Cachorro e pets, vaga de visitante, horário do lixo.

Qualquer outra pergunta cai na tela "Sem resposta".

## Estrutura

```
app/src/main/java/br/com/sind/
├── SindApplication.kt        AppContainer (DI manual): aqui se troca o Fake pelo backend real
├── MainActivity.kt           splash do sistema, edge-to-edge, tema claro/escuro
├── core/
│   ├── designsystem/         tokens (cores, tipo, espaços), grifo, ícones, componentes da spec
│   ├── model/                modelos de domínio (contrato com o backend)
│   └── validation/           validações locais (funções puras, testadas)
├── data/
│   ├── SindRepository.kt     interface + endpoints previstos (comentários)
│   ├── FakeSindRepository.kt dados fictícios e tempos do protótipo
│   ├── UserPreferences.kt    DataStore: unidade, texto grande, modo escuro
│   └── PdfInspector.kt       lê tamanho e nº de páginas do PDF antes do envio
└── ui/
    ├── SindApp.kt            navegação (Navigation 3), fluxo da spec
    ├── splash/ join/ chat/ source/ library/ settings/ sindico/
```

## Telas implementadas (spec → código)

| # | Tela | Onde |
|---|---|---|
| 01 | Abertura | `ui/splash` (pula para o Início após ~800 ms se já houver condomínio) |
| 02 | Entrar no condomínio | `ui/join` |
| 03 | Início (chat vazio) | `ui/chat/ChatScreen` |
| 04 | Consultando documentos | `ConsultingBlock` (região viva para leitor de tela) |
| 05 | Resposta com fonte | `AnswerBlock` + `SourceCard` (aviso de alteração, feedback) |
| 06 | Sem resposta | `NoAnswerBlock` (enviar ao síndico → confirmação) |
| 07 | Visualizador de fonte | `ui/source` (texto vigente / anterior riscado) |
| 08 | Biblioteca | `ui/library` (ordem: convenção, regimento, atas mais novas primeiro) |
| 09 | Ajustes | `ui/settings` (texto grande, modo escuro, sair com confirmação) |
| 10 | Área do síndico | `ui/sindico` (escolher PDF, progresso, pendentes, resumo) |

## Validações locais

O backend continua sendo a autoridade: tudo isto precisa ser validado de novo no servidor.

**Entrar no condomínio**
- **Código de convite:** caixa alta automática; só letras, números e hífen; de 6 a 12 caracteres. A checagem no "servidor" acontece 400 ms depois que a pessoa para de digitar. Mostra "Verificando…", o nome do condomínio em verde ou um erro.
- **Bloco:** obrigatório.
- **Apartamento:** só dígitos, até 5, sem zero à esquerda.
- **Quando os erros aparecem:** só depois de o campo ser tocado ou de tocar em Entrar.

**Pergunta**
- De 5 a 300 caracteres e precisa ter letras.
- Quebra de linha vira espaço.
- O contador aparece a partir de 250 caracteres.
- Não dá para enviar outra pergunta enquanto a anterior está em consulta.

**Respostas**
- Uma resposta sem nenhuma fonte vira "Sem resposta", como manda a spec.
- **Resposta do síndico:** de 10 a 1000 caracteres.

**PDF do síndico**
- Precisa ser `application/pdf`, ter até 20 MB e até 300 páginas.
- O arquivo precisa abrir (detecta PDF corrompido ou protegido por senha).

**Ajustes da spec já aplicados**
- `lineStrong` #8F8B80 (claro) e #6E6D68 (escuro), para as bordas de controles passarem 3:1 de contraste.
- Chip ativo e opções selecionadas ganham borda ink e um check, para não depender só do amarelo.

## Pendências e próximos passos

- [ ] **Backend:** criar `RemoteSindRepository` (Ktor ou Retrofit, com SSE para os eventos do RAG) e trocar no `AppContainer`.
- [ ] **Leitura de QR:** CameraX + ML Kit. Hoje o botão só mostra um aviso.
- [ ] **Biblioteca:** abrir o PDF na página do trecho (visualizador real).
- [ ] **Área do síndico:** tela "anexar resposta como regra/ata" (a spec deixa "a definir").
- [ ] **Persistência:** histórico da conversa (hoje fica só em memória).
- [ ] **Testes de UI:** Compose UI test, screenshot tests e `CLAUDE.md`/`AGENTS.md` (combinado para depois).
- [ ] **Ícone:** revisar o ícone do app e o favicon com a versão final do logo.

## Ferramentas

- `tools/gen_launcher_icon.py`: gera o ícone adaptativo ("S." em Fraunces 280) a partir da fonte.
  Rode com `uv run --with fonttools python tools/gen_launcher_icon.py`.
- Os ícones de interface (`SindIcons.kt`) foram convertidos do Lucide (licença ISC).
- Fontes empacotadas: Fraunces e Source Sans 3 (SIL Open Font License), em `res/font`.
