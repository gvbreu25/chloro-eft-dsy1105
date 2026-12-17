package cl.duoc.mascotas.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val Ocean = Color(0xFF07394D)
val Aqua = Color(0xFF75F1D7)
val Ink = Color(0xFF102F41)
private val Light =
    lightColorScheme(
        primary = Color(0xFF006B69),
        onPrimary = Color.White,
        primaryContainer = Color(0xFFCFF5ED),
        onPrimaryContainer = Ocean,
        secondary = Color(0xFF466376),
        secondaryContainer = Color(0xFFCFF5ED),
        onSecondaryContainer = Ocean,
        background = Color(0xFFF2F7F9),
        onBackground = Ink,
        surface = Color.White,
        onSurface = Ink,
        surfaceVariant = Color(0xFFE8F0F4),
        surfaceContainer = Color.White,
        surfaceContainerHighest = Color.White,
        onSurfaceVariant = Color(0xFF466173),
        outline = Color(0xFF69838E),
        outlineVariant = Color(0xFFD4E3E8),
    )
private val Dark = darkColorScheme(primary = Aqua, primaryContainer = Ocean)

@Composable
fun MascotaTheme(dark: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (dark) Dark else Light, content = content)
}
