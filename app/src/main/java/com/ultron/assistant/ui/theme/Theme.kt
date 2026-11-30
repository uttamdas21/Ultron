package com.ultron.assistant.ui.theme

import android.app.Activity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val DarkColorScheme = darkColorScheme(
    primary = UltronRedPrimary,
    onPrimary = TextPrimary,
    secondary = UltronCyan,
    onSecondary = UltronVoidBlack,
    tertiary = UltronAmber,
    background = UltronVoidBlack,
    surface = UltronDarkSurface,
    onBackground = TextPrimary,
    onSurface = TextPrimary
)

@Composable
fun UltronTheme(
    content: @Composable () -> Unit
) {
    val colorScheme = DarkColorScheme
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            window.statusBarColor = UltronVoidBlack.toArgb()
            window.navigationBarColor = UltronVoidBlack.toArgb()
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = false
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
