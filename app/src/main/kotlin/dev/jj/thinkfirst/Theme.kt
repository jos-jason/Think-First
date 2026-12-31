package dev.jj.thinkfirst

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

/** White, black and one turquoise. Everything else comes from the phone. */
object Look {
    val White = Color.White
    val Black = Color(0xFF111111)

    /** Secondary writing: still dark enough to read easily on white. */
    val Quiet = Color(0xFF5C5C5C)
    val Turquoise = Color(0xFF2CC9C0)

    /** Chosen and main buttons: light enough for black writing. */
    val TurquoiseLight = Color(0xFFA5EBE6)

    /** Resting buttons on white. */
    val Button = Color(0xFFF3F4F4)

    /** A switch that is off. */
    val Off = Color(0xFFB9BFBF)
    val Hairline = Color(0xFFE8EAEA)
    val Erase = Color(0xFFC62828)
}

/** The phone's own light colours (they give the settings their background), with Think First's black and turquoise on top. */
@Composable
fun ThinkFirstTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = dynamicLightColorScheme(LocalContext.current).copy(
            primary = Look.Turquoise,
            onPrimary = Look.White,
            onSurface = Look.Black,
            onBackground = Look.Black,
        ),
        content = content,
    )
}
