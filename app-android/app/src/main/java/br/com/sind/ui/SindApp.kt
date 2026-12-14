package br.com.sind.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import br.com.sind.core.designsystem.SindTheme
import br.com.sind.data.AppSettings
import br.com.sind.ui.chat.ChatScreen
import br.com.sind.ui.join.JoinScreen
import br.com.sind.ui.library.LibraryScreen
import br.com.sind.ui.documento.DocumentReaderScreen
import br.com.sind.ui.navigation.Route
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import br.com.sind.ui.settings.SettingsScreen
import br.com.sind.ui.sindico.SindicoScreen
import br.com.sind.ui.source.SourceViewerScreen
import br.com.sind.ui.splash.SplashScreen

/** Fluxo da spec ("Fluxo e regras"). */
@Composable
fun SindApp(settings: AppSettings, appViewModel: AppViewModel) {
    val backStack = rememberNavBackStack(Route.Splash)

    Box(Modifier.fillMaxSize().background(SindTheme.colors.paper)) {
        NavDisplay(
            backStack = backStack,
            onBack = { backStack.removeLastOrNull() },
            // Feature 003 (FR-006): deslizar lateral, sem telas semitransparentes sobrepostas
            // (o padrão era esmaecimento cruzado e o texto da tela anterior aparecia "fantasma").
            transitionSpec = {
                slideInHorizontally(initialOffsetX = { it }) togetherWith
                    slideOutHorizontally(targetOffsetX = { -it / 4 })
            },
            popTransitionSpec = {
                slideInHorizontally(initialOffsetX = { -it / 4 }) togetherWith
                    slideOutHorizontally(targetOffsetX = { it })
            },
            predictivePopTransitionSpec = {
                slideInHorizontally(initialOffsetX = { -it / 4 }) togetherWith
                    slideOutHorizontally(targetOffsetX = { it })
            },
            entryDecorators = listOf(
                rememberSaveableStateHolderNavEntryDecorator(),
                rememberViewModelStoreNavEntryDecorator(),
            ),
            entryProvider = entryProvider {
                entry<Route.Splash> {
                    Tela {
                    SplashScreen(
                        hasUnit = settings.unidade != null,
                        onStart = { backStack.replaceAll(Route.Join) },
                        onSkip = { backStack.replaceAll(Route.Chat) },
                    )
                    }
                }
                entry<Route.Join> {
                    Tela {
                    JoinScreen(onJoined = { backStack.replaceAll(Route.Chat) })
                    }
                }
                entry<Route.Chat> {
                    Tela {
                    ChatScreen(
                        unidade = settings.unidade,
                        onOpenSource = { fonte ->
                            // Feature 003: com documentoId abre o documento inteiro; sem (fictício), o trecho.
                            backStack.add(
                                if (fonte.documentoId.isNotBlank()) {
                                    Route.Documento(fonte.documentoId, fonte.artigo, fonte.grifo)
                                } else {
                                    Route.Source(fonte.id, fonte.grifo)
                                },
                            )
                        },
                        onDocuments = { backStack.add(Route.Library) },
                        onMenu = { backStack.add(Route.Settings) },
                    )
                    }
                }
                entry<Route.Source> { key ->
                    Tela {
                    SourceViewerScreen(
                        fonteId = key.fonteId,
                        grifo = key.grifo,
                        onBack = { backStack.removeLastOrNull() },
                        onDocuments = { backStack.add(Route.Library) },
                        onMenu = { backStack.add(Route.Settings) },
                    )
                    }
                }
                entry<Route.Documento> { key ->
                    Tela {
                    DocumentReaderScreen(
                        documentoId = key.documentoId,
                        artigo = key.artigo,
                        grifo = key.grifo,
                        onBack = { backStack.removeLastOrNull() },
                        onMenu = { backStack.add(Route.Settings) },
                    )
                    }
                }
                entry<Route.Library> {
                    Tela {
                    LibraryScreen(
                        onBack = { backStack.removeLastOrNull() },
                        onMenu = { backStack.add(Route.Settings) },
                        onOpen = { d -> backStack.add(Route.Documento(d.id, "", "")) },
                    )
                    }
                }
                entry<Route.Settings> {
                    Tela {
                    SettingsScreen(
                        settings = settings,
                        onBack = { backStack.removeLastOrNull() },
                        onDocuments = { backStack.add(Route.Library) },
                        onLargeText = appViewModel::setLargeText,
                        onDarkMode = appViewModel::setDarkMode,
                        onSindico = { backStack.add(Route.Sindico) },
                        onLeave = {
                            appViewModel.sair()
                            backStack.replaceAll(Route.Join)
                        },
                    )
                    }
                }
                entry<Route.Sindico> {
                    Tela {
                    SindicoScreen(
                        onBack = { backStack.removeLastOrNull() },
                        onDocuments = { backStack.add(Route.Library) },
                        onMenu = { backStack.removeLastOrNull() },
                    )
                    }
                }
            },
        )
    }
}

/** Feature 003 (FR-006): cada tela é opaca, para o deslizar não mostrar uma por cima da outra. */
@Composable
private fun Tela(content: @Composable () -> Unit) {
    Box(Modifier.fillMaxSize().background(SindTheme.colors.paper)) { content() }
}

private fun NavBackStack<NavKey>.replaceAll(route: Route) {
    add(route)
    while (size > 1) removeAt(0)
}
