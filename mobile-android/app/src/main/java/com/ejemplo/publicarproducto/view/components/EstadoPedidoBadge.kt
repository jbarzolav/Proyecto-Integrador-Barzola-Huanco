package com.ejemplo.publicarproducto.view.components

import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ejemplo.publicarproducto.view.theme.AzulNocheTecsup
import com.ejemplo.publicarproducto.view.theme.TurquesaTecsup
import com.ejemplo.publicarproducto.view.theme.VerdeExito
import com.ejemplo.publicarproducto.view.theme.VerdeExitoFondo
import com.ejemplo.publicarproducto.view.theme.RojoError
import com.ejemplo.publicarproducto.view.theme.RojoErrorFondo
import com.ejemplo.publicarproducto.domain.claveEstadoPedido

@Composable
fun EstadoPedidoBadge(
    estado: String?,
    modifier: Modifier = Modifier,
    shape: Shape = RectangleShape
) {
    val (fondo, tinta) = when (claveEstadoPedido(estado)) {
        "ENTREGADO" -> VerdeExitoFondo to VerdeExito
        "CANCELADO" -> RojoErrorFondo to RojoError
        else -> TurquesaTecsup.copy(alpha = 0.14f) to AzulNocheTecsup
    }
    Surface(modifier = modifier, color = fondo, shape = shape) {
        Text(
            text = estadoPedidoVisible(estado),
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = tinta
        )
    }
}
