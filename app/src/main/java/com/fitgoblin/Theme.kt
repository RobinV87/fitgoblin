package com.fitgoblin

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

internal val Charcoal = Color(0xFF101012)
internal val SurfaceDark = Color(0xFF1B1B1E)
internal val Raised = Color(0xFF242428)
internal val Border = Color(0xFF343438)
internal val Ember = Color(0xFFFF923D)
internal val Gold = Color(0xFFE9B949)
internal val Blue = Color(0xFF4BA9ED)
internal val Violet = Color(0xFFA78BFA)
internal val Green = Color(0xFF71D083)
internal val Ink = Color(0xFFF5F5F5)
internal val Muted = Color(0xFFA1A1AA)

@Composable
internal fun FitGoblinTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Ember, onPrimary = Charcoal, secondary = Gold,
            background = Charcoal, onBackground = Ink, surface = SurfaceDark,
            onSurface = Ink, surfaceVariant = Raised, onSurfaceVariant = Muted, outline = Border,
        ),
        content = content,
    )
}
