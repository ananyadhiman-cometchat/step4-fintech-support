package com.fin.support.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val LightColorScheme = lightColorScheme(
    primary = FinBlue,
    onPrimary = androidx.compose.ui.graphics.Color.White,
    primaryContainer = FinBlueLight,
    secondary = FinGreen,
    surface = FinSurface,
    onSurface = FinOnSurface,
    error = FinRed
)

private val DarkColorScheme = darkColorScheme(
    primary = FinBlueLight,
    onPrimary = androidx.compose.ui.graphics.Color.Black,
    primaryContainer = FinBlueDark,
    secondary = FinGreen,
    error = FinRed
)

@Composable
fun FinSupportTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
