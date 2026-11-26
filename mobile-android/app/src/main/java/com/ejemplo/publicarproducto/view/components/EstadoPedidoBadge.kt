package com.ejemplo.publicarproducto.view.components

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
fun EstadoPedidoBadge(estado: String?, modifier: Modifier = Modifier) {
    val color = when (estado) {
        "ENTREGADO" -> MaterialTheme.colorScheme.primaryContainer
        "CANCELADO" -> MaterialTheme.colorScheme.errorContainer
        else -> MaterialTheme.colorScheme.secondaryContainer
    }
    Surface(modifier = modifier, color = color, shape = RoundedCornerShape(50)) {
        Text(
            text = estadoPedidoVisible(estado),
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold
        )
    }
}
