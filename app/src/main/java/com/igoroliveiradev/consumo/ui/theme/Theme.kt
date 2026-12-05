package com.igoroliveiradev.consumo.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Text
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp

/** Paleta clara do original (só tema claro: `userInterfaceStyle: light`). */
val ConsumoColorScheme = lightColorScheme(
    primary = UtilityColors.Energy,
    onPrimary = OnPrimary,
    primaryContainer = PrimaryContainer,
    onPrimaryContainer = OnPrimaryContainer,
    secondary = UtilityColors.Water,
    onSecondary = OnSecondary,
    secondaryContainer = HeaderSurfaceColor,
    onSecondaryContainer = Ink,
    background = Background,
    onBackground = Ink,
    surface = Surface,
    onSurface = Ink,
    surfaceVariant = SurfaceVariant,
    onSurfaceVariant = OnSurfaceVariant,
    outline = Outline,
    outlineVariant = OutlineVariant,
    error = Error,
)

/** `roundness: 16` do original como base; tamanhos menores para chips e células. */
val ConsumoShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun ConsumoTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = ConsumoColorScheme,
        typography = ConsumoTypography,
        shapes = ConsumoShapes,
        content = content,
    )
}

@Preview(showBackground = true, widthDp = 360)
@Composable
private fun ConsumoThemePreview() {
    ConsumoTheme {
        val c = MaterialTheme.colorScheme
        val t = MaterialTheme.typography
        Column(
            Modifier.background(c.background).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            listOf(
                "primary" to c.primary,
                "primaryContainer" to c.primaryContainer,
                "secondary" to c.secondary,
                "header" to HeaderSurfaceColor,
                "energySurface" to UtilityColors.EnergySurface,
                "waterSurface" to UtilityColors.WaterSurface,
                "surfaceVariant" to c.surfaceVariant,
                "error" to c.error,
            ).forEach { (name, color) -> Swatch(name, color) }
            Text("displaySmall", style = t.displaySmall)
            Text("headlineMedium", style = t.headlineMedium)
            Text("titleLarge", style = t.titleLarge)
            Text("titleMedium", style = t.titleMedium)
            Text("labelLarge", style = t.labelLarge)
            Text("bodyMedium — R$ 437,90", style = t.bodyMedium)
        }
    }
}

@Composable
private fun Swatch(name: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .size(32.dp)
                .background(color, MaterialTheme.shapes.extraSmall),
        )
        Text(name, Modifier.padding(start = 12.dp), style = MaterialTheme.typography.bodyMedium)
    }
}
