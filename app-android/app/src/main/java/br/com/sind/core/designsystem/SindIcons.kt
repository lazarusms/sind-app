package br.com.sind.core.designsystem

import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp

/**
 * Ícones de traço no estilo Lucide (ISC), viewBox 24, traço 1,7, pontas arredondadas.
 * Gerado a partir de lucide-static por tools/gen_icons.py — não editar à mão.
 * A cor vem do `tint` do Icon (sempre ink), por isso o traço é preto aqui.
 */
object SindIcons {
    val FileText: ImageVector by lazy {
        lucide("FileText",
        "M6 22a2 2 0 0 1-2-2V4a2 2 0 0 1 2-2h8a2.4 2.4 0 0 1 1.704.706l3.588 3.588A2.4 2.4 0 0 1 20 8v12a2 2 0 0 1-2 2z",
        "M14 2v5a1 1 0 0 0 1 1h5",
        "M10 9H8",
        "M16 13H8",
        "M16 17H8"
        )
    }

    val Menu: ImageVector by lazy {
        lucide("Menu",
        "M4 5h16",
        "M4 12h16",
        "M4 19h16"
        )
    }

    val ChevronLeft: ImageVector by lazy {
        lucide("ChevronLeft",
        "m15 18-6-6 6-6"
        )
    }

    val ChevronRight: ImageVector by lazy {
        lucide("ChevronRight",
        "m9 18 6-6-6-6"
        )
    }

    val ArrowUp: ImageVector by lazy {
        lucide("ArrowUp",
        "m5 12 7-7 7 7",
        "M12 19V5"
        )
    }

    val Check: ImageVector by lazy {
        lucide("Check",
        "M20 6 9 17l-5-5"
        )
    }

    val AlertCircle: ImageVector by lazy {
        lucide("AlertCircle",
        "M2.0 12.0a10.0 10.0 0 1 0 20.0 0a10.0 10.0 0 1 0 -20.0 0",
        "M12.0 8.0L12.0 12.0",
        "M12.0 16.0L12.01 16.0"
        )
    }

    val QrCode: ImageVector by lazy {
        lucide("QrCode",
        "M4.0 3.0h3.0a1.0 1.0 0 0 1 1.0 1.0v3.0a1.0 1.0 0 0 1 -1.0 1.0h-3.0a1.0 1.0 0 0 1 -1.0 -1.0v-3.0a1.0 1.0 0 0 1 1.0 -1.0z",
        "M17.0 3.0h3.0a1.0 1.0 0 0 1 1.0 1.0v3.0a1.0 1.0 0 0 1 -1.0 1.0h-3.0a1.0 1.0 0 0 1 -1.0 -1.0v-3.0a1.0 1.0 0 0 1 1.0 -1.0z",
        "M4.0 16.0h3.0a1.0 1.0 0 0 1 1.0 1.0v3.0a1.0 1.0 0 0 1 -1.0 1.0h-3.0a1.0 1.0 0 0 1 -1.0 -1.0v-3.0a1.0 1.0 0 0 1 1.0 -1.0z",
        "M21 16h-3a2 2 0 0 0-2 2v3",
        "M21 21v.01",
        "M12 7v3a2 2 0 0 1-2 2H7",
        "M3 12h.01",
        "M12 3h.01",
        "M12 16v.01",
        "M16 12h1",
        "M21 12v.01",
        "M12 21v-1"
        )
    }

    val Upload: ImageVector by lazy {
        lucide("Upload",
        "M12 3v12",
        "m17 8-5-5-5 5",
        "M21 15v4a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-4"
        )
    }

    val Close: ImageVector by lazy {
        lucide("Close",
        "M18 6 6 18",
        "m6 6 12 12"
        )
    }
}

private fun lucide(name: String, vararg paths: String): ImageVector =
    ImageVector.Builder(
        name = name,
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).apply {
        paths.forEach { d ->
            addPath(
                pathData = PathParser().parsePathString(d).toNodes(),
                fill = null,
                stroke = SolidColor(androidx.compose.ui.graphics.Color.Black),
                strokeLineWidth = 1.7f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            )
        }
    }.build()
