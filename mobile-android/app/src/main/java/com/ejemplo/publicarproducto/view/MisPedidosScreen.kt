package com.ejemplo.publicarproducto.view

import com.ejemplo.publicarproducto.domain.*
import com.ejemplo.publicarproducto.view.components.*
import com.ejemplo.publicarproducto.viewmodel.*
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
fun MisPedidosScreen(
    onVolver: () -> Unit,
    onVerDetalle: (Long) -> Unit = {},
    modifier: Modifier = Modifier,
    viewModel: MisPedidosViewModel = viewModel()
) {
    // R6 - Antes esta pantalla repetía cada 15 s una llamada a
    // `cargarNotificaciones()`, que ya era un no-op: los avisos se observan
    // de forma reactiva desde la copia local de Room (`observarAvisos`), así
    // que el bucle solo consumía recursos sin aportar nada. Se elimina y el
    // aviso sigue llegando solo cuando cambia la copia local.
    LaunchedEffect(Unit) {
        if (viewModel.pedidos.isEmpty() && !viewModel.cargando) viewModel.cargar()
    }
    var filtrosExpandidos by rememberSaveable { mutableStateOf(false) }
    var mostrarAvisos by rememberSaveable { mutableStateOf(false) }
    val pedidosFiltrados = viewModel.pedidosFiltrados
    val filtrosActivos = viewModel.filtrosAplicados
    Column(modifier.fillMaxSize().background(FondoNeutro).verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Surface(shape = CircleShape, color = RojoPulgaTecSuave) {
                IconButton(onClick = onVolver) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Volver", tint = RojoPulgaTecOscuro) }
            }
            Column(Modifier.weight(1f)) {
                Text("Mis pedidos", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold,
                    color = RojoPulgaTecOscuro)
                Text("Tus compras en un solo lugar", style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Card(shape = MaterialTheme.shapes.large, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
            modifier = Modifier.fillMaxWidth()) {
            Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.primaryContainer, modifier = Modifier.size(44.dp)) {
                    androidx.compose.foundation.layout.Box(contentAlignment = Alignment.Center) {
                        Text("P", color = MaterialTheme.colorScheme.onSecondaryContainer, fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleLarge)
                    }
                }
                Column(Modifier.weight(1f)) {
                    Text("Historial de compras", style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSecondaryContainer)
                    Text("Consulta estados y productos de cada pedido", style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.78f))
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(if (viewModel.cargando) "—" else pedidosFiltrados.size.toString(),
                        style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer)
                    Text(if (pedidosFiltrados.size == 1) "compra" else "compras", style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.75f))
                }
            }
        }
        CoordinacionesEntregaSection(onAbrirPedido = onVerDetalle)
        // Mejora técnica Offline First: modo sin conexión, pendientes y avisos.
        IndicadorOffline(
            sinConexion = viewModel.sinConexion,
            pendientes = viewModel.pendientesSincronizacion,
            aviso = viewModel.avisoSincronizacion,
            rechazo = viewModel.rechazoSincronizacion
        )
        val avisos = viewModel.notificaciones.filter { it.tipo == "CAMBIO_ESTADO_PEDIDO" }
        if (avisos.isNotEmpty()) OutlinedButton(onClick = { mostrarAvisos = !mostrarAvisos }, modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.medium, border = BorderStroke(1.dp, RojoPulgaTec),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = RojoPulgaTecOscuro)) {
            Text(if (mostrarAvisos) "Ocultar avisos" else "Avisos de mis pedidos (${avisos.size})")
        }
        if (mostrarAvisos && avisos.isNotEmpty()) Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                avisos.forEachIndexed { indice, aviso ->
                    if (indice > 0) HorizontalDivider()
                    Text(resumenNotificacionVisible(aviso), fontWeight = FontWeight.SemiBold)
                    Text(fechaHoraPedidoVisible(aviso.fecha), style = MaterialTheme.typography.bodySmall)
                    aviso.idPedido?.let { id -> TextButton(onClick = { onVerDetalle(id) }) { Text("Ver pedido") } }
                }
            }
        }
        OutlinedButton(onClick = { filtrosExpandidos = !filtrosExpandidos }, modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.medium, border = BorderStroke(1.dp, RojoPulgaTec),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = RojoPulgaTecOscuro)) {
            Text(if (filtrosExpandidos) "Ocultar filtros" else "Filtrar mis pedidos")
        }
        if (filtrosActivos.estado.isNotBlank() || filtrosActivos.desde.isNotBlank() || filtrosActivos.hasta.isNotBlank() ||
            filtrosActivos.montoMin.isNotBlank() || filtrosActivos.montoMax.isNotBlank()) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Filtros aplicados", Modifier.weight(1f), style = MaterialTheme.typography.bodySmall,
                    color = RojoPulgaTecOscuro)
                TextButton(onClick = viewModel::limpiarFiltros,
                    colors = ButtonDefaults.textButtonColors(contentColor = RojoPulgaTec)) { Text("Limpiar") }
            }
        }
        if (filtrosExpandidos) {
            Card(Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Buscar compras", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold,
                    color = RojoPulgaTecOscuro)
                SelectorFiltro("Estado: todos", viewModel.filtroEstado, listOf(
                    "" to "Todos", "REGISTRADO" to "Registrado", "EN_PROCESO" to "En proceso",
                    "ENTREGADO" to "Entregado", "CANCELADO" to "Cancelado"
                )) { viewModel.filtroEstado = it }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = viewModel.filtroDesde,
                        onValueChange = { viewModel.filtroDesde = it.take(10) },
                        label = { Text("Desde") },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = RojoPulgaTec, focusedLabelColor = RojoPulgaTec, cursorColor = RojoPulgaTec)
                    )
                    OutlinedTextField(
                        value = viewModel.filtroHasta,
                        onValueChange = { viewModel.filtroHasta = it.take(10) },
                        label = { Text("Hasta") },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = RojoPulgaTec, focusedLabelColor = RojoPulgaTec, cursorColor = RojoPulgaTec)
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = viewModel.filtroMontoMin,
                        onValueChange = { viewModel.filtroMontoMin = it },
                        label = { Text("Mín S/") },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = RojoPulgaTec, focusedLabelColor = RojoPulgaTec, cursorColor = RojoPulgaTec)
                    )
                    OutlinedTextField(
                        value = viewModel.filtroMontoMax,
                        onValueChange = { viewModel.filtroMontoMax = it },
                        label = { Text("Máx S/") },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = RojoPulgaTec, focusedLabelColor = RojoPulgaTec, cursorColor = RojoPulgaTec)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Button(onClick = { viewModel.aplicarFiltros(); if (viewModel.errorFiltro == null) filtrosExpandidos = false },
                        colors = ButtonDefaults.buttonColors(containerColor = RojoPulgaTec), shape = RoundedCornerShape(16.dp)) { Text("Aplicar") }
                    TextButton(onClick = viewModel::limpiarFiltros) { Text("Limpiar") }
                }
                viewModel.errorFiltro?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
            }
        }
        // Los filtros se aplican en el ViewModel con FiltrosPedidos.
        viewModel.mensaje?.let {
            Card(shape = MaterialTheme.shapes.medium, colors = CardDefaults.cardColors(containerColor = RojoPulgaTecSuave)) {
                Text(it, Modifier.fillMaxWidth().padding(14.dp), color = RojoPulgaTecOscuro)
            }
        }
        when {
            viewModel.cargando -> Column(Modifier.fillMaxWidth().padding(vertical = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                CircularProgressIndicator(color = RojoPulgaTec)
                Text("Cargando tus pedidos…", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            viewModel.error != null -> {
                Card(shape = MaterialTheme.shapes.medium, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)) {
                    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(viewModel.error.orEmpty(), color = MaterialTheme.colorScheme.error)
                        Button(onClick = viewModel::cargar, modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = RojoPulgaTec)) { Text("Reintentar") }
                    }
                }
            }
            viewModel.pedidos.isEmpty() -> Card(shape = MaterialTheme.shapes.large) {
                Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Aún no tienes compras", style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold, color = RojoPulgaTecOscuro)
                    Text("Cuando realices un pedido, podrás seguirlo desde aquí.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            pedidosFiltrados.isEmpty() -> Card(shape = MaterialTheme.shapes.large) {
                Text("No hay compras que coincidan con los filtros.", Modifier.fillMaxWidth().padding(20.dp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            else -> pedidosFiltrados.sortedWith(compareByDescending<PedidoResponse> { it.fecha.orEmpty() }
                .thenByDescending { it.idPedido ?: 0L })
                .forEach { pedido -> androidx.compose.runtime.key(pedido.idPedido) { PedidoCard(pedido, viewModel, onVerDetalle) } }
        }
    }
}

@Composable
private fun PedidoCard(
    pedido: com.ejemplo.publicarproducto.model.PedidoResponse,
    viewModel: MisPedidosViewModel,
    onVerDetalle: (Long) -> Unit
) {
    var detalleVisible by rememberSaveable(pedido.idPedido) { mutableStateOf(false) }
    var confirmandoCancelacion by remember(pedido.idPedido) { mutableStateOf(false) }
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(1.dp, RojoPulgaTecSuave),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Surface(color = RojoPulgaTecSuave, shape = MaterialTheme.shapes.medium, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically) {
                        Text("Compra", style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold, color = RojoPulgaTecOscuro)
                        EstadoPedidoBadge(pedido.estado)
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically) {
                        Text(fechaHoraPedidoVisible(pedido.fecha), style = MaterialTheme.typography.bodySmall,
                            color = RojoPulgaTecOscuro.copy(alpha = 0.72f))
                        Text("S/ ${pedido.total?.setScale(2)?.toPlainString() ?: "0.00"}",
                            style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = RojoPulgaTec)
                    }
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { pedido.idPedido?.let(onVerDetalle) }, modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(16.dp), colors = ButtonDefaults.buttonColors(containerColor = RojoPulgaTec)) {
                    Text("Ver pedido")
                }
                OutlinedButton(onClick = { detalleVisible = !detalleVisible }, modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, RojoPulgaTec),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = RojoPulgaTecOscuro)) {
                    Text(if (detalleVisible) "Ocultar productos" else "Ver productos")
                }
            }
            if (detalleVisible) {
                HorizontalDivider()
                Text("Productos", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = RojoPulgaTecOscuro)
                pedido.detalles.orEmpty().forEach { detalle ->
                    Surface(Modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(14.dp)) {
                        Row(Modifier.padding(horizontal = 12.dp, vertical = 10.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(detalle.nombreProducto.orEmpty(), modifier = Modifier.weight(1f), color = RojoPulgaTecOscuro)
                            Text("× ${detalle.cantidad ?: 0}", fontWeight = FontWeight.Bold, color = RojoPulgaTec)
                        }
                    }
                }
                pedido.resenas.orEmpty().forEach { resena -> ResenaEditable(pedido.idPedido ?: return@forEach, resena, viewModel) }
                Text("Actualizado: ${fechaHoraPedidoVisible(pedido.fechaActualizacion ?: pedido.fecha)}",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                TextButton(enabled = viewModel.actualizandoEstadoId == null,
                    onClick = { pedido.idPedido?.let(viewModel::actualizarEstado) }) {
                    Text(if (viewModel.actualizandoEstadoId == pedido.idPedido) "Actualizando..." else "Actualizar estado",
                        color = RojoPulgaTecOscuro)
                }
                if (pedido.estado == "REGISTRADO") TextButton(
                    onClick = { confirmandoCancelacion = true },
                    enabled = viewModel.cancelandoId == null,
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) { Text("Cancelar") }
            }
            if (pedido.estado == "REGISTRADO") {
                if (confirmandoCancelacion) {
                    AlertDialog(
                        onDismissRequest = { confirmandoCancelacion = false },
                        title = { Text("Cancelar pedido") },
                        text = { Text("¿Seguro que quieres cancelar esta compra? Esta acción no se puede deshacer.") },
                        confirmButton = {
                            TextButton(onClick = {
                                confirmandoCancelacion = false
                                pedido.idPedido?.let(viewModel::cancelarPedido)
                            }, colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)) { Text("Sí, cancelar") }
                        },
                        dismissButton = {
                            TextButton(onClick = { confirmandoCancelacion = false }) { Text("No, volver") }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun ResenaEditable(
    idPedido: Long,
    resena: com.ejemplo.publicarproducto.model.ResenaResponse,
    viewModel: MisPedidosViewModel
) {
    var editando by remember(resena.id, resena.fechaModificacion) { mutableStateOf(false) }
    var texto by remember(resena.id, resena.fechaModificacion) { mutableStateOf(resena.texto.orEmpty()) }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("Reseña ${resena.destino?.lowercase() ?: ""}", fontWeight = FontWeight.SemiBold, color = RojoPulgaTecOscuro)
        if (editando) {
            OutlinedTextField(value = texto, onValueChange = { if (it.length <= 1000) texto = it },
                supportingText = { Text("${texto.length} / 1000") }, enabled = !viewModel.guardando,
                modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = RojoPulgaTec, focusedLabelColor = RojoPulgaTec, cursorColor = RojoPulgaTec))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(enabled = texto.trim().isNotEmpty() && !viewModel.guardando,
                    onClick = { viewModel.editarResena(idPedido, resena.id ?: return@Button, texto); editando = false },
                    colors = ButtonDefaults.buttonColors(containerColor = RojoPulgaTec), shape = RoundedCornerShape(14.dp)) { Text("Guardar") }
                TextButton(onClick = { editando = false }, colors = ButtonDefaults.textButtonColors(contentColor = RojoPulgaTecOscuro)) { Text("Cancelar") }
            }
        } else {
            Text(resena.texto.orEmpty(), color = MaterialTheme.colorScheme.onSurface)
            TextButton(onClick = { editando = true }, colors = ButtonDefaults.textButtonColors(contentColor = RojoPulgaTec)) { Text("Editar reseña") }
        }
    }
}
