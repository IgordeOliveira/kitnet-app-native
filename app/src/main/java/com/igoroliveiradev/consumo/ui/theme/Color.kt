package com.igoroliveiradev.consumo.ui.theme

import androidx.compose.ui.graphics.Color
import com.igoroliveiradev.consumo.domain.model.UtilityType

/** Porta de `kitnetapp/src/theme/index.ts`. Energia = amarelo âmbar · Água = azul. */
object UtilityColors {
    val Energy = Color(0xFFD4A106)
    val EnergySurface = Color(0xFFFFF8E0)
    val Water = Color(0xFF1A73C7)
    val WaterSurface = Color(0xFFE3F2FD)
}

/** Fundo do header / status bar (`HEADER_SURFACE_COLOR`). */
val HeaderSurfaceColor = Color(0xFFE8F2FC)

internal val OnPrimary = Color(0xFF1A2B3D)
internal val PrimaryContainer = Color(0xFFFFF3C4)
internal val OnPrimaryContainer = Color(0xFF5C4A00)
internal val OnSecondary = Color(0xFFFFFFFF)
internal val Ink = Color(0xFF1A2B3D)
internal val Background = Color(0xFFF6F9FC)
internal val Surface = Color(0xFFFFFFFF)
internal val SurfaceVariant = Color(0xFFE8EEF5)
internal val OnSurfaceVariant = Color(0xFF4A5F73)
internal val Outline = Color(0xFF9BB5CE)
internal val OutlineVariant = Color(0xFFD0DFED)
internal val Error = Color(0xFFB3261E)

/** Cor de destaque do tipo de conta. */
fun utilityAccent(type: UtilityType): Color = when (type) {
    UtilityType.ENERGY -> UtilityColors.Energy
    UtilityType.WATER -> UtilityColors.Water
}

/** Superfície (fundo suave) do tipo de conta. */
fun utilitySurface(type: UtilityType): Color = when (type) {
    UtilityType.ENERGY -> UtilityColors.EnergySurface
    UtilityType.WATER -> UtilityColors.WaterSurface
}
