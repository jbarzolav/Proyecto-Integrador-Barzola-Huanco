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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ejemplo.publicarproducto.view.theme.VerdePrecio

/**
 * HU 50 - Detalle del pedido: productos, cantidades, precios, subtotales,
 * estado y total. Permite volver al historial de compras.
 * Diseño: Tarjeta flotante blanca, contenedor de resumen en color destacado.
 */
@Composable
fun DetallePedidoScreen(
    idPedido: Long,
    onVolver: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: DetallePedidoViewModel = viewModel()
) {
    LaunchedEffect(idPedido) { viewModel.cargar(idPedido) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onVolver) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Volver") }
            Text("Detalle del pedido", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        }

        IndicadorOffline(
            sinConexion = viewModel.sinConexion,
            pendientes = viewModel.pendientesSincronizacion,
            aviso = viewModel.avisoSincronizacion,
            rechazo = viewModel.rechazoSincronizacion
        )

        when {
            viewModel.cargando -> CircularProgressIndicator(modifier = Modifier.align(Alignment.CenterHorizontally))
            viewModel.error != null -> {
                Text(viewModel.error.orEmpty(), color = MaterialTheme.colorScheme.error)
                Button(onClick = { viewModel.cargar(idPedido) }, modifier = Modifier.fillMaxWidth()) { Text("Reintentar") }
            }
            viewModel.pedido == null -> Text("No hay información del pedido.")
            else -> {
                val pedido = viewModel.pedido!!

                // Resumen del pedido en un contenedor destacado en distinto color
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "Compra #${pedido.idPedido ?: "-"}",
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            EstadoPedidoBadge(pedido.estado)
                        }
                        Text("Fecha: ${fechaHoraPedidoVisible(pedido.fecha)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onPrimaryContainer)
                        Text("Última actualización: ${fechaHoraPedidoVisible(pedido.fechaActualizacion ?: pedido.fecha)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onPrimaryContainer)
                    }
                }

                // Lista de productos y totales en tarjeta flotante de color blanco
                Surface(
                    color = Color.White,
                    shape = RoundedCornerShape(12.dp),
                    shadowElevation = 4.dp,
                    tonalElevation = 2.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("Productos comprados", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        HorizontalDivider()

                        pedido.detalles.orEmpty().forEach { detalle ->
                            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text("${detalle.nombreProducto.orEmpty()} × ${detalle.cantidad ?: 0}", fontWeight = FontWeight.SemiBold)
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Precio unitario: S/ ${detalle.precioUnitario?.setScale(2)?.toPlainString() ?: "0.00"}", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text("Subtotal: S/ ${detalle.subtotal?.setScale(2)?.toPlainString() ?: "0.00"}", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                }
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Total pagado", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                            Text(
                                "S/ ${pedido.total?.setScale(2)?.toPlainString() ?: "0.00"}",
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 18.sp,
                                color = VerdePrecio
                            )
                        }
                    }
                }

                // Chat y coordinación de entrega en tarjeta propia
                CoordinarEntrega(idPedido, vendedor = false)

                viewModel.mensajeCancelacion?.let { mensaje ->
                    Text(
                        mensaje,
                        color = if (viewModel.errorCancelacion) MaterialTheme.colorScheme.error
                        else MaterialTheme.colorScheme.primary
                    )
                }

                if (pedido.estado == "REGISTRADO") {
                    var confirmandoCancelacion by remember(pedido.idPedido) { mutableStateOf(false) }
                    Button(
                        onClick = { confirmandoCancelacion = true },
                        enabled = !viewModel.cancelando,
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                    ) {
                        Text(if (viewModel.cancelando) "Cancelando..." else "Cancelar pedido")
                    }
                    if (confirmandoCancelacion) {
                        AlertDialog(
                            onDismissRequest = { confirmandoCancelacion = false },
                            title = { Text("Cancelar pedido") },
                            text = { Text("¿Seguro que quieres cancelar la compra N.º ${pedido.idPedido}? Esta acción no se puede deshacer.") },
                            confirmButton = {
                                TextButton(onClick = {
                                    confirmandoCancelacion = false
                                    viewModel.cancelarPedido()
                                }) { Text("Sí, cancelar") }
                            },
                            dismissButton = {
                                TextButton(onClick = { confirmandoCancelacion = false }) { Text("No, volver") }
                            }
                        )
                    }
                }
                Button(onClick = onVolver, modifier = Modifier.fillMaxWidth()) { Text("Volver a mis pedidos") }
            }
        }
    }
}
