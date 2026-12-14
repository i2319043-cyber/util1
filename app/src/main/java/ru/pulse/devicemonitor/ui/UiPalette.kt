package ru.pulse.devicemonitor.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

internal object UiPalette {
    val canvas: Color
        @Composable get() = MaterialTheme.colorScheme.background
    val surface: Color
        @Composable get() = MaterialTheme.colorScheme.surface
    val ink: Color
        @Composable get() = MaterialTheme.colorScheme.onSurface
    val muted: Color
        @Composable get() = MaterialTheme.colorScheme.onSurfaceVariant
    val accent: Color
        @Composable get() = MaterialTheme.colorScheme.secondary
    val accentStrong: Color
        @Composable get() = MaterialTheme.colorScheme.primary
    val track: Color
        @Composable get() = MaterialTheme.colorScheme.surfaceVariant
    val hero: Color
        @Composable get() = MaterialTheme.colorScheme.primaryContainer
    val heroText: Color
        @Composable get() = MaterialTheme.colorScheme.onPrimaryContainer
    val heroMuted: Color
        @Composable get() = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.72f)
    val mint: Color
        @Composable get() = MaterialTheme.colorScheme.secondaryContainer
    val warning: Color
        @Composable get() = MaterialTheme.colorScheme.error
}
