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
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ejemplo.publicarproducto.model.remote.ResumenChatEntregaDto
import com.ejemplo.publicarproducto.viewmodel.CoordinacionesEntregaViewModel
import kotlinx.coroutines.delay
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/** Bandeja resumida común para compras y ventas; la conversación se comparte con la web. */
@Composable
fun CoordinacionesEntregaSection(
    onAbrirPedido: (Long) -> Unit,
    pedidoIdsPermitidos: Set<Long>? = null,
    modifier: Modifier = Modifier,
    viewModel: CoordinacionesEntregaViewModel = viewModel(key = "coordinaciones-entrega"),
) {
    var estadoPagoFiltro by rememberSaveable { mutableStateOf<String?>(null) }
    var periodoFiltro by rememberSaveable { mutableIntStateOf(0) }
    LaunchedEffect(viewModel) {
        while (true) {
            viewModel.cargar()
            delay(10_000)
        }
    }

    val hoy = LocalDate.now()
    // `/api/conversaciones/entrega` devuelve conversaciones en las que
    // participa la cuenta, tanto como comprador como vendedor. Esta sección
    // se inserta en ambas bandejas; limita cada una a sus propios pedidos
    // para no abrir una venta como si fuera una compra (o al revés).
    val chatsDeEstaBandeja = viewModel.chats.filter { chat ->
        pedidoIdsPermitidos == null || chat.idPedido in pedidoIdsPermitidos
    }
    val chatsVisibles = chatsDeEstaBandeja.filter { chat ->
        val coincidePago = estadoPagoFiltro == null || chat.estadoPago == estadoPagoFiltro
        val fecha = fechaPedidoLocal(chat.fechaPedido)
        val coincidePeriodo = periodoFiltro == 0 || fecha == null ||
            (!fecha.isBefore(hoy.minusDays((periodoFiltro - 1).toLong())) && !fecha.isAfter(hoy))
        coincidePago && coincidePeriodo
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

        if (chatsDeEstaBandeja.isNotEmpty()) {
            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                Text("Pago", modifier = Modifier.width(42.dp),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(listOf(null to "Todos", "PAGADO" to "Confirmado", "PENDIENTE_EFECTIVO" to "Efectivo")) { (valor, titulo) ->
                        FilterChip(
                            selected = estadoPagoFiltro == valor,
                            onClick = { estadoPagoFiltro = valor },
                            label = { Text(titulo, maxLines = 1) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                            )
                        )
                    }
                }
            }
            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                Text("Fecha", modifier = Modifier.width(42.dp),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(listOf(0 to "Todo", 7 to "7 días", 30 to "30 días")) { (dias, titulo) ->
                        FilterChip(
                            selected = periodoFiltro == dias,
                            onClick = { periodoFiltro = dias },
                            label = { Text(titulo) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                            )
                        )
                    }
                }
            }
        }

        when {
            viewModel.cargando && viewModel.chats.isEmpty() -> CircularProgressIndicator()
            viewModel.error != null && viewModel.chats.isEmpty() -> Column {
                Text(viewModel.error.orEmpty(), color = MaterialTheme.colorScheme.error)
                TextButton(onClick = viewModel::cargar) { Text("Reintentar") }
            }
            chatsDeEstaBandeja.isEmpty() -> Text("Aún no tienes chats de entrega para estos pedidos.",
                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            chatsVisibles.isEmpty() -> Text("No hay coordinaciones que coincidan con estos filtros.",
                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            else -> LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(chatsVisibles, key = { it.idPedido }) { chat ->
                    ChatEntregaResumen(chat, onAbrir = { onAbrirPedido(chat.idPedido) })
                }
            }
        }
    }
}

private fun fechaPedidoLocal(fecha: String?): LocalDate? {
    if (fecha.isNullOrBlank()) return null
    return runCatching { Instant.parse(fecha).atZone(ZoneId.systemDefault()).toLocalDate() }
        .getOrElse { runCatching { LocalDateTime.parse(fecha).toLocalDate() }.getOrNull() }
}

private fun fechaPedidoVisible(fecha: String?): String {
    val local = fechaPedidoLocal(fecha) ?: return "Fecha no disponible"
    return local.format(DateTimeFormatter.ofPattern("d MMM yyyy", java.util.Locale("es", "PE")))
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
            Text(chat.productos.joinToString(" · ").ifBlank { "Productos del pedido" },
                style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium,
                maxLines = 1, overflow = TextOverflow.Ellipsis)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(fechaPedidoVisible(chat.fechaPedido), style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("S/ ${chat.total.setScale(2).toPlainString()}",
                    style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
            }
            Text(chat.ultimoMensaje?.let { (if (chat.mensajePropio) "Tú: " else "") + it }
                ?: "Aún no hay mensajes. Abre el chat para coordinar.",
                style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            TextButton(onClick = onAbrir) { Text("Abrir conversación  →") }
        }
    }
}

private fun estadoPagoVisible(estado: String): String = when (estado) {
    "PAGADO" -> "Pago confirmado"
    "PENDIENTE_EFECTIVO" -> "Efectivo al entregar"
    else -> estado.replace('_', ' ').lowercase().replaceFirstChar { it.uppercase() }
}
