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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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

/**
 * HU 48 - Pedidos recibidos con solo los productos del vendedor.
 * HU 49 - Selector de estado y acción Guardar sobre cada pedido.
 */
@Composable
fun PedidosRecibidosScreen(
    modifier: Modifier = Modifier,
    viewModel: PedidosRecibidosViewModel = viewModel()
) {
    // R6 - Antes esta pantalla repetía cada 15 s una llamada a
    // `cargarNotificaciones()`, que ya era un no-op: los avisos se observan
    // de forma reactiva desde la copia local de Room (`observarAvisos`), así
    // que el bucle solo consumía recursos sin aportar nada. Se elimina y el
    // aviso sigue llegando solo cuando cambia la copia local.
    LaunchedEffect(Unit) {
        if (viewModel.pedidos.isEmpty() && !viewModel.cargando) viewModel.cargar()
    }
    var mostrarFiltros by rememberSaveable { mutableStateOf(false) }
    var mostrarAvisos by rememberSaveable { mutableStateOf(false) }
    val resultados = viewModel.pedidosFiltrados
    val activos = viewModel.filtrosAplicados
    val resumen = listOfNotNull(
        activos.estado.takeIf { it.isNotBlank() }?.let(::estadoPedidoVisible),
        activos.desde.takeIf { it.isNotBlank() }?.let { "Desde $it" },
        activos.hasta.takeIf { it.isNotBlank() }?.let { "Hasta $it" },
        activos.productoId.takeIf { it.isNotBlank() }?.let { id ->
            viewModel.pedidos.asSequence().flatMap { it.productos.asSequence() }
                .firstOrNull { it.idProducto?.toString() == id }?.nombreProducto ?: "Producto #$id"
        }
    )
    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Pedidos recibidos", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                if (!viewModel.cargando && viewModel.error == null) Text(if (resultados.size == 1) "1 pedido" else "${resultados.size} pedidos", style = MaterialTheme.typography.bodySmall)
            }
            OutlinedButton(onClick = { mostrarFiltros = !mostrarFiltros }) { Text(if (mostrarFiltros) "Ocultar filtros" else "Filtrar") }
        }
        if (resumen.isNotEmpty()) Row(verticalAlignment = Alignment.CenterVertically) {
            Text(resumen.joinToString(" · "), modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
            TextButton(onClick = viewModel::limpiarFiltros) { Text("Limpiar") }
        }
        // Mejora técnica Offline First: modo sin conexión, pendientes y avisos.
        IndicadorOffline(
            sinConexion = viewModel.sinConexion,
            pendientes = viewModel.pendientesSincronizacion,
            aviso = viewModel.avisoSincronizacion,
            rechazo = viewModel.rechazoSincronizacion
        )
        val avisos = viewModel.notificaciones.filter { it.tipo == "NUEVA_COMPRA" }
        if (avisos.isNotEmpty()) TextButton(onClick = { mostrarAvisos = !mostrarAvisos }) {
            Text(if (mostrarAvisos) "Ocultar avisos" else "Avisos de compra (${avisos.size})")
        }
        if (mostrarAvisos) avisos.forEach { aviso ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(resumenNotificacionVisible(aviso), fontWeight = FontWeight.SemiBold)
                    Text(fechaHoraPedidoVisible(aviso.fecha))
                    aviso.idPedido?.let { id ->
                        TextButton(onClick = { viewModel.enfocarPedido(id); mostrarAvisos = false }) { Text("Ver pedido recibido") }
                    }
                }
            }
        }
        if (mostrarFiltros) {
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
        viewModel.mensaje?.let { Text(it, color = MaterialTheme.colorScheme.primary) }
        when {
            viewModel.cargando -> CircularProgressIndicator(modifier = Modifier.align(Alignment.CenterHorizontally))
            viewModel.error != null -> {
                Text(viewModel.error.orEmpty(), color = MaterialTheme.colorScheme.error)
                Button(onClick = viewModel::cargar, modifier = Modifier.fillMaxWidth()) { Text("Reintentar") }
            }
            viewModel.pedidos.isEmpty() -> Text("Aún no tienes pedidos que incluyan tus productos.")
            resultados.isEmpty() -> Text("No hay pedidos que coincidan con los filtros.")
            else -> resultados.sortedByDescending { it.idPedido == viewModel.pedidoEnfocadoId }
                .forEach { pedido -> androidx.compose.runtime.key(pedido.idPedido) { PedidoRecibidoCard(pedido, viewModel) } }
        }
    }
}

@Composable
private fun PedidoRecibidoCard(pedido: PedidoVendedorResponse, viewModel: PedidosRecibidosViewModel) {
    var menuAbierto by remember(pedido.idPedido) { mutableStateOf(false) }
    var seleccionado by remember(pedido.idPedido) { mutableStateOf("") }
    val permitidos = pedido.estadosPermitidos.orEmpty()
    var detalle by rememberSaveable(pedido.idPedido) { mutableStateOf(false) }

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("N.º de compra: ${pedido.idPedido}", fontWeight = FontWeight.Bold)
            CoordinarEntrega(pedido.idPedido, vendedor = true)
            Text("Fecha: ${fechaHoraPedidoVisible(pedido.fecha)}")
            Text("Estado: ${estadoPedidoVisible(pedido.estado)}")
            // Mejora técnica Offline First: el estado propuesto por el usuario
            // se muestra como pendiente hasta que el servidor lo confirme.
            viewModel.estadosPendientes[pedido.idPedido]?.let { pendiente ->
                Text(
                    "Estado pendiente de sincronizar: ${estadoPedidoVisible(pendiente)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Text("Total de tus productos: S/ ${pedido.total.setScale(2).toPlainString()}", fontWeight = FontWeight.SemiBold)
            TextButton(onClick = { detalle = !detalle }) { Text(if (detalle) "Ocultar detalle" else "Ver detalle") }
            if (detalle) {
            Text("Última actualización: ${fechaHoraPedidoVisible(pedido.fechaActualizacion ?: pedido.fecha)}")
            pedido.productos.forEach { producto ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("${producto.nombreProducto.orEmpty()} × ${producto.cantidad ?: 0}")
                    Text("S/ ${producto.subtotal?.setScale(2)?.toPlainString() ?: "0.00"}")
                }
            }
            }

            if (permitidos.isNotEmpty()) {
                Box {
                    OutlinedButton(
                        onClick = { menuAbierto = true },
                        enabled = viewModel.guardandoId == null
                    ) {
                        Text(if (seleccionado !in permitidos) "Cambiar estado" else estadoPedidoVisible(seleccionado))
                    }
                    DropdownMenu(expanded = menuAbierto, onDismissRequest = { menuAbierto = false }) {
                        permitidos.forEach { estado ->
                            DropdownMenuItem(
                                text = { Text(estadoPedidoVisible(estado)) },
                                onClick = {
                                    seleccionado = estado
                                    menuAbierto = false
                                }
                            )
                        }
                    }
                }
                if (seleccionado in permitidos) Button(
                    onClick = { viewModel.actualizarEstado(pedido.idPedido, seleccionado) },
                    enabled = seleccionado.isNotBlank() && viewModel.guardandoId == null,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (viewModel.guardandoId == pedido.idPedido) "Guardando..." else "Guardar estado")
                }
            } else {
                Text("Este pedido ya no admite cambios de estado.")
            }
        }
    }
}
