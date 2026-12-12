# Implementation Plan: App conecta ao backend do Sind

**Branch**: `002-app-conecta-backend` (diretório de spec; commits na `main`) | **Date**: 2026-12-12 | **Spec**: [spec.md](spec.md)

**Input**: Feature specification from `specs/002-app-conecta-backend/spec.md`

## Summary

Um `RemoteSindRepository` implementa `SindRepository`: `perguntar()` faz `POST /perguntas` com
`HttpURLConnection` (plataforma, sem lib nova) e decodifica o envelope com kotlinx.serialization
(já no app); todos os outros métodos delegam ao `FakeSindRepository`. O `AppContainer` escolhe
remoto ou fake por `BuildConfig`. O modelo ganha `EventoPergunta.Recusada` e o chat ganha
`EstadoTurno.Recusado` + `RefusalBlock`. O visualizador usa as fontes da sessão (cache em memória)
para fontes da API. Rede em texto puro só no build debug, via manifesto e
`network_security_config` do source set `debug`.

## Technical Context

**Language/Version**: Kotlin 2.5.0, AGP 9.5.3, JDK 25 (JBR) com bytecode 17

**Primary Dependencies**: já existentes — Jetpack Compose (BOM 2026.12.00),
kotlinx-serialization-json 1.13.0 (versão atual conferida no Context7), kotlinx-coroutines 1.11.0.
HTTP: `java.net.HttpURLConnection` (plataforma). **Nenhuma dependência nova.**

**Storage**: nenhum novo; cache de fontes em memória no repositório

**Testing**: JUnit 4 + kotlinx-coroutines-test (já existentes), testes JVM em `app/src/test`

**Target Platform**: Android minSdk 26 / targetSdk 37; emulador acessa o backend em `10.0.2.2:8000`

**Project Type**: mobile app consumindo a API da 001

**Performance Goals**: resposta visível assim que o backend responde (~1–3 s); erro em ≤ 5 s com
backend desligado e ≤ 21 s com backend travado

**Constraints**: sem chave de API no app; texto puro só em debug e só para 10.0.2.2/localhost;
não copiar o contrato (fonte única em `specs/001-perguntas-rag/contracts/`)

**Scale/Scope**: 1 endpoint; ~6 arquivos de código alterados/criados + 2 de teste

## Constitution Check

| Princípio | Como o plano cumpre | Status |
|---|---|---|
| I. Fonte ou "não encontrei" | o app só mostra resposta com fonte; `respondida` sem fontes vira SemResposta (regra já existente no ViewModel) | ✅ |
| II. Chaves só no backend | app envia só `{"pergunta"}`; nenhuma chave em BuildConfig | ✅ |
| III. Privacidade | nenhum dado da unidade é enviado; recusa de dado de terceiro tem bloco próprio | ✅ |
| IV. Mais recente vence | aviso de alteração exibido a partir de `alteracao` (já existente no `AnswerBlock`) | ✅ |
| V. Spec antes do código | 002 nasce do Spec Kit; a correção de alteração da 001 entrou primeiro na spec | ✅ |
| VI. Aceite e teste | testes de mapeamento/erro + teste ponta a ponta no emulador (quickstart) | ✅ |
| Stack / fora de escopo | Kotlin/Compose existente; sem deploy, sem multi-condomínio | ✅ |

Sem violações. Re-check pós-design: ✅ (nenhuma dependência nova, contrato referenciado).

## Project Structure

### Documentation (this feature)

```text
specs/002-app-conecta-backend/
├── spec.md · plan.md · research.md · data-model.md · quickstart.md · tasks.md
├── contracts/app-perguntas.md   # como o app consome o contrato da 001 + estados de UI
└── checklists/requirements.md
```

### Source Code (app-android)

```text
app-android/app/
├── build.gradle.kts                         # buildConfig, SIND_API_URL, USAR_BACKEND (sind.fake)
├── src/main/AndroidManifest.xml             # + INTERNET
├── src/debug/AndroidManifest.xml            # networkSecurityConfig (só debug)
├── src/debug/res/xml/network_security_config.xml   # cleartext só 10.0.2.2/localhost
├── src/main/java/br/com/sind/
│   ├── SindApplication.kt                   # AppContainer escolhe Remote x Fake
│   ├── core/model/Models.kt                 # + EventoPergunta.Recusada
│   ├── data/SindRepository.kt               # comentário do endpoint (sem SSE)
│   ├── data/remote/PerguntasApi.kt          # DTOs, Json, parse/mapeamento, HTTP (HttpURLConnection)
│   ├── data/remote/RemoteSindRepository.kt  # perguntar() + cache de fontes + delega ao fake
│   ├── ui/chat/ChatViewModel.kt             # + EstadoTurno.Recusado
│   ├── ui/chat/ChatComponents.kt            # + RefusalBlock
│   └── ui/chat/ChatScreen.kt                # renderiza Recusado
└── src/test/java/br/com/sind/data/remote/
    ├── PerguntasApiTest.kt                  # 3 status a partir dos exemplos do contrato
    └── RemoteSindRepositoryTest.kt          # erros HTTP, animação, cache → artigo()
```

**Structure Decision**: tudo dentro do módulo `app` existente, num pacote novo `data/remote`;
nenhuma mudança de navegação. O visualizador não muda: `repo.artigo(fonteId)` passa a achar
fontes da API no cache do `RemoteSindRepository`.

## Complexity Tracking

Nenhuma violação.
