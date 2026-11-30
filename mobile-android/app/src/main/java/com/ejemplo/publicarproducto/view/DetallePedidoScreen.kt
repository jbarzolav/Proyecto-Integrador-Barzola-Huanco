package com.ejemplo.publicarproducto.view

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.draw.clip
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.ejemplo.publicarproducto.model.remote.ConfiguracionServidor
import com.ejemplo.publicarproducto.model.DetallePedidoResponse
import com.ejemplo.publicarproducto.model.PedidoDetalleResponse
import com.ejemplo.publicarproducto.model.remote.PagoGrupo
import com.ejemplo.publicarproducto.view.components.IndicadorOffline
import com.ejemplo.publicarproducto.view.components.fechaHoraPedidoVisible
import com.ejemplo.publicarproducto.view.components.estadoPedidoVisible
import com.ejemplo.publicarproducto.viewmodel.DetallePedidoViewModel
import com.ejemplo.publicarproducto.viewmodel.MisPedidosViewModel
import com.ejemplo.publicarproducto.view.theme.AzulNocheTecsup
import com.ejemplo.publicarproducto.view.theme.TurquesaTecsup
import com.ejemplo.publicarproducto.view.theme.FondoNeutro
import kotlinx.coroutines.delay
import java.math.BigDecimal
import java.math.RoundingMode

/** Detalle de compra para clientes, con estado, productos y total en ese orden. */
@Composable
fun DetallePedidoScreen(
    idPedido: Long,
    onVolver: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: DetallePedidoViewModel = viewModel(),
    comprasViewModel: MisPedidosViewModel = viewModel(),
    abrirChatCoordinacion: Boolean = false,
    onChatCoordinacionAbierto: () -> Unit = {}
) {
    var pagoCompra by remember(idPedido) { mutableStateOf<PagoGrupo?>(null) }
    LaunchedEffect(idPedido) { viewModel.cargar(idPedido) }
    LaunchedEffect(idPedido) {
        while (true) {
            delay(10_000)
            viewModel.cargar(idPedido)
        }
    }
    LaunchedEffect(idPedido) {
        if (comprasViewModel.pedidos.none { it.idPedido == idPedido } && !comprasViewModel.cargando) {
            comprasViewModel.cargar()
        }
    }
    LaunchedEffect(viewModel.pedido?.detalles) {
        viewModel.pedido?.detalles.orEmpty().forEach { viewModel.cargarImagenProducto(it.idProducto) }
    }

    Column(
        modifier = modifier.fillMaxSize().background(FondoNeutro)
            .verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(0.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            IconButton(onClick = onVolver) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver a pedidos")
            }
            Column {
                Text("Tu compra", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Text("Detalle y seguimiento", style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        IndicadorOffline(
            sinConexion = viewModel.sinConexion,
            pendientes = viewModel.pendientesSincronizacion,
            aviso = viewModel.avisoSincronizacion,
            rechazo = viewModel.rechazoSincronizacion
        )

        when {
            viewModel.cargando && viewModel.pedido == null ->
                CircularProgressIndicator(modifier = Modifier.align(Alignment.CenterHorizontally))

            viewModel.error != null && viewModel.pedido == null -> {
                Text(viewModel.error.orEmpty(), color = MaterialTheme.colorScheme.error)
                Button(onClick = { viewModel.cargar(idPedido) }, modifier = Modifier.fillMaxWidth()) {
                    Text("Intentar de nuevo")
                }
            }

            viewModel.pedido == null -> Text("No encontramos los datos de esta compra.")

            else -> {
                val pedido = viewModel.pedido!!
                ResumenEstadoCompra(pedido)
                ProductosDeCompra(pedido, viewModel.imagenesProductos)
                comprasViewModel.pedidos.firstOrNull { it.idPedido == idPedido }?.let { pedidoConExperiencia ->
                    ExperienciaPedidoSection(
                        pedidoConExperiencia,
                        comprasViewModel,
                        soloLectura = pedido.estado != "ENTREGADO"
                    )
                }

                // Pago y coordinación están separados del comprobante de productos.
                CoordinarEntrega(
                    idPedido,
                    vendedor = false,
                    abrirChatInicial = abrirChatCoordinacion,
                    onChatInicialAbierto = onChatCoordinacionAbierto,
                    estadoPedido = pedido.estado,
                    onPagoActualizado = { pagoCompra = it }
                )

                viewModel.mensajeCancelacion?.let { mensaje ->
                    Text(
                        mensaje,
                        color = if (viewModel.errorCancelacion) MaterialTheme.colorScheme.error
                        else MaterialTheme.colorScheme.primary,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }

                val efectivoAceptadoSinCobrar = pedido.estado == "EN_PROCESO"
                    && pagoCompra?.metodoPago == "EFECTIVO"
                    && pagoCompra?.estadoPago == "PENDIENTE_EFECTIVO"
                if (pedido.estado == "REGISTRADO" || efectivoAceptadoSinCobrar) {
                    var confirmandoCancelacion by remember(pedido.idPedido) { mutableStateOf(false) }
                    TextButton(
                        onClick = { confirmandoCancelacion = true },
                        enabled = !viewModel.cancelando,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(if (viewModel.cancelando) "Cancelando compra…" else "Cancelar compra",
                            color = MaterialTheme.colorScheme.error)
                    }
                    if (confirmandoCancelacion) {
                        AlertDialog(
                            onDismissRequest = { confirmandoCancelacion = false },
                            title = { Text("¿Cancelar esta compra?") },
                            text = {
                                Text(if (efectivoAceptadoSinCobrar)
                                    "El vendedor aceptó el pedido, pero aún no confirmó el cobro en efectivo. Si cancelas, se detendrá la coordinación."
                                else "Esta compra se cancelará y no podrás deshacerlo.")
                            },
                            confirmButton = {
                                TextButton(onClick = {
                                    confirmandoCancelacion = false
                                    viewModel.cancelarPedido()
                                }) { Text("Sí, cancelar") }
                            },
                            dismissButton = {
                                TextButton(onClick = { confirmandoCancelacion = false }) { Text("Conservar compra") }
                            }
                        )
                    }
                }
                Spacer(Modifier.size(6.dp))
            }
        }
    }
}

@Composable
private fun ResumenEstadoCompra(pedido: PedidoDetalleResponse) {
    val (titulo, mensaje) = when (pedido.estado) {
        "EN_PROCESO" -> "En preparación" to "El vendedor está preparando tu compra."
        "ENTREGADO" -> "Compra entregada" to "Esta compra figura como entregada."
        "CANCELADO" -> "Compra cancelada" to null
        else -> "Pedido recibido" to "Tu compra se registró correctamente."
    }

    Column(Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 18.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Realizada ${fechaHoraPedidoVisible(pedido.fecha)}", style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (pedido.estado != "CANCELADO") {
                Text(
                    estadoPedidoVisible(pedido.estado),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Text(titulo, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold,
            color = AzulNocheTecsup)
        mensaje?.let {
            Text(it, style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        HorizontalDivider(Modifier.padding(top = 10.dp), color = MaterialTheme.colorScheme.outlineVariant)
    }
}

@Composable
private fun ProductosDeCompra(pedido: PedidoDetalleResponse, imagenesProductos: Map<Long, String>) {
    val productos = pedido.detalles.orEmpty()
    Column(Modifier.fillMaxWidth().padding(vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(if (pedido.estado == "CANCELADO") "Productos del pedido" else "Lo que compraste",
                        style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                    Text(
                        if (productos.size == 1) "1 producto" else "${productos.size} productos",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (productos.isEmpty()) {
                Text("No hay productos en el detalle de esta compra.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                productos.forEachIndexed { indice, producto ->
                    ProductoComprado(producto, producto.idProducto?.let(imagenesProductos::get))
                    if (indice < productos.lastIndex) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        if (pedido.estado == "CANCELADO") "Importe del pedido" else "Total de la compra",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Text(
                    formatoSoles(pedido.total),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = AzulNocheTecsup
                )
            }
    }
}

@Composable
private fun ProductoComprado(producto: DetallePedidoResponse, imagenUrl: String?) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(shape = RoundedCornerShape(8.dp), color = TurquesaTecsup.copy(alpha = 0.12f)) {
            val url = ConfiguracionServidor.urlImagen(imagenUrl)
            if (url != null) {
                AsyncImage(
                    model = url,
                    contentDescription = producto.nombreProducto ?: "Imagen del producto",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(56.dp).aspectRatio(1f).clip(RoundedCornerShape(8.dp))
                )
            } else {
                Box(Modifier.size(56.dp), contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.Inventory2, contentDescription = null, tint = AzulNocheTecsup)
                }
            }
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(producto.nombreProducto?.takeIf(String::isNotBlank) ?: "Producto",
                style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
            Text(
                "${producto.cantidad ?: 0} un. × ${formatoSoles(producto.precioUnitario)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Text(formatoSoles(producto.subtotal), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
    }
}

private fun formatoSoles(monto: BigDecimal?): String =
    "S/ ${monto?.setScale(2, RoundingMode.HALF_UP)?.toPlainString() ?: "0.00"}"
