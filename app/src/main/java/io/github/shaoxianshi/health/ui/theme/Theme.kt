package io.github.shaoxianshi.health.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

private val LightColors = lightColorScheme(
    primary = Color(0xFF157F6B),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFD2EFE6),
    onPrimaryContainer = Color(0xFF063A31),
    secondary = Color(0xFF4F6378),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFDCE8F4),
    onSecondaryContainer = Color(0xFF112535),
    tertiary = Color(0xFFC25D3F),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFFFDBD0),
    onTertiaryContainer = Color(0xFF3D1004),
    background = Color(0xFFF5F3EE),
    onBackground = Color(0xFF1B1C1A),
    surface = Color(0xFFFCFBF8),
    onSurface = Color(0xFF1B1C1A),
    surfaceVariant = Color(0xFFECE9E1),
    onSurfaceVariant = Color(0xFF5D605A),
    outline = Color(0xFFCECAC1),
    outlineVariant = Color(0xFFE6E2DA),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF8F6F1),
    surfaceContainer = Color(0xFFF0EEE8),
    surfaceContainerHigh = Color(0xFFEAE7E0),
    surfaceContainerHighest = Color(0xFFE4E1DA),
    error = Color(0xFFBA1A1A),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF7CDCC2),
    onPrimary = Color(0xFF00382E),
    primaryContainer = Color(0xFF0B4E43),
    onPrimaryContainer = Color(0xFFA0F2DC),
    secondary = Color(0xFFB7CBE0),
    onSecondary = Color(0xFF203242),
    secondaryContainer = Color(0xFF2E4254),
    onSecondaryContainer = Color(0xFFD3E4F8),
    tertiary = Color(0xFFFFB59F),
    onTertiary = Color(0xFF5E1A06),
    tertiaryContainer = Color(0xFF7E2F18),
    onTertiaryContainer = Color(0xFFFFDBD0),
    background = Color(0xFF0F1413),
    onBackground = Color(0xFFE3EAE6),
    surface = Color(0xFF151B1A),
    onSurface = Color(0xFFE3EAE6),
    surfaceVariant = Color(0xFF222B29),
    onSurfaceVariant = Color(0xFFAAB5B1),
    outline = Color(0xFF3B4744),
    outlineVariant = Color(0xFF293431),
    surfaceContainerLowest = Color(0xFF0B100F),
    surfaceContainerLow = Color(0xFF171E1D),
    surfaceContainer = Color(0xFF1C2423),
    surfaceContainerHigh = Color(0xFF232C2A),
    surfaceContainerHighest = Color(0xFF2A3432),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
)

/** 指标主题色：浅色与深色下都保持可读，用于图标底色、图表和阶段条。 */
object MetricColors {
    val steps = Color(0xFFE58545)
    val sleep = Color(0xFF7A8AE0)
    val heart = Color(0xFFE26377)
    val stress = Color(0xFFA383D6)
    val bodyBattery = Color(0xFF3DB89B)
    val respiration = Color(0xFF4FB2D8)
    val hydration = Color(0xFF4C9DE8)
    val intensity = Color(0xFFE0AE4A)
    val calories = Color(0xFFE58545)
    val distance = Color(0xFF4C9DE8)
    val neutral = Color(0xFF8C9692)
}

@Composable
fun HealthTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColors
        else -> LightColors
    }
    MaterialTheme(
        colorScheme = colorScheme,
        content = content,
    )
}
