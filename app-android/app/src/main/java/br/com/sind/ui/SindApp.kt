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
import br.com.sind.ui.navigation.Route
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
            entryDecorators = listOf(
                rememberSaveableStateHolderNavEntryDecorator(),
                rememberViewModelStoreNavEntryDecorator(),
            ),
            entryProvider = entryProvider {
                entry<Route.Splash> {
                    SplashScreen(
                        hasUnit = settings.unidade != null,
                        onStart = { backStack.replaceAll(Route.Join) },
                        onSkip = { backStack.replaceAll(Route.Chat) },
                    )
                }
                entry<Route.Join> {
                    JoinScreen(onJoined = { backStack.replaceAll(Route.Chat) })
                }
                entry<Route.Chat> {
                    ChatScreen(
                        unidade = settings.unidade,
                        onOpenSource = { fonte -> backStack.add(Route.Source(fonte.id, fonte.grifo)) },
                        onDocuments = { backStack.add(Route.Library) },
                        onMenu = { backStack.add(Route.Settings) },
                    )
                }
                entry<Route.Source> { key ->
                    SourceViewerScreen(
                        fonteId = key.fonteId,
                        grifo = key.grifo,
                        onBack = { backStack.removeLastOrNull() },
                        onDocuments = { backStack.add(Route.Library) },
                        onMenu = { backStack.add(Route.Settings) },
                    )
                }
                entry<Route.Library> {
                    LibraryScreen(
                        onBack = { backStack.removeLastOrNull() },
                        onMenu = { backStack.add(Route.Settings) },
                    )
                }
                entry<Route.Settings> {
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
                entry<Route.Sindico> {
                    SindicoScreen(
                        onBack = { backStack.removeLastOrNull() },
                        onDocuments = { backStack.add(Route.Library) },
                        onMenu = { backStack.removeLastOrNull() },
                    )
                }
            },
        )
    }
}

private fun NavBackStack<NavKey>.replaceAll(route: Route) {
    add(route)
    while (size > 1) removeAt(0)
}
