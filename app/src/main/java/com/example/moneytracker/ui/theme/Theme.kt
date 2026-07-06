package com.example.moneytracker.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val LightColorScheme = lightColorScheme(
    primary = Amber500,
    onPrimary = White,
    primaryContainer = Amber400,
    onPrimaryContainer = TextPrimary,
    secondary = MinionBlue,
    onSecondary = White,
    secondaryContainer = MinionBlueLight,
    onSecondaryContainer = White,
    background = Background,
    onBackground = TextPrimary,
    surface = Surface,
    onSurface = TextPrimary,
    surfaceVariant = Gray100,
    onSurfaceVariant = TextSecondary,
    outline = Divider,
    error = ExpenseRed,
    onError = White,
)

@Composable
fun MoneyTrackerTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LightColorScheme,
        typography = Typography,
        content = content
    )
}
