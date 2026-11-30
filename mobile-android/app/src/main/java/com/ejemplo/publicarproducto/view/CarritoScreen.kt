package com.ejemplo.publicarproducto.view

import com.ejemplo.publicarproducto.domain.*
import com.ejemplo.publicarproducto.view.components.*
import com.ejemplo.publicarproducto.viewmodel.*
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ejemplo.publicarproducto.model.ItemCarritoResponse
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.BorderStroke
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import com.ejemplo.publicarproducto.model.remote.ConfiguracionServidor
import com.ejemplo.publicarproducto.view.theme.RojoErrorFondo
import com.ejemplo.publicarproducto.view.theme.RojoTextoOscuro
import com.ejemplo.publicarproducto.view.theme.FondoNeutro
import com.ejemplo.publicarproducto.view.theme.RojoPulgaTecOscuro

private val AzulCarrito = com.ejemplo.publicarproducto.view.theme.GrafitoPulgaTec
private val AzulAccionCarrito = com.ejemplo.publicarproducto.view.theme.TurquesaTecsup
private val TurquesaCarrito = com.ejemplo.publicarproducto.view.theme.TurquesaTexto
private val CremaCarrito = com.ejemplo.publicarproducto.view.theme.FondoTurquesaSuave
private val BordeCarrito = com.ejemplo.publicarproducto.view.theme.GrisBorde

/**
 * HU 12 - Pantalla del carrito: ítems con controles [-] / [+],
 * subtotales dinámicos y total. El backend recalcula cada subtotal.
 * Rediseño: cada ítem en fila ordenada (nombre + eliminar arriba,
 * cantidad y subtotal abajo) y botón "Confirmar compra" (HU 15).
 */
@Composable
fun CarritoScreen(
    modifier: Modifier = Modifier,
    viewModel: CarritoViewModel = viewModel(),
    onConfirmarCompra: () -> Unit = {}
) {
    // cada vez que se entra a la pestaña se recarga el carrito
    LaunchedEffect(Unit) {
        viewModel.cargarCarrito()
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(FondoNeutro)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text("Mi carrito", style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold, color = RojoPulgaTecOscuro)
            Text("Revisa tus productos antes de confirmar", style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Card(shape = MaterialTheme.shapes.medium, colors = CardDefaults.cardColors(containerColor = CremaCarrito),
            modifier = Modifier.fillMaxWidth()) {
            Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(shape = MaterialTheme.shapes.small, color = Color.White, modifier = Modifier.size(44.dp)) {
                    Box(contentAlignment = Alignment.Center) {
                        Text("S/", color = RojoPulgaTecOscuro, fontWeight = FontWeight.Bold)
                    }
                }
                Column(Modifier.weight(1f)) {
                    Text("Tu selección", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold,
                        color = AzulCarrito)
                    Text("${viewModel.items.sumOf { (it.cantidad ?: 0).toLong() }} unidades en el carrito",
                        style = MaterialTheme.typography.bodySmall, color = AzulCarrito.copy(alpha = 0.78f))
                }
                Text(viewModel.items.size.toString(), style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold, color = AzulCarrito)
            }
        }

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

        when (val state = viewModel.uiState) {
            CarritoUiState.Loading -> {
                CircularProgressIndicator(
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                    color = AzulAccionCarrito
                )
            }

            is CarritoUiState.Error -> {
                Text(
                    text = state.mensaje,
                    color = MaterialTheme.colorScheme.error,
                    fontWeight = FontWeight.SemiBold
                )

                Button(
                    onClick = { viewModel.cargarCarrito() },
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.medium,
                    colors = ButtonDefaults.buttonColors(containerColor = AzulAccionCarrito, contentColor = com.ejemplo.publicarproducto.view.theme.GrafitoPulgaTec)
                ) {
                    Text("Reintentar")
                }
            }

            CarritoUiState.Success -> {
                if (viewModel.items.isEmpty()) {
                    Card(shape = MaterialTheme.shapes.medium, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Tu carrito está vacío", style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold, color = RojoPulgaTecOscuro)
                            Text("Explora el catálogo en Inicio y agrega productos para comenzar.",
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                } else {
                    viewModel.items.forEach { item ->
                        ItemCarritoFila(item = item, viewModel = viewModel)
                    }

                    val total = viewModel.totalCarrito.setScale(2).toPlainString()
                    Card(shape = MaterialTheme.shapes.medium, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, BordeCarrito), modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("Total de la compra", fontWeight = FontWeight.SemiBold, color = RojoPulgaTecOscuro)
                                Text("S/ $total", fontWeight = FontWeight.Bold, fontSize = 22.sp, color = AzulCarrito)
                            }
                            HorizontalDivider(color = BordeCarrito.copy(alpha = 0.75f))
                            // HU 15 - pasar a la pantalla de confirmación
                            Button(
                                onClick = onConfirmarCompra,
                                modifier = Modifier.fillMaxWidth().height(52.dp),
                                shape = MaterialTheme.shapes.medium,
                                colors = ButtonDefaults.buttonColors(containerColor = AzulAccionCarrito, contentColor = com.ejemplo.publicarproducto.view.theme.GrafitoPulgaTec)
                            ) {
                                Text("Continuar con la compra")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ItemCarritoFila(
    item: ItemCarritoResponse,
    viewModel: CarritoViewModel
) {
    val actualizando = viewModel.actualizandoId == item.id
    val cantidad = item.cantidad ?: 0
    var confirmarEliminacion by remember { mutableStateOf(false) }

    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, BordeCarrito),
        tonalElevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Fila 1: Imagen + nombre del producto + eliminar (HU 13)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val urlImagen = item.productoId?.let { viewModel.imagenesProductos[it] }
                val imagenReal = ConfiguracionServidor.urlImagen(urlImagen)
                if (imagenReal != null) {
                    AsyncImage(
                        model = imagenReal,
                        contentDescription = item.nombreProducto,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(76.dp)
                            .clip(MaterialTheme.shapes.small)
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(76.dp)
                            .clip(MaterialTheme.shapes.small)
                            .background(CremaCarrito),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("IMG", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = AzulCarrito)
                    }
                }

                Text(
                    text = item.nombreProducto.orEmpty(),
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 16.sp,
                    modifier = Modifier.weight(1f),
                    color = AzulCarrito
                )

                IconButton(
                    onClick = { confirmarEliminacion = true },
                    enabled = viewModel.actualizandoId == null
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Eliminar del carrito",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }

            Text(
                text = "Precio unitario: S/ ${item.precioUnitario ?: "0.00"}",
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // Fila 2: controles de cantidad a la izquierda, subtotal a la derecha
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // HU 12 - controles de incremento / decremento
                    OutlinedButton(
                        onClick = { viewModel.cambiarCantidad(item, -1) },
                        enabled = cantidad > 1 && !actualizando,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 3.dp),
                        shape = MaterialTheme.shapes.medium,
                        border = BorderStroke(1.dp, BordeCarrito),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = TurquesaCarrito)
                    ) {
                        Text("−", fontSize = 16.sp)
                    }

                    Text(
                        text = "$cantidad",
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp,
                        modifier = Modifier.padding(horizontal = 4.dp),
                        color = AzulCarrito
                    )

                    OutlinedButton(
                        onClick = { viewModel.cambiarCantidad(item, 1) },
                        enabled = !actualizando,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 3.dp),
                        shape = MaterialTheme.shapes.medium,
                        border = BorderStroke(1.dp, BordeCarrito),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = TurquesaCarrito)
                    ) {
                        Text("+", fontSize = 16.sp)
                    }
                }

                Text(
                    text = "Subtotal: S/ ${item.subtotal ?: "0.00"}",
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = TurquesaCarrito
                )
            }
        }
    }

    if (confirmarEliminacion) {
        AlertDialog(
            onDismissRequest = { confirmarEliminacion = false },
            title = { Text("Eliminar producto") },
            text = {
                Text("¿Deseas eliminar ${item.nombreProducto.orEmpty()} del carrito?")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmarEliminacion = false
                        viewModel.eliminarProducto(item)
                    }
                ) {
                    Text("Eliminar")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { confirmarEliminacion = false }
                ) {
                    Text("Cancelar")
                }
            }
        )
    }
}
