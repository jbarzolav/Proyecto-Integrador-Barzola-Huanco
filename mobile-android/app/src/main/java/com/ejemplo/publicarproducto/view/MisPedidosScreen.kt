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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ejemplo.publicarproducto.model.PedidoResponse
import com.ejemplo.publicarproducto.view.theme.FondoNeutro
import com.ejemplo.publicarproducto.view.theme.RojoPulgaTec
import com.ejemplo.publicarproducto.view.theme.CoralPulgaTecVivo
import com.ejemplo.publicarproducto.view.theme.RojoPulgaTecOscuro
import com.ejemplo.publicarproducto.view.theme.RojoPulgaTecSuave

@Composable
@OptIn(ExperimentalMaterial3Api::class)
fun MisPedidosScreen(
    onVolver: () -> Unit,
    onVerDetalle: (Long) -> Unit = {},
    onAbrirNotificaciones: () -> Unit = {},
    modifier: Modifier = Modifier,
    viewModel: MisPedidosViewModel = viewModel()
) {
    // Actualiza al abrir; durante la compra el usuario puede refrescar la lista
    // con el botón para que ninguna consulta interrumpa sus pasos.
    LaunchedEffect(Unit) {
        if (!viewModel.cargando) viewModel.cargar()
    }
    var filtrosExpandidos by rememberSaveable { mutableStateOf(false) }
    val teclado = LocalSoftwareKeyboardController.current
    val pedidosFiltrados = viewModel.pedidosFiltrados
    val filtrosActivos = viewModel.filtrosAplicados
    val estados = listOf(
        "REGISTRADO" to "Registrado",
        "EN_PROCESO" to "En proceso",
        "ENTREGADO" to "Entregados",
        "CANCELADO" to "Cancelados",
        "" to "Todos"
    )
    val conteos = estados.associate { (estado, _) ->
        estado to if (estado.isBlank()) viewModel.pedidos.size
        else viewModel.pedidos.count { claveEstadoPedido(it.estado) == claveEstadoPedido(estado) }
    }
    val filtrosRangoActivos = filtrosActivos.desde.isNotBlank() || filtrosActivos.hasta.isNotBlank() ||
        filtrosActivos.montoMin.isNotBlank() || filtrosActivos.montoMax.isNotBlank()

    Column(
        modifier.fillMaxSize().background(FondoNeutro).padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        val avisosPendientes = viewModel.notificaciones.count { it.estado.equals("PENDIENTE", ignoreCase = true) }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Surface(shape = CircleShape, color = RojoPulgaTecSuave) {
                IconButton(onClick = onVolver) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Volver", tint = RojoPulgaTecOscuro) }
            }
            Column(Modifier.weight(1f)) {
                Text("Mis pedidos", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold,
                    color = RojoPulgaTecOscuro)
                Text("Tus compras en un solo lugar", style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            IconButton(
                onClick = viewModel::cargar,
                enabled = !viewModel.cargando
            ) {
                Icon(Icons.Default.Refresh, contentDescription = "Actualizar pedidos", tint = RojoPulgaTecOscuro)
            }
            Box {
                Surface(shape = CircleShape, color = if (filtrosExpandidos) RojoPulgaTecSuave else MaterialTheme.colorScheme.surface) {
                    IconButton(onClick = { filtrosExpandidos = true }) {
                        Icon(Icons.Default.FilterList, contentDescription = "Filtros por fecha y monto",
                            tint = if (filtrosExpandidos) RojoPulgaTec else RojoPulgaTecOscuro)
                    }
                }
                DropdownMenu(
                    expanded = filtrosExpandidos,
                    onDismissRequest = { filtrosExpandidos = false },
                    modifier = Modifier.widthIn(min = 260.dp, max = 310.dp).heightIn(max = 440.dp)
                ) {
                    Column(
                        Modifier.widthIn(min = 260.dp, max = 310.dp).verticalScroll(rememberScrollState()).padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("Filtrar por fecha y monto", style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold, color = RojoPulgaTecOscuro)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = viewModel.filtroDesde,
                                onValueChange = { viewModel.filtroDesde = it.take(10) },
                                label = { Text("Desde") }, singleLine = true,
                                modifier = Modifier.weight(1f).onFocusChanged { if (it.isFocused) teclado?.show() },
                                shape = RoundedCornerShape(8.dp),
                                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = RojoPulgaTec,
                                    focusedLabelColor = RojoPulgaTec, cursorColor = RojoPulgaTec)
                            )
                            OutlinedTextField(
                                value = viewModel.filtroHasta,
                                onValueChange = { viewModel.filtroHasta = it.take(10) },
                                label = { Text("Hasta") }, singleLine = true,
                                modifier = Modifier.weight(1f).onFocusChanged { if (it.isFocused) teclado?.show() },
                                shape = RoundedCornerShape(8.dp),
                                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = RojoPulgaTec,
                                    focusedLabelColor = RojoPulgaTec, cursorColor = RojoPulgaTec)
                            )
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = viewModel.filtroMontoMin,
                                onValueChange = { viewModel.filtroMontoMin = it },
                                label = { Text("Mín S/") }, singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.weight(1f).onFocusChanged { if (it.isFocused) teclado?.show() },
                                shape = RoundedCornerShape(8.dp),
                                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = RojoPulgaTec,
                                    focusedLabelColor = RojoPulgaTec, cursorColor = RojoPulgaTec)
                            )
                            OutlinedTextField(
                                value = viewModel.filtroMontoMax,
                                onValueChange = { viewModel.filtroMontoMax = it },
                                label = { Text("Máx S/") }, singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.weight(1f).onFocusChanged { if (it.isFocused) teclado?.show() },
                                shape = RoundedCornerShape(8.dp),
                                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = RojoPulgaTec,
                                    focusedLabelColor = RojoPulgaTec, cursorColor = RojoPulgaTec)
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Button(
                                onClick = {
                                    viewModel.aplicarFiltros()
                                    if (viewModel.errorFiltro == null) {
                                        teclado?.hide()
                                        filtrosExpandidos = false
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = RojoPulgaTec, contentColor = com.ejemplo.publicarproducto.view.theme.GrafitoPulgaTec),
                                shape = RoundedCornerShape(8.dp)
                            ) { Text("Aplicar") }
                            TextButton(onClick = {
                                viewModel.limpiarFiltros()
                                filtrosExpandidos = false
                            }, colors = ButtonDefaults.textButtonColors(contentColor = com.ejemplo.publicarproducto.view.theme.TurquesaTexto)) { Text("Limpiar") }
                        }
                        viewModel.errorFiltro?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                    }
                }
            }
            BadgedBox(badge = { if (avisosPendientes > 0) Badge { Text(avisosPendientes.coerceAtMost(99).toString()) } }) {
                IconButton(onClick = onAbrirNotificaciones) {
                    Icon(Icons.Default.Notifications, contentDescription = "Notificaciones", tint = RojoPulgaTecOscuro)
                }
            }
        }

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Historial de compras", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold,
                color = RojoPulgaTecOscuro)
            Text(if (viewModel.cargando) "—" else pedidosFiltrados.size.toString(),
                style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = com.ejemplo.publicarproducto.view.theme.TurquesaTexto)
        }
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(estados, key = { if (it.first.isBlank()) "TODOS" else it.first }) { (estado, etiqueta) ->
                FilterChip(
                    selected = filtrosActivos.estado.equals(estado, ignoreCase = true),
                    onClick = { viewModel.filtrarEstadoRapido(estado) },
                    label = { Text("$etiqueta · ${conteos[estado] ?: 0}") },
                    shape = MaterialTheme.shapes.medium,
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = RojoPulgaTecSuave,
                        selectedLabelColor = com.ejemplo.publicarproducto.view.theme.GrafitoPulgaTec
                    )
                )
            }
        }
        if (filtrosRangoActivos) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Filtros de fecha o monto aplicados", Modifier.weight(1f), style = MaterialTheme.typography.bodySmall,
                    color = RojoPulgaTecOscuro)
                TextButton(onClick = viewModel::limpiarFiltros,
                    colors = ButtonDefaults.textButtonColors(contentColor = com.ejemplo.publicarproducto.view.theme.TurquesaTexto)) { Text("Limpiar") }
            }
        }

        PullToRefreshBox(
            isRefreshing = viewModel.cargando,
            onRefresh = viewModel::cargar,
            modifier = Modifier.weight(1f).fillMaxWidth()
        ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 80.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item(key = "pedidos-offline") {
                IndicadorOffline(
                    sinConexion = viewModel.sinConexion,
                    pendientes = viewModel.pendientesSincronizacion,
                    aviso = viewModel.avisoSincronizacion,
                    rechazo = viewModel.rechazoSincronizacion
                )
            }
            viewModel.mensaje?.let { mensaje ->
                item(key = "pedidos-mensaje") {
                    Card(shape = MaterialTheme.shapes.medium, colors = CardDefaults.cardColors(containerColor = RojoPulgaTecSuave)) {
                        Text(mensaje, Modifier.fillMaxWidth().padding(12.dp), color = RojoPulgaTecOscuro)
                    }
                }
            }
            when {
                viewModel.cargando && viewModel.pedidos.isEmpty() -> item(key = "pedidos-cargando") {
                    Column(Modifier.fillMaxWidth().padding(vertical = 20.dp), horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        CircularProgressIndicator(color = com.ejemplo.publicarproducto.view.theme.TurquesaTexto)
                        Text("Cargando tus pedidos…", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                viewModel.error != null && viewModel.pedidos.isEmpty() -> item(key = "pedidos-error") {
                    Card(shape = MaterialTheme.shapes.medium, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)) {
                        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(viewModel.error.orEmpty(), color = MaterialTheme.colorScheme.error)
                            Button(onClick = viewModel::cargar, modifier = Modifier.fillMaxWidth(),
                                colors = ButtonDefaults.buttonColors(containerColor = RojoPulgaTec, contentColor = com.ejemplo.publicarproducto.view.theme.GrafitoPulgaTec)) { Text("Reintentar") }
                        }
                    }
                }
                viewModel.pedidos.isEmpty() -> item(key = "pedidos-vacio") {
                    Column(Modifier.fillMaxWidth().padding(vertical = 24.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Aún no tienes compras", style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold, color = RojoPulgaTecOscuro)
                        Text("Cuando realices un pedido, aparecerá aquí.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                pedidosFiltrados.isEmpty() -> item(key = "pedidos-sin-resultados") {
                    Text("No hay compras que coincidan con los filtros.", Modifier.fillMaxWidth().padding(vertical = 16.dp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                else -> items(pedidosFiltrados, key = { "pedido-${it.idPedido ?: it.hashCode()}" }) { pedido ->
                    PedidoCard(pedido, viewModel, onVerDetalle)
                }
            }
        }
        }
    }
}
@Composable
private fun PedidoCard(
    pedido: com.ejemplo.publicarproducto.model.PedidoResponse,
    viewModel: MisPedidosViewModel,
    onVerDetalle: (Long) -> Unit
) {
    var confirmandoCancelacion by remember(pedido.idPedido) { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Pedido", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold,
                    color = RojoPulgaTecOscuro)
                Text(fechaHoraPedidoVisible(pedido.fecha), style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            EstadoPedidoBadge(pedido.estado, shape = MaterialTheme.shapes.small)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(if (pedido.estado == "CANCELADO") "Importe del pedido" else "Total", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("S/ " + (pedido.total?.setScale(2)?.toPlainString() ?: "0.00"),
                style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = com.ejemplo.publicarproducto.view.theme.TurquesaTexto)
        }
        val detalles = pedido.detalles.orEmpty()
        if (detalles.isEmpty()) {
            Text("Productos del pedido", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                detalles.forEach { detalle ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(detalle.nombreProducto?.takeIf(String::isNotBlank) ?: "Producto",
                            modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface)
                        Text("x " + (detalle.cantidad ?: 0), modifier = Modifier.padding(start = 8.dp),
                            style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium, color = com.ejemplo.publicarproducto.view.theme.TurquesaTexto)
                    }
                }
            }
        }
        ExperienciaPedidoSection(pedido, viewModel)
        Row(Modifier.fillMaxWidth()) {
            Button(onClick = { pedido.idPedido?.let(onVerDetalle) }, modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium, colors = ButtonDefaults.buttonColors(containerColor = RojoPulgaTecSuave, contentColor = RojoPulgaTecOscuro)) {
                Text("Ver pedido")
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            TextButton(enabled = viewModel.actualizandoEstadoId == null, onClick = { pedido.idPedido?.let(viewModel::actualizarEstado) }) {
                Text(if (viewModel.actualizandoEstadoId == pedido.idPedido) "Actualizando..." else "Actualizar estado",
                    color = RojoPulgaTecOscuro)
            }
            if (pedido.estado == "REGISTRADO") TextButton(
                onClick = { confirmandoCancelacion = true }, enabled = viewModel.cancelandoId == null,
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
            ) { Text("Cancelar") }
        }
        if (pedido.estado == "REGISTRADO" && confirmandoCancelacion) {
            AlertDialog(
                onDismissRequest = { confirmandoCancelacion = false },
                title = { Text("Cancelar pedido") },
                text = { Text("Seguro que quieres cancelar esta compra? Esta accion no se puede deshacer.") },
                confirmButton = {
                    TextButton(onClick = {
                        confirmandoCancelacion = false
                        pedido.idPedido?.let(viewModel::cancelarPedido)
                    }, colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)) { Text("Si, cancelar") }
                },
                dismissButton = { TextButton(onClick = { confirmandoCancelacion = false }) { Text("No, volver") } }
            )
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
    }
}
