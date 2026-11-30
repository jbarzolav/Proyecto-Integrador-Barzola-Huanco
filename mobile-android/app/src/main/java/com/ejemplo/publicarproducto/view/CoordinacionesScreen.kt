package com.ejemplo.publicarproducto.view

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ejemplo.publicarproducto.model.remote.ResumenChatEntregaDto
import com.ejemplo.publicarproducto.view.theme.RojoPulgaTec
import com.ejemplo.publicarproducto.viewmodel.CoordinacionesEntregaViewModel
import com.ejemplo.publicarproducto.viewmodel.EntregaViewModel
import kotlinx.coroutines.delay
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/** Bandeja de coordinación separada del historial de compras y de ventas. */
@Composable
fun CoordinacionesScreen(
    usuarioId: Long,
    pedidoInicial: Long? = null,
    consumirPedidoInicial: () -> Unit = {},
    modifier: Modifier = Modifier,
    viewModel: CoordinacionesEntregaViewModel = viewModel(key = "coordinaciones-pantalla-$usuarioId")
) {
    var busqueda by rememberSaveable { mutableStateOf("") }
    var estadoPago by rememberSaveable { mutableStateOf("") }
    var periodoDias by rememberSaveable { mutableStateOf(0) }
    var chatSeleccionado by rememberSaveable { mutableStateOf<Long?>(null) }

    LaunchedEffect(pedidoInicial) {
        if (pedidoInicial != null) {
            chatSeleccionado = pedidoInicial
            consumirPedidoInicial()
        }
    }

    LaunchedEffect(viewModel) {
        while (true) {
            viewModel.cargar()
            delay(10_000)
        }
    }

    val termino = busqueda.trim().lowercase()
    val fechaLimite = if (periodoDias > 0) LocalDate.now().minusDays((periodoDias - 1).toLong()) else null
    val chats = viewModel.chats
        .filter { chat ->
            val coincideTexto = termino.isBlank() ||
                listOf(chat.codigoPedido, chat.nombreContacto.orEmpty(), chat.productos.joinToString(" "))
                    .any { it.lowercase().contains(termino) }
            val coincidePago = estadoPago.isBlank() || chat.estadoPago == estadoPago
            val fecha = fechaLocal(chat.fechaPedido)
            // Con un período activo, las fechas ausentes o inválidas no pueden
            // considerarse dentro del rango solicitado.
            val coincidePeriodo = fechaLimite == null || (fecha != null && !fecha.isBefore(fechaLimite))
            coincideTexto && coincidePago && coincidePeriodo
        }
        .sortedWith(compareByDescending<ResumenChatEntregaDto> { it.fechaUltimoMensaje.orEmpty() }
            .thenByDescending { it.idPedido })

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 80.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        item(key = "coordinacion-header") {
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Coordinación", style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold)
                    Text("Chats de pedidos listos para coordinar",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                TextButton(onClick = viewModel::cargar, enabled = !viewModel.cargando) {
                    Text(if (viewModel.cargando) "Actualizando…" else "Actualizar")
                }
            }
        }
        item(key = "coordinacion-search") {
            OutlinedTextField(
                value = busqueda,
                onValueChange = { busqueda = it },
                modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp),
                singleLine = true,
                placeholder = { Text("Buscar persona o producto") },
                label = { Text("Buscar") },
                shape = MaterialTheme.shapes.medium
            )
        }
        item(key = "coordinacion-filtros-pago") {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Pago", modifier = Modifier.width(42.dp),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(listOf("" to "Todos", "PAGADO" to "Confirmado",
                        "PENDIENTE_EFECTIVO" to "Efectivo")) { (valor, titulo) ->
                        FilterChip(
                            selected = estadoPago == valor,
                            onClick = { estadoPago = valor },
                            label = { Text(titulo, maxLines = 1) },
                            shape = MaterialTheme.shapes.medium,
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        )
                    }
                }
            }
        }
        item(key = "coordinacion-filtros-periodo") {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Fecha", modifier = Modifier.width(42.dp),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(listOf(0 to "Todo", 7 to "7 días", 30 to "30 días")) { (dias, titulo) ->
                        FilterChip(
                            selected = periodoDias == dias,
                            onClick = { periodoDias = dias },
                            label = { Text(titulo) },
                            shape = MaterialTheme.shapes.medium,
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        )
                    }
                }
            }
        }
        when {
            viewModel.cargando && viewModel.chats.isEmpty() -> item(key = "coordinacion-loading") {
                CircularProgressIndicator(color = com.ejemplo.publicarproducto.view.theme.TurquesaTexto)
            }
            viewModel.error != null && viewModel.chats.isEmpty() -> item(key = "coordinacion-error") {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(viewModel.error.orEmpty(), color = MaterialTheme.colorScheme.error)
                    TextButton(onClick = viewModel::cargar) { Text("Reintentar") }
                }
            }
            chats.isEmpty() -> item(key = "coordinacion-vacio") {
                Text(
                    if (viewModel.chats.isEmpty()) "Aún no tienes chats de coordinación."
                    else "No hay chats que coincidan con la búsqueda o los filtros.",
                    modifier = Modifier.padding(vertical = 22.dp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            else -> items(chats, key = { it.idPedido }) { chat ->
                FilaCoordinacion(chat, onClick = { chatSeleccionado = chat.idPedido })
            }
        }
    }

    chatSeleccionado?.let { id ->
        val chatViewModel: EntregaViewModel = viewModel(key = "chat-coordinacion-$usuarioId-$id")
        LaunchedEffect(id) { chatViewModel.abrirChat(id) }
        LaunchedEffect(chatViewModel.hilo?.idPedido) {
            if (chatViewModel.hilo != null) chatViewModel.iniciarSondeo()
        }
        DisposableEffect(chatViewModel) {
            onDispose { chatViewModel.detenerSondeo() }
        }
        ChatEntregaScreen(
            id = id,
            vendedor = false,
            vm = chatViewModel,
            usuarioId = usuarioId,
            onCerrar = { chatSeleccionado = null }
        )
    }
}

@Composable
private fun FilaCoordinacion(chat: ResumenChatEntregaDto, onClick: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 13.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically) {
            Text(chat.nombreContacto.orEmpty().ifBlank { "Contacto del pedido" },
                modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis,
                fontWeight = FontWeight.SemiBold)
            Text(pagoVisible(chat.estadoPago), color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.labelSmall)
        }
        Text(chat.productos.joinToString(" · ").ifBlank { "Productos del pedido" },
            style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium,
            maxLines = 2, overflow = TextOverflow.Ellipsis)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically) {
            Text(fechaVisible(chat.fechaPedido), style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("S/ ${chat.total.setScale(2).toPlainString()}",
                style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
        }
        Text(
            chat.ultimoMensaje?.let { if (chat.mensajePropio) "Tú: $it" else it }
                ?: "Aún no hay mensajes. Abre el chat para coordinar.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1, overflow = TextOverflow.Ellipsis
        )
        TextButton(onClick = onClick, contentPadding = PaddingValues(horizontal = 0.dp, vertical = 2.dp)) {
            Text("Abrir conversación  →", style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold)
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
    }
}

private fun fechaLocal(valor: String?): LocalDate? {
    if (valor.isNullOrBlank()) return null
    return runCatching { Instant.parse(valor).atZone(ZoneId.systemDefault()).toLocalDate() }
        .getOrElse { runCatching { LocalDateTime.parse(valor).toLocalDate() }.getOrNull() }
}

private fun fechaVisible(valor: String?): String {
    val fecha = fechaLocal(valor) ?: return "Fecha no disponible"
    return fecha.format(DateTimeFormatter.ofPattern("d MMM yyyy", java.util.Locale("es", "PE")))
}

private fun pagoVisible(estado: String): String = when (estado) {
    "PAGADO" -> "Pago confirmado"
    "PENDIENTE_EFECTIVO" -> "Efectivo al entregar"
    "PENDIENTE_YAPE" -> "Yape pendiente"
    else -> estado.replace('_', ' ').lowercase().replaceFirstChar { it.uppercase() }
}
