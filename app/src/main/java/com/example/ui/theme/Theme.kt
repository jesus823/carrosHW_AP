package com.example.ui.theme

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

private val DarkColorScheme = darkColorScheme(
    primary = RacingOrange,
    onPrimary = Color.White,
    primaryContainer = RacingOrangeDark,
    onPrimaryContainer = Color.White,
    secondary = ElevatedSteel,
    onSecondary = SilverChrome,
    background = MidnightSlate,
    onBackground = SilverChrome,
    surface = MidnightSlate,
    onSurface = SilverChrome,
    surfaceVariant = ElevatedSteel,
    onSurfaceVariant = MutedSteel,
    outline = BorderSteel,
    error = ErrorCrimsonDark,
    onError = DeepAsphalt
)

private val LightColorScheme = lightColorScheme(
    primary = RacingOrange,
    onPrimary = Color.White,
    primaryContainer = RacingOrangeLight,
    onPrimaryContainer = InkDark,
    secondary = LightSurfaceCard,
    onSecondary = InkDark,
    background = LightCanvas,
    onBackground = InkDark,
    surface = LightCanvas,
    onSurface = InkDark,
    surfaceVariant = LightSurfaceCard,
    onSurfaceVariant = InkMuted,
    outline = LightBorder,
    error = ErrorCrimson,
    onError = Color.White
)

@Composable
fun NachoCarrosTheme(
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
