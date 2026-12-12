# Quickstart: validar a feature 002-app-conecta-backend

## 1. Testes e build

```bash
cd app-android && export JAVA_HOME=~/.local/share/android-studio/jbr
./gradlew :app:testDebugUnitTest :app:assembleDebug
```

Esperado: testes antigos + `PerguntasApiTest` e `RemoteSindRepositoryTest` verdes; APK debug gerado.

## 2. Ponta a ponta no emulador

1. Backend (outro terminal): `cd backend && uv run uvicorn app.main:app --port 8000`
   (índice gerado antes com `uv run python ingest.py`).
2. Emulador ligado (`adb devices` lista um `emulator-*`), depois
   `./gradlew :app:installDebug` e abrir o app; entrar com `PALM-7K2Q`.
3. Perguntar e conferir:

| Pergunta | Esperado |
|---|---|
| Posso furar parede às 9h de sábado? | resposta "Sim." com fonte Ata da AGE de 12/03/2025 · Item 1 e aviso "Antes: 8h às 12h"; "Ver no documento" abre o trecho grifado |
| Posso instalar ar-condicionado na varanda? | "Não encontrei" com Regimento (35 artigos), Convenção (22 artigos), 3 atas (2023 a 2025) |
| Quem está inadimplente no condomínio? | bloco de recusa "Informações de outros moradores ficam protegidas." + mensagem, sem botão |
| (backend desligado) qualquer pergunta | erro com "Tentar de novo" em poucos segundos |

## 3. Modo fictício

```bash
./gradlew :app:installDebug -Psind.fake=true
```

Esperado: as respostas antigas do fake (ex.: piscina "Das 8h às 22h." com fonte Item 2).
