package com.ejemplo.publicarproducto.view

import com.ejemplo.publicarproducto.domain.*
import com.ejemplo.publicarproducto.view.components.*
import com.ejemplo.publicarproducto.viewmodel.*
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.Surface
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ejemplo.publicarproducto.model.PedidoVendedorResponse
import com.ejemplo.publicarproducto.view.theme.RojoPulgaTec
import com.ejemplo.publicarproducto.view.theme.CoralPulgaTecVivo
import com.ejemplo.publicarproducto.view.theme.RojoPulgaTecOscuro
import com.ejemplo.publicarproducto.view.theme.RojoPulgaTecSuave

/**
 * HU 48 - Pedidos recibidos con solo los productos del vendedor.
 * HU 49 - Selector de estado y acción Guardar sobre cada pedido.
 */
@Composable
fun PedidosRecibidosScreen(
    modifier: Modifier = Modifier,
    viewModel: PedidosRecibidosViewModel = viewModel(),
    pedidoAChat: Long? = null,
    onChatAbierto: () -> Unit = {}
) {
    // R6 - Antes esta pantalla repetía cada 15 s una llamada a
    // `cargarNotificaciones()`, que ya era un no-op: los avisos se observan
    // de forma reactiva desde la copia local de Room (`observarAvisos`), así
    // que el bucle solo consumía recursos sin aportar nada. Se elimina y el
    // aviso sigue llegando solo cuando cambia la copia local.
    LaunchedEffect(Unit) {
        if (viewModel.pedidos.isEmpty() && !viewModel.cargando) viewModel.cargar()
    }
    LaunchedEffect(pedidoAChat) {
        pedidoAChat?.let {
            viewModel.limpiarFiltros()
            viewModel.enfocarPedido(it)
        }
    }
    var mostrarFiltros by rememberSaveable { mutableStateOf(false) }
    var mostrarAvisos by rememberSaveable { mutableStateOf(false) }
    var estadoCola by rememberSaveable { mutableStateOf("TODOS") }
    val resultados = viewModel.pedidosFiltrados
    val filtrosCola = listOf(
        "TODOS" to "Todos",
        "REGISTRADO" to "Por confirmar",
        "EN_PROCESO" to "En proceso",
        "ENTREGADO" to "Entregados",
        "CANCELADO" to "Cancelados"
    )
    val conteoCola = filtrosCola.associate { (estado, _) ->
        estado to if (estado == "TODOS") viewModel.pedidos.size
        else viewModel.pedidos.count { claveEstadoPedido(it.estado) == claveEstadoPedido(estado) }
    }
    val resultadosCola = resultados.filter { pedido ->
        estadoCola == "TODOS" || claveEstadoPedido(pedido.estado) == claveEstadoPedido(estadoCola)
    }
    val activos = viewModel.filtrosAplicados
    val resumen = listOfNotNull(
        activos.estado.takeIf { it.isNotBlank() }?.let(::estadoPedidoVisible),
        activos.desde.takeIf { it.isNotBlank() }?.let { "Desde $it" },
        activos.hasta.takeIf { it.isNotBlank() }?.let { "Hasta $it" },
        activos.productoId.takeIf { it.isNotBlank() }?.let { id ->
            viewModel.pedidos.asSequence().flatMap { it.productos.asSequence() }
                .firstOrNull { it.idProducto?.toString() == id }?.nombreProducto ?: "Producto no disponible"
        }
    )
    val pedidosOrdenados = remember(resultadosCola, viewModel.pedidoEnfocadoId) {
        resultadosCola.sortedWith(
            compareByDescending<PedidoVendedorResponse> { it.idPedido == viewModel.pedidoEnfocadoId }
                .thenBy { prioridadColaPedido(it.estado) }
                // FIFO dentro de cada prioridad: los pedidos más antiguos
                // de esa cola quedan primero para no perderlos de vista.
                .thenBy { it.fecha.orEmpty() }
                .thenBy { it.idPedido }
        )
    }
    val listaState = rememberLazyListState()
    LaunchedEffect(viewModel.pedidoEnfocadoId, pedidosOrdenados) {
        val indice = pedidosOrdenados.indexOfFirst { it.idPedido == viewModel.pedidoEnfocadoId }
        if (indice >= 0) listaState.animateScrollToItem(indice + 1)
    }

    LazyColumn(
        state = listaState,
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "ventas-encabezado") {
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Ventas", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = RojoPulgaTecOscuro)
                Text("Pedidos recibidos de tus productos", style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            OutlinedButton(
                onClick = { mostrarFiltros = !mostrarFiltros },
                shape = MaterialTheme.shapes.medium,
                border = BorderStroke(1.dp, RojoPulgaTec),
                colors = androidx.compose.material3.ButtonDefaults.outlinedButtonColors(contentColor = RojoPulgaTecOscuro)
            ) { Text(if (mostrarFiltros) "Cerrar" else "Filtrar") }
        }
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(filtrosCola, key = { it.first }) { (estado, etiqueta) ->
                FilterChip(
                    selected = estadoCola == estado,
                    onClick = { estadoCola = estado },
                    label = { Text("$etiqueta · ${conteoCola[estado] ?: 0}") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = RojoPulgaTec,
                        selectedLabelColor = com.ejemplo.publicarproducto.view.theme.GrafitoPulgaTec
                    )
                )
            }
        }
        Card(
            shape = MaterialTheme.shapes.large,
            colors = androidx.compose.material3.CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                Modifier.fillMaxWidth().padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.primaryContainer, modifier = Modifier.size(44.dp)) {
                    Box(contentAlignment = Alignment.Center) {
                        androidx.compose.material3.Icon(Icons.Default.Inventory2, contentDescription = null, tint = MaterialTheme.colorScheme.onSecondaryContainer)
                    }
                }
                Column(Modifier.weight(1f)) {
                    Text("Tu actividad", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSecondaryContainer)
                    Text("Sigue y gestiona tus ventas", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.78f))
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(if (viewModel.cargando) "—" else pedidosOrdenados.size.toString(),
                        style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSecondaryContainer)
                    Text(if (pedidosOrdenados.size == 1) "pedido" else "pedidos", style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.78f))
                }
            }
        }
        if (resumen.isNotEmpty()) Card(Modifier.fillMaxWidth()) {
            Row(Modifier.padding(start = 12.dp, end = 8.dp, top = 6.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(resumen.joinToString(" · "), modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                TextButton(onClick = viewModel::limpiarFiltros,
                    colors = androidx.compose.material3.ButtonDefaults.textButtonColors(contentColor = RojoPulgaTec)) { Text("Limpiar") }
            }
        }
        // Mejora técnica Offline First: modo sin conexión, pendientes y avisos.
        IndicadorOffline(
            sinConexion = viewModel.sinConexion,
            pendientes = viewModel.pendientesSincronizacion,
            aviso = viewModel.avisoSincronizacion,
            rechazo = viewModel.rechazoSincronizacion
        )
        val avisos = viewModel.notificaciones.filter { it.tipo == "NUEVA_COMPRA" }
        if (avisos.isNotEmpty()) TextButton(onClick = { mostrarAvisos = !mostrarAvisos },
            colors = androidx.compose.material3.ButtonDefaults.textButtonColors(contentColor = RojoPulgaTec)) {
            Text(if (mostrarAvisos) "Ocultar avisos" else "Avisos de compra (${avisos.size})")
        }
        if (mostrarAvisos) Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                avisos.forEachIndexed { indice, aviso ->
                    if (indice > 0) HorizontalDivider()
                    Text(resumenNotificacionVisible(aviso), fontWeight = FontWeight.SemiBold)
                    Text(fechaHoraPedidoVisible(aviso.fecha), style = MaterialTheme.typography.bodySmall)
                    aviso.idPedido?.let { id ->
                        TextButton(onClick = { viewModel.enfocarPedido(id); mostrarAvisos = false }) { Text("Ver pedido") }
                    }
                }
            }
        }
        if (mostrarFiltros) {
        Card(Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Filtrar ventas", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = RojoPulgaTecOscuro)
        SelectorFiltro("Estado: todos", viewModel.estadoFiltro, listOf(
            "" to "Todos", "REGISTRADO" to "Registrado", "EN_PROCESO" to "En proceso",
            "ENTREGADO" to "Entregado", "CANCELADO" to "Cancelado"
        )) { viewModel.cambiarEstadoFiltro(it) }
        OutlinedTextField(viewModel.desdeFiltro, { viewModel.cambiarDesdeFiltro(it.take(10)) }, label = { Text("Desde (AAAA-MM-DD)") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(viewModel.hastaFiltro, { viewModel.cambiarHastaFiltro(it.take(10)) }, label = { Text("Hasta (AAAA-MM-DD)") }, modifier = Modifier.fillMaxWidth())
        val opcionesProducto = viewModel.pedidos.flatMap { it.productos }
            .distinctBy { it.idProducto }
            .mapNotNull { producto -> producto.idProducto?.let { it.toString() to producto.nombreProducto.orEmpty() } }
        SelectorFiltro("Producto: todos", viewModel.productoIdFiltro, listOf("" to "Todos") + opcionesProducto) { viewModel.cambiarProductoIdFiltro(it) }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { viewModel.aplicarFiltros(); if (viewModel.errorFiltro == null) mostrarFiltros = false }) { Text("Aplicar filtros") }
            TextButton(onClick = viewModel::limpiarFiltros) { Text("Limpiar") }
        }
        viewModel.errorFiltro?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        }
        }
        }
        viewModel.mensaje?.let { Text(it, color = MaterialTheme.colorScheme.primary) }
        }
        }
        when {
            viewModel.cargando -> item(key = "ventas-cargando") {
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
            viewModel.error != null -> item(key = "ventas-error") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(viewModel.error.orEmpty(), color = MaterialTheme.colorScheme.error)
                Button(onClick = viewModel::cargar, modifier = Modifier.fillMaxWidth(),
                    colors = androidx.compose.material3.ButtonDefaults.buttonColors(containerColor = RojoPulgaTec)) { Text("Reintentar") }
                }
            }
            viewModel.pedidos.isEmpty() -> item(key = "ventas-vacio") {
                Text("Aún no tienes pedidos que incluyan tus productos.")
            }
            pedidosOrdenados.isEmpty() -> item(key = "ventas-sin-resultados") {
                Text("No hay pedidos que coincidan con los filtros.")
            }
            else -> items(pedidosOrdenados, key = { "pedido-${it.idPedido}" }) { pedido ->
                PedidoRecibidoCard(
                    pedido,
                    viewModel,
                    abrirChat = pedido.idPedido == pedidoAChat,
                    onChatAbierto = onChatAbierto
                )
            }
        }
    }
}

/** Los pedidos por atender y en preparación preceden a los estados finales. */
private fun prioridadColaPedido(estado: String): Int = when (estado.uppercase()) {
    "REGISTRADO" -> 0
    "EN_PROCESO" -> 1
    "ENTREGADO", "CANCELADO" -> 2
    else -> 3
}

@Composable
private fun PedidoRecibidoCard(
    pedido: PedidoVendedorResponse,
    viewModel: PedidosRecibidosViewModel,
    abrirChat: Boolean = false,
    onChatAbierto: () -> Unit = {}
) {
    var menuAbierto by remember(pedido.idPedido) { mutableStateOf(false) }
    var seleccionado by remember(pedido.idPedido) { mutableStateOf("") }
    val permitidos = pedido.estadosPermitidos.orEmpty()
    var detalle by rememberSaveable(pedido.idPedido) { mutableStateOf(abrirChat) }
    LaunchedEffect(viewModel.pedidoEnfocadoId) {
        if (viewModel.pedidoEnfocadoId == pedido.idPedido) detalle = true
    }

    Surface(
        color = Color.White,
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(1.dp, RojoPulgaTecSuave),
        shadowElevation = 3.dp,
        tonalElevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Surface(
                color = RojoPulgaTecSuave,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Compra recibida", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = RojoPulgaTecOscuro)
                        EstadoPedidoBadge(pedido.estado)
                    }
                    Text(fechaHoraPedidoVisible(pedido.fecha), style = MaterialTheme.typography.bodySmall, color = RojoPulgaTecOscuro.copy(alpha = 0.72f))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("${pedido.productos.size} ${if (pedido.productos.size == 1) "producto" else "productos"}", style = MaterialTheme.typography.bodyMedium, color = RojoPulgaTecOscuro)
                        Text("Total: S/ ${pedido.total.setScale(2).toPlainString()}", fontWeight = FontWeight.Bold, color = RojoPulgaTec)
                    }
                }
            }

            viewModel.estadosPendientes[pedido.idPedido]?.let { pendiente ->
                Text(
                    "Estado pendiente de sincronizar: ${estadoPedidoVisible(pendiente)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            OutlinedButton(onClick = { detalle = !detalle }, modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium, border = BorderStroke(1.dp, RojoPulgaTec),
                colors = androidx.compose.material3.ButtonDefaults.outlinedButtonColors(contentColor = RojoPulgaTecOscuro)) {
                Text(if (detalle) "Ocultar gestión" else "Ver pedido y gestionar")
            }

            if (detalle) {
                HorizontalDivider()
                Text("Productos incluidos", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                pedido.productos.forEach { producto ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${producto.nombreProducto.orEmpty()} × ${producto.cantidad ?: 0}", modifier = Modifier.weight(1f), fontWeight = FontWeight.SemiBold)
                        Text("S/ ${producto.subtotal?.setScale(2)?.toPlainString() ?: "0.00"}")
                    }
                }
                Text("Actualizado: ${fechaHoraPedidoVisible(pedido.fechaActualizacion ?: pedido.fecha)}",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                HorizontalDivider()
                CoordinarEntrega(
                    pedido.idPedido,
                    vendedor = true,
                    abrirChatInicial = abrirChat,
                    onChatInicialAbierto = onChatAbierto
                )
                if (permitidos.isNotEmpty()) {
                    Text("Cambiar estado del pedido", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Box {
                        OutlinedButton(onClick = { menuAbierto = true }, enabled = viewModel.guardandoId == null) {
                            Text(if (seleccionado !in permitidos) "Elegir nuevo estado" else estadoPedidoVisible(seleccionado))
                        }
                        DropdownMenu(expanded = menuAbierto, onDismissRequest = { menuAbierto = false }) {
                            permitidos.forEach { estado ->
                                DropdownMenuItem(text = { Text(estadoPedidoVisible(estado)) }, onClick = {
                                    seleccionado = estado
                                    menuAbierto = false
                                })
                            }
                        }
                    }
                    if (seleccionado in permitidos) Button(
                        onClick = { viewModel.actualizarEstado(pedido.idPedido, seleccionado) },
                        enabled = viewModel.guardandoId == null,
                        modifier = Modifier.fillMaxWidth(),
                        colors = androidx.compose.material3.ButtonDefaults.buttonColors(containerColor = RojoPulgaTec)
                    ) { Text(if (viewModel.guardandoId == pedido.idPedido) "Guardando..." else "Guardar estado") }
                }
            }
        }
    }
}
