import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColors = lightColorScheme(
    primary = Color(0xFF2F5BBA),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDCE4FA),
    onPrimaryContainer = Color(0xFF0E2557),
    secondaryContainer = Color(0xFFE3E7F0),
    tertiaryContainer = Color(0xFFFCE7C8),
    onTertiaryContainer = Color(0xFF5A3A00),
    background = Color(0xFFF6F7FA),
    surface = Color.White,
    surfaceVariant = Color(0xFFEDEFF4),
    outlineVariant = Color(0xFFDADDE5),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFAFC4FF),
    onPrimary = Color(0xFF0E2557),
    primaryContainer = Color(0xFF26437F),
    onPrimaryContainer = Color(0xFFDCE4FA),
    tertiaryContainer = Color(0xFF5A3A00),
    onTertiaryContainer = Color(0xFFFCE7C8),
    background = Color(0xFF111318),
    surface = Color(0xFF181B21),
    surfaceVariant = Color(0xFF22262E),
    outlineVariant = Color(0xFF353A44),
)

@Composable
fun SchedulerTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (isSystemInDarkTheme()) DarkColors else LightColors, content = content)
}
