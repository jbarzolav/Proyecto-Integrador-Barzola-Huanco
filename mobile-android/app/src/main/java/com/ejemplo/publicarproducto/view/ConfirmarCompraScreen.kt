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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.ejemplo.publicarproducto.model.ItemCarritoResponse
import com.ejemplo.publicarproducto.model.remote.ConfiguracionServidor
import com.ejemplo.publicarproducto.view.theme.RojoErrorFondo
import com.ejemplo.publicarproducto.view.theme.RojoTextoOscuro
import com.ejemplo.publicarproducto.view.theme.VerdeExitoFondo
import com.ejemplo.publicarproducto.view.theme.FondoNeutro
import com.ejemplo.publicarproducto.view.theme.FondoTurquesaSuave
import com.ejemplo.publicarproducto.view.theme.RojoPulgaTec
import com.ejemplo.publicarproducto.view.theme.RojoPulgaTecOscuro
import com.ejemplo.publicarproducto.view.theme.RojoPulgaTecSuave

/**
 * HU 15 - "Confirmar mi compra": resumen final del carrito y opciones de pago
 * por vendedor (Yape / Efectivo - PagoGrupoViewModel).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConfirmarCompraScreen(
    onVolver: () -> Unit,
    onAbrirCoordinacion: (Long) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ConfirmarCompraViewModel = viewModel()
) {
    LaunchedEffect(Unit) {
        if (viewModel.pedido == null) {
            viewModel.cargarResumen()
        }
    }

    val pedidoActual = viewModel.pedido

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = FondoNeutro,
        topBar = {
            TopAppBar(
                title = { Text("Confirmar compra", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onVolver) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Volver"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = FondoTurquesaSuave,
                    titleContentColor = RojoPulgaTecOscuro,
                    navigationIconContentColor = RojoPulgaTecOscuro
                )
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            viewModel.mensajeError?.let { error ->
                Surface(
                    color = RojoErrorFondo,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = error,
                        color = RojoTextoOscuro,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            // Comprobante: pedido registrado con su ID
            if (pedidoActual != null) {
                ComprobantePedido(viewModel = viewModel, onVolver = onVolver)
                return@Column
            }

            when (val state = viewModel.uiState) {
                ConfirmarCompraUiState.Loading -> {
                    CircularProgressIndicator(
                        modifier = Modifier.align(Alignment.CenterHorizontally),
                        color = RojoPulgaTecOscuro
                    )
                }

                is ConfirmarCompraUiState.Error -> {
                    Text(
                        text = state.mensaje,
                        color = MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.SemiBold
                    )

                    Button(
                        onClick = { viewModel.cargarResumen() },
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.medium,
                        colors = ButtonDefaults.buttonColors(containerColor = RojoPulgaTec, contentColor = com.ejemplo.publicarproducto.view.theme.GrafitoPulgaTec)
                    ) {
                        Text("Reintentar")
                    }
                }

                ConfirmarCompraUiState.Success -> {
                    if (viewModel.items.isEmpty()) {
                        Surface(color = com.ejemplo.publicarproducto.view.theme.FondoTurquesaSuave, shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth()) {
                            Text("Tu carrito está vacío: agrega productos antes de confirmar la compra.",
                                color = RojoPulgaTecOscuro, modifier = Modifier.padding(18.dp))
                        }
                    } else {
                        // Flujo oficial del backend: Pago por vendedor (Yape / Efectivo)
                        PagoPorVendedor(
                            items = viewModel.items,
                            imagenesProductos = viewModel.imagenesProductos,
                            recargar = viewModel::cargarResumen,
                            volver = onVolver,
                            cuenta = viewModel.cuentaActual,
                            onAbrirCoordinacion = onAbrirCoordinacion
                        )
                    }
                }
            }
        }
    }
}

/** Comprobante del pedido registrado (ID, fecha, detalle y total). */
@Composable
private fun ComprobantePedido(
    viewModel: ConfirmarCompraViewModel,
    onVolver: () -> Unit
) {
    val pedido = viewModel.pedido ?: return

    Surface(
        color = VerdeExitoFondo,
        shape = MaterialTheme.shapes.large,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "✅ Pedido registrado",
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                color = RojoPulgaTecOscuro
            )

            Text(
                text = "Tu compra fue registrada correctamente.",
                fontWeight = FontWeight.Bold
            )

            Text(
                text = "Estado: ${estadoPedidoVisible(pedido.estado)}",
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp
            )

            pedido.fecha?.let { fecha ->
                Text(
                    text = "Fecha: ${fechaHoraPedidoVisible(fecha)}",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            HorizontalDivider(color = RojoPulgaTecSuave)

            pedido.detalles.orEmpty().forEach { detalle ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${detalle.nombreProducto.orEmpty()} × ${detalle.cantidad ?: 0}",
                            fontSize = 14.sp
                        )
                        Text(
                            text = "S/ ${detalle.precioUnitario ?: "0.00"} c/u",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = "S/ ${detalle.subtotal ?: "0.00"}",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp
                    )
                }
            }

            HorizontalDivider(color = RojoPulgaTecSuave)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Total pagado",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
                Text(
                    text = "S/ ${pedido.total?.setScale(2)?.toPlainString() ?: "0.00"}",
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 16.sp,
                    color = com.ejemplo.publicarproducto.view.theme.TurquesaTexto
                )
            }

            Button(
                onClick = onVolver,
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = MaterialTheme.shapes.medium,
                colors = ButtonDefaults.buttonColors(containerColor = RojoPulgaTec, contentColor = com.ejemplo.publicarproducto.view.theme.GrafitoPulgaTec)
            ) {
                Text("Volver al inicio")
            }
        }
    }
}
