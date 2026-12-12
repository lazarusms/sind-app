package br.com.sind

import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.sind.core.designsystem.SindTheme
import br.com.sind.ui.AppViewModel
import br.com.sind.ui.SindApp
import br.com.sind.ui.sindViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        val splash = installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        pedirRedeLocalSeNecessario()

        setContent {
            val appVm = sindViewModel { AppViewModel(it.preferences) }
            val settings by appVm.settings.collectAsStateWithLifecycle()
            // Segura a splash do sistema até as preferências carregarem (evita piscar o tema errado).
            splash.setKeepOnScreenCondition { appVm.settings.value == null }

            val s = settings ?: return@setContent
            val dark = s.darkMode ?: isSystemInDarkTheme()

            LaunchedEffect(dark) {
                val style = if (dark) {
                    SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                } else {
                    SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
                }
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
            }

            SindTheme(darkTheme = dark, largeText = s.largeText) {
                SindApp(settings = s, appViewModel = appVm)
            }
        }
    }

    /**
     * Feature 002 (só debug com backend): a partir do Android 17, falar com um endereço da rede
     * local (o backend em 10.0.2.2) exige a permissão de "acesso à rede local"; sem ela a
     * conexão some até o tempo esgotar.
     */
    private fun pedirRedeLocalSeNecessario() {
        if (!BuildConfig.USAR_BACKEND || Build.VERSION.SDK_INT < 37) return
        if (checkSelfPermission(PERMISSAO_REDE_LOCAL) == PackageManager.PERMISSION_GRANTED) return
        requestPermissions(arrayOf(PERMISSAO_REDE_LOCAL), 37)
    }

    private companion object {
        const val PERMISSAO_REDE_LOCAL = "android.permission.ACCESS_LOCAL_NETWORK"
    }
}
