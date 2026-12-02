package qrmaster.web.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Kitnook premium-blue design system (approved design, Dec 2026):
// royal blue primary, deep navy, white cards on a pale blue-grey page.
val PurplePrimary = Color(0xFF2563EB)
val PurpleDeep = Color(0xFF1D4ED8)
val BlueAccent = Color(0xFF2563EB)
val NavyDeep = Color(0xFF0A2A6C)
val NavyFooter = Color(0xFF061C4A)
val LightBg = Color(0xFFF4F7FD)
val DarkBg = Color(0xFF081226)
val DarkSurface = Color(0xFF0E1B33)
val DarkSidebar = Color(0xFF0A1730)

private val LightColors = lightColorScheme(
    primary = PurplePrimary,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFEAF1FE),
    onPrimaryContainer = PurpleDeep,
    secondary = BlueAccent,
    background = LightBg,
    onBackground = Color(0xFF0E1B33),
    surface = Color.White,
    onSurface = Color(0xFF0E1B33),
    surfaceVariant = Color(0xFFEAF1FE),
    onSurfaceVariant = Color(0xFF43536E),
    outline = Color(0xFFE2EAF6),
    error = Color(0xFFDC2626)
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF7FB0FF),
    onPrimary = Color(0xFF0A2A6C),
    primaryContainer = Color(0xFF1E3A8A),
    onPrimaryContainer = Color(0xFFC7D8FB),
    secondary = Color(0xFF7FB0FF),
    background = DarkBg,
    onBackground = Color(0xFFEAF1FE),
    surface = DarkSurface,
    onSurface = Color(0xFFEAF1FE),
    surfaceVariant = Color(0xFF16294D),
    onSurfaceVariant = Color(0xFFA9C0EE),
    outline = Color(0xFF24406E),
    error = Color(0xFFF87171)
)

@Composable
fun QrMasterTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        content = content
    )
}
