package com.echoairgroup.haven.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val HavenBackground = Color(0xFF0C100D)
val HavenSurface = Color(0xFF151B16)
val HavenSurfaceRaised = Color(0xFF1C241D)
val HavenBorder = Color(0xFF2D382F)
val HavenText = Color(0xFFF0F4EC)
val HavenMuted = Color(0xFF9AA69A)
val HavenSoft = Color(0xFF6F7D70)
val HavenAccent = Color(0xFFC5F27D)
val HavenAccentDeep = Color(0xFF8CBF59)
val HavenBlue = Color(0xFF83C9E8)
val HavenOrange = Color(0xFFE7B77F)
val HavenRed = Color(0xFFE28B83)

private val HavenColors = darkColorScheme(
    primary = HavenAccent,
    onPrimary = Color(0xFF131A11),
    secondary = HavenBlue,
    onSecondary = Color(0xFF0E171C),
    tertiary = HavenOrange,
    background = HavenBackground,
    onBackground = HavenText,
    surface = HavenSurface,
    onSurface = HavenText,
    surfaceVariant = HavenSurfaceRaised,
    onSurfaceVariant = HavenMuted,
    outline = HavenBorder,
    error = HavenRed
)

@Composable
fun HavenTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = HavenColors,
        typography = MaterialTheme.typography,
        content = content
    )
}
