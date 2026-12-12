# Research: App conecta ao backend do Sind

## R1. Cliente HTTP

- **Decision**: `java.net.HttpURLConnection` em `Dispatchers.IO`, `connectTimeout = 5 s`,
  `readTimeout = 20 s`, `Content-Type: application/json; charset=utf-8`, corpo UTF-8.
- **Rationale**: um único `POST` com JSON pequeno; zero dependências novas (FR-011, SC-004).
  A camada fica atrás de uma interface `TransporteHttp` para os testes trocarem por um falso.
- **Alternatives**: OkHttp (+1 lib, sem ganho para 1 chamada); Ktor client (+várias libs);
  Retrofit (+OkHttp +conversor).

## R2. JSON

- **Decision**: kotlinx-serialization-json 1.13.0 (já no app; Context7 confirma que é a versão
  atual do README oficial) com `Json { ignoreUnknownKeys = true; explicitNulls = false }`.
  DTOs `@Serializable` espelham o contrato da 001 (`ResultadoDto`, `RespostaDto`, `FonteDto`,
  `AlteracaoDto`, `LocalProcuradoDto`) e são mapeados para os modelos de `core/model`.
- **Rationale**: os modelos de domínio continuam sem anotação; campos novos do backend não
  quebram o app.

## R3. Seleção remoto × fictício

- **Decision**: `buildFeatures.buildConfig = true`; `BuildConfig.SIND_API_URL`
  (debug `http://10.0.2.2:8000`, release `""`) e `BuildConfig.USAR_BACKEND` (debug = `true`
  salvo `-Psind.fake=true`; release = `false`). `AppContainer` cria `RemoteSindRepository` só se
  `USAR_BACKEND && SIND_API_URL.isNotBlank()`.

## R4. Texto puro só em debug

- **Decision**: `src/debug/AndroidManifest.xml` adiciona `android:networkSecurityConfig` com
  `src/debug/res/xml/network_security_config.xml` (`cleartextTrafficPermitted="true"` só para
  `10.0.2.2` e `localhost`; base `cleartextTrafficPermitted="false"`). O manifesto `main` só
  ganha `INTERNET`. Release herda o padrão do Android (sem texto puro).

## R5. Animação "Consultando" sem SSE

- **Decision**: `channelFlow`: a chamada HTTP roda num `async`; em paralelo, emite
  `Consultando` para 3 documentos (Regimento, Convenção, Atas) com passos de 600 ms; quando a
  resposta chega, marca o restante como lido e emite o resultado. Se a animação termina antes,
  o último documento fica em "Lendo".

## R6. Visualizador para fontes da API

- **Decision**: `RemoteSindRepository` guarda as `Fonte`s de cada resposta num
  `ConcurrentHashMap` por `id`. `artigo(id)`: se está no cache → `Artigo(titulo = fonte.artigo,
  contexto = [], citado = trecho, grifo, rodapeArtigo = artigo, atualizadoEm,
  versaoAnterior = null)`; senão delega ao fake (ids do fake continuam funcionando).

## R7. Erros

- **Decision**: qualquer `IOException` (incl. `SocketTimeoutException`, conexão recusada), HTTP
  ≠ 200 ou `SerializationException`/status desconhecido → `SindApiException` com o código; o
  `ChatViewModel` já transforma exceção do fluxo em `EstadoTurno.Erro` com "Tentar de novo".
  503 de índice ausente e 422 seguem o mesmo caminho (mensagem genérica ao morador).

## R8. Acesso à rede local no Android 17 (achado no teste ponta a ponta)

- **Decision**: `src/debug/AndroidManifest.xml` declara `android.permission.ACCESS_LOCAL_NETWORK`
  e o `MainActivity` pede essa permissão ao abrir quando `BuildConfig.USAR_BACKEND` e
  `SDK_INT >= 37`. Na falha, o `ChatViewModel` registra a causa no logcat (tag `Sind`).
- **Rationale**: no emulador API 37, o `ping` e o `nc` do shell chegavam ao backend, mas o app
  levava `SocketTimeoutException` ("failed to connect to /10.0.2.2 after 5000ms"); a lista de
  permissões do sistema mostrou `ACCESS_LOCAL_NETWORK`, e com ela concedida as 3 perguntas
  funcionaram.
- **Alternatives**: conceder por `adb shell pm grant` (não serve para o Mathaus num aparelho);
  `adb reverse tcp:8000` com `localhost` (não testado; continuaria exigindo um passo manual).
