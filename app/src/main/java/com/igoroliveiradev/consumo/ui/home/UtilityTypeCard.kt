package com.igoroliveiradev.consumo.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.igoroliveiradev.consumo.domain.format.utilityLabel
import com.igoroliveiradev.consumo.domain.model.UtilityType
import com.igoroliveiradev.consumo.ui.theme.utilityAccent
import com.igoroliveiradev.consumo.ui.theme.utilitySurface

/** Tag do cartão de tipo (Energia/Água), usada pela Início e pelo Editar mês. */
fun utilityTypeCardTag(type: UtilityType): String = "typeCard.${type.storageKey}"

/**
 * Cartão grande de escolha do tipo de conta (ícone + "Energia"/"Água"), com selo opcional.
 *
 * @param enabled falso = tipo já lançado na Início: cinza, translúcido e sem clique.
 * @param badge texto do selo ("Já lançado", "Lançado"...); nulo = sem selo.
 */
@Composable
fun UtilityTypeCard(
    type: UtilityType,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    badge: String? = null,
    elevation: Dp = 0.dp,
) {
    val colors = MaterialTheme.colorScheme
    val color = if (enabled) utilityAccent(type) else colors.onSurfaceVariant
    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier
            .alpha(if (enabled) 1f else 0.65f)
            .testTag(utilityTypeCardTag(type)),
        shape = RoundedCornerShape(16.dp),
        color = if (enabled) utilitySurface(type) else colors.surfaceVariant,
        border = BorderStroke(2.dp, if (enabled) color else colors.outlineVariant),
        shadowElevation = elevation,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                if (type == UtilityType.ENERGY) Icons.Filled.Bolt else Icons.Filled.WaterDrop,
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(32.dp),
            )
            Text(
                utilityLabel(type),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = color,
            )
            if (badge != null) DoneBadge(badge)
        }
    }
}

@Composable
private fun DoneBadge(text: String) {
    val colors = MaterialTheme.colorScheme
    Surface(shape = RoundedCornerShape(20.dp), color = colors.secondaryContainer) {
        Row(
            Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(
                Icons.Outlined.CheckCircle,
                contentDescription = null,
                tint = colors.primary,
                modifier = Modifier.size(13.dp),
            )
            Text(
                text,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = colors.primary,
                textAlign = TextAlign.Center,
            )
        }
    }
}
