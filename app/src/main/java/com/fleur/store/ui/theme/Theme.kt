package com.fleur.store.ui.theme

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

private val Plum = Color(0xFF5B3E96)
private val Lilac = Color(0xFFD9C8FF)
private val Blush = Color(0xFFFFD8E8)

private val LightColors = lightColorScheme(
    primary = Plum,
    onPrimary = Color.White,
    primaryContainer = Lilac,
    onPrimaryContainer = Color(0xFF1D0B45),
    secondary = Color(0xFF7A5E8E),
    tertiary = Color(0xFFA64B6B),
    tertiaryContainer = Blush,
    background = Color(0xFFFFFBFE),
    surface = Color(0xFFFFFBFE),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFCEBDFF),
    onPrimary = Color(0xFF2C1157),
    primaryContainer = Color(0xFF432878),
    onPrimaryContainer = Color(0xFFE9DDFF),
    secondary = Color(0xFFD6C1E4),
    tertiary = Color(0xFFFFB1C8),
    background = Color(0xFF15111B),
    surface = Color(0xFF15111B),
)

@Composable
fun FleurTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
    amoled: Boolean = false,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColors
        else -> LightColors
    }.let { scheme ->
        if (amoled && darkTheme) scheme.copy(background = Color.Black, surface = Color.Black) else scheme
    }
    MaterialTheme(colorScheme = colorScheme, typography = FleurTypography, shapes = FleurShapes, content = content)
}