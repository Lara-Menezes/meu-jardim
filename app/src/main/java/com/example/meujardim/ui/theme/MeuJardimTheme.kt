package com.example.meujardim.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val Cores = lightColorScheme(
    primary = Color(0xFF285943),
    onPrimary = Color.White,
    secondary = Color(0xFF41664E),
    secondaryContainer = Color(0xFFDDEBDD),
    onSecondaryContainer = Color(0xFF203B29),
    background = Color(0xFFF5F7F1),
    onBackground = Color(0xFF1D2B22),
    surface = Color(0xFFFCFDF9),
    onSurface = Color(0xFF1D2B22),
    surfaceVariant = Color(0xFFE5EEE3),
    onSurfaceVariant = Color(0xFF415449),
    outline = Color(0xFF687C6D)
)

@Composable
fun MeuJardimTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = Cores,
        shapes = Shapes(medium = RoundedCornerShape(16.dp), large = RoundedCornerShape(24.dp)),
        content = content
    )
}
