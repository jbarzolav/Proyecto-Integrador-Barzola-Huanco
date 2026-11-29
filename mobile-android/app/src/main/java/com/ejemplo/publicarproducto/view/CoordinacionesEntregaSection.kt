package com.ejemplo.publicarproducto.view

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ejemplo.publicarproducto.model.remote.ResumenChatEntregaDto
import com.ejemplo.publicarproducto.viewmodel.CoordinacionesEntregaViewModel
import kotlinx.coroutines.delay

/** Bandeja resumida común para compras y ventas; la conversación se comparte con la web. */
@Composable
fun CoordinacionesEntregaSection(
    onAbrirPedido: (Long) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: CoordinacionesEntregaViewModel = viewModel(key = "coordinaciones-entrega"),
) {
    LaunchedEffect(viewModel) {
        while (true) {
            viewModel.cargar()
            delay(10_000)
        }
    }

    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Column(Modifier.weight(1f)) {
                Text("Coordinación", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text("Chats de pedidos listos para coordinar", style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            TextButton(onClick = viewModel::cargar, enabled = !viewModel.cargando) { Text("Actualizar") }
        }

        when {
            viewModel.cargando && viewModel.chats.isEmpty() -> CircularProgressIndicator()
            viewModel.error != null && viewModel.chats.isEmpty() -> Column {
                Text(viewModel.error.orEmpty(), color = MaterialTheme.colorScheme.error)
                TextButton(onClick = viewModel::cargar) { Text("Reintentar") }
            }
            viewModel.chats.isEmpty() -> Text("Aún no tienes chats de entrega.",
                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            else -> LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(viewModel.chats, key = { it.idPedido }) { chat ->
                    ChatEntregaResumen(chat, onAbrir = { onAbrirPedido(chat.idPedido) })
                }
            }
        }
    }
}

@Composable
private fun ChatEntregaResumen(chat: ResumenChatEntregaDto, onAbrir: () -> Unit) {
    Card(
        modifier = Modifier.width(270.dp).clickable(onClick = onAbrir),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(chat.nombreContacto.orEmpty().ifBlank { "Contacto del pedido" },
                    fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f))
                Text(estadoPagoVisible(chat.estadoPago), style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary)
            }
            Text("Pedido ${chat.codigoPedido}", style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(chat.productos.joinToString(" · ").ifBlank { "Productos del pedido" },
                style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(chat.ultimoMensaje?.let { (if (chat.mensajePropio) "Tú: " else "") + it }
                ?: "Aún no hay mensajes. Abre el chat para coordinar.",
                style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            TextButton(onClick = onAbrir) { Text("Ver pedido y abrir chat") }
        }
    }
}

private fun estadoPagoVisible(estado: String): String = when (estado) {
    "PAGADO" -> "Pago confirmado"
    "PENDIENTE_EFECTIVO" -> "Efectivo al entregar"
    else -> estado.replace('_', ' ').lowercase().replaceFirstChar { it.uppercase() }
}
