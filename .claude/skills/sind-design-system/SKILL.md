---
name: sind-design-system
description: Use ao criar ou alterar qualquer tela ou componente Jetpack Compose do app Android do Sind (app-android/). Define os tokens, componentes e regras de acessibilidade e de tom que toda interface do Sind precisa seguir, com base em specs/000-app-android/spec.md e no Sind-especificacao-de-interface.pdf.
---

# Design system do Sind (Compose)

Fonte da verdade: `Sind-especificacao-de-interface.pdf` (raiz do repo) e
`specs/000-app-android/spec.md` (o que o código faz hoje e onde diverge do PDF). Antes de
desenhar algo novo, procure no PDF a tela ou o componente mais parecido e reutilize.

## Onde ficam as peças (`app-android/app/src/main/java/br/com/sind/core/designsystem/`)

| Arquivo | Use para |
|---|---|
| `Theme.kt` | `SindTheme.colors` (paper, ink, secondary, card, bubble, line, lineStrong, success, warning, desk, highlight, doc*) |
| `Type.kt` | `SindTheme.type` (display, title, heading/headingStrong = **Fraunces 20**, quote, italic, body, small, caption, label…) — respeita o modo "texto grande" |
| `Dimens.kt` | `SindRadius`, espaçamentos |
| `Components.kt` | `SindTopBar`, `PrimaryButton`, `SecondaryButton`, `DashedButton`, `SindTextField`, `TopicChip`, `FeedbackPill`, `SuggestionRow`, `SwitchRow`, `LinkRow`, `SectionLabel`, `Badge`, `StatusDot`, `CenteredMessage`, `IconButton44`, `HLine`, `Modifier.dashedBorder` |
| `Highlight.kt` | `HighlightedText` / `QuoteWithRule`: o grifo amarelo do trecho-fonte |
| `SindIcons.kt` | ícones de traço no estilo Lucide (FileText, Menu, Check, AlertCircle, Close…) |

Blocos da conversa ficam em `ui/chat/ChatComponents.kt` (`ConsultingBlock`, `AnswerBlock`,
`SourceCard`, `NoAnswerBlock`, `ErrorBlock`, `RefusalBlock`). Um bloco novo segue o mesmo
esqueleto: `Column(fillMaxWidth, spacedBy(14.dp))` + região viva.

## Regras (não negociáveis)

1. **Só tokens.** Nunca `MaterialTheme.colorScheme`, `Color.Red`, cores hex soltas ou estilos
   do Material. Exceção já existente: a folha do documento é sempre clara (`doc*`).
2. **Amarelo (`highlight`) só como fundo** (grifo, chip/aba ativos). Nunca como cor de texto
   ou ícone; texto sobre amarelo usa `onHighlight`.
3. **Alvo de toque ≥ 44 dp** (`heightIn(min = 44.dp)`, `IconButton44`).
4. **Nada depende só de cor**: status tem palavra ("lido", "na fila"), chip ativo tem
   borda/check, alerta tem ícone + texto.
5. **Leitor de tela**: blocos que aparecem depois de uma ação usam
   `semantics { liveRegion = LiveRegionMode.Polite }`; cartões complexos têm
   `contentDescription` falada por extenso ("Artigo 14, parágrafo 2º").
6. **Ícones Lucide de traço.** Proibido robô, sparkles/estrelinhas de "IA" e emoji.
7. **Texto curto e sem juridiquês.** Frase de abertura em Fraunces, explicação em Source Sans.
   Escreva como um vizinho educado: "Não encontrei isso nos documentos", não "Inexiste
   previsão normativa". O artigo e a página ficam na fonte, não no texto.
8. Sem sombras, exceto a folha do documento. Raios e espaços vêm de `Dimens.kt`.
9. Suporte a modo escuro e texto grande sem código extra: só funciona se você usar os tokens.

## Checklist antes de entregar uma tela/componente

- [ ] Só `SindTheme.colors` / `SindTheme.type` / componentes de `Components.kt`.
- [ ] Amarelo só de fundo; contraste conferido no modo escuro.
- [ ] Toques ≥ 44 dp; estados com palavra, não só cor.
- [ ] Região viva e descrição falada onde o conteúdo muda.
- [ ] Textos revisados (curtos, sem juridiquês, sem prometer o que a IA não faz).
- [ ] Regra nova de UI registrada primeiro na spec da feature (`specs/NNN-*/spec.md`).
- [ ] `./gradlew :app:testDebugUnitTest` e `:app:assembleDebug` passando
      (`JAVA_HOME=~/.local/share/android-studio/jbr`).
