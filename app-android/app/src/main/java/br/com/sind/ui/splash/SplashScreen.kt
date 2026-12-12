package br.com.sind.ui.splash

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import br.com.sind.core.designsystem.PrimaryButton
import br.com.sind.core.designsystem.SindLogo
import br.com.sind.core.designsystem.SindTheme
import kotlinx.coroutines.delay

/** 01 · Abertura. Só a marca. Com condomínio salvo, pula para o Início após ~800 ms. */
@Composable
fun SplashScreen(hasUnit: Boolean, onStart: () -> Unit, onSkip: () -> Unit) {
    val c = SindTheme.colors
    val t = SindTheme.type

    LaunchedEffect(hasUnit) {
        if (hasUnit) {
            delay(800)
            onSkip()
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(start = 28.dp, end = 28.dp, top = 96.dp, bottom = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            "PROTÓTIPO · DADOS FICTÍCIOS",
            style = t.label.copy(letterSpacing = 0.2.em),
            color = c.secondary,
        )
        Spacer(Modifier.weight(1f))
        SindLogo(t.logoSplash)
        Spacer(Modifier.height(14.dp))
        Text(
            "SÍNDICO DIGITAL",
            style = t.label.copy(fontSize = 12.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.3.em),
            color = c.secondary,
        )
        Spacer(Modifier.height(12.dp))
        Text("A regra ao pé da letra.", style = t.italic, color = c.secondary, textAlign = TextAlign.Center)
        Spacer(Modifier.weight(1.2f))
        if (!hasUnit) {
            PrimaryButton("Começar", onClick = onStart)
        } else {
            Spacer(Modifier.height(52.dp))
        }
    }
}
