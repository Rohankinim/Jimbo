package com.jimbo.fit.core.design

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val JimboDarkScheme = darkColorScheme(
    primary = JimboColors.Accent,
    onPrimary = JimboColors.OnAccent,
    background = JimboColors.Background,
    onBackground = JimboColors.TextPrimary,
    surface = JimboColors.Surface,
    onSurface = JimboColors.TextPrimary,
    surfaceVariant = JimboColors.SurfaceRaised,
    onSurfaceVariant = JimboColors.TextSecondary,
    outline = JimboColors.Outline,
    secondaryContainer = JimboColors.SurfaceRaised,
    onSecondaryContainer = JimboColors.TextPrimary,
)

/** Dark-only by design (spec section 4.1). */
@Composable
fun JimboTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = JimboDarkScheme,
        typography = JimboTypography,
        content = content,
    )
}
