# Sind · app Android (CLAUDE.md)

App do morador do **Sind, síndico digital**: chat em que o morador pergunta sobre as regras do
condomínio e recebe uma resposta curta com a fonte (documento, artigo e trecho grifado).
A fonte da verdade da interface é `../Sind-especificacao-de-interface.pdf` (v1, 10/12/2026).

## Stack
- Kotlin 2.5 · AGP 9.5 (Kotlin embutido, sem o plugin `kotlin-android`) · Gradle 9.9
- Jetpack Compose (BOM 2026.12.00, Material 3), **sem layouts XML**
- Navigation 3 · Lifecycle 2.11 · DataStore 1.3 · minSdk 26, targetSdk 37
- DI manual em `SindApplication.kt` (`AppContainer`)

## Comandos
```bash
export JAVA_HOME=~/.local/share/android-studio/jbr
./gradlew :app:testDebugUnitTest   # rodar SEMPRE antes de dizer que uma tarefa terminou
./gradlew :app:installDebug        # emulador ou aparelho conectado
```

## Estrutura
- `core/designsystem/` tokens (cores, tipo, espaços), `Components.kt`, grifo (`Highlight.kt`), `SindIcons.kt`
- `core/model/` modelos de domínio = contrato com o backend
- `core/validation/` validações locais, funções puras e testadas
- `data/` `SindRepository` (interface), `FakeSindRepository` (dados fictícios), `UserPreferences`
- `ui/` uma pasta por tela da spec (splash, join, chat, source, library, settings, sindico)

## Regras
- Use só os tokens de `core/designsystem`. **Nunca** as cores padrão do Material.
- Amarelo (`highlight`) é sempre fundo, nunca cor de texto. Sem sombras, exceto a folha do documento.
- Alvo de toque mínimo de 44 dp. Nada pode depender só de cor (status tem palavra, chip ativo tem borda/check).
- Ícones de traço (Lucide). Proibido robô, sparkles ou emoji.
- Resposta sem nenhuma fonte vira a tela "Sem resposta". A IA nunca responde sem trecho-fonte.
- Nenhuma chave de API no app. O app só fala com o backend do Sind.
- O contrato de `/perguntas` está em `../specs/001-perguntas-rag/contracts/perguntas.openapi.yaml` (fonte única; não copie para outro lugar). O app fala com ele pelo `RemoteSindRepository` (feature `../specs/002-app-conecta-backend/`).
- Tela ou componente novo: use a skill `sind-design-system` (`../.claude/skills/sind-design-system/SKILL.md`).
- Toda validação local também vale no servidor; o backend é a autoridade.
- Toda regra nova de UI ou de negócio entra primeiro na spec. Se a IA errar, corrige-se a spec.

## Fora de escopo agora
Multi-condomínio, leitura de QR, convite real, painel do síndico com dados reais, publicação na loja.
