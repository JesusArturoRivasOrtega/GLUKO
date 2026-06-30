package com.citrus.gluko.ui.theme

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

private val LightColorScheme = lightColorScheme(
    primary = TealPrimary,
    onPrimary = Color.White,
    primaryContainer = MintBackground,
    onPrimaryContainer = TealDark,
    secondary = BlueSecondary,
    onSecondary = Color.White,
    secondaryContainer = BlueBackground,
    onSecondaryContainer = BlueSecondary,
    background = AppBackground,
    onBackground = TextPrimary,
    surface = SurfaceWhite,
    onSurface = TextPrimary,
    surfaceVariant = AppBackground,
    onSurfaceVariant = TextSecondary,
    outline = Color(0xFFE5E7EB),
)

private val DarkColorScheme = darkColorScheme(
    primary = TealDark80,
    onPrimary = Color(0xFF003737),
    secondary = BlueDark80,
    onSecondary = Color(0xFF003065),
    background = Color(0xFF0F1729),
    onBackground = Color(0xFFE5E7EB),
    surface = Color(0xFF1E293B),
    onSurface = Color(0xFFE5E7EB),
)

@Composable
fun GLUKOTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
