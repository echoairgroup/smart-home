package com.echoairgroup.haven.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Composable
fun HavenTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = Color(0xFF3F7658), onPrimary = Color.White,
            secondary = Color(0xFFE18A55), background = Color(0xFFF7F6F2),
            onBackground = Color(0xFF232722), surface = Color(0xFFFFFEFA),
            onSurface = Color(0xFF232722), surfaceVariant = Color(0xFFE8F0E8),
            onSurfaceVariant = Color(0xFF2E5D43), outline = Color(0xFFE6E5DC)
        ),
        typography = Typography(),
        shapes = Shapes(
            small = androidx.compose.foundation.shape.RoundedCornerShape(10.dp),
            medium = androidx.compose.foundation.shape.RoundedCornerShape(16.dp),
            large = androidx.compose.foundation.shape.RoundedCornerShape(22.dp)
        ),
        content = content
    )
}
