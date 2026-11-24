package com.ejemplo.publicarproducto.view

import com.ejemplo.publicarproducto.domain.*
import com.ejemplo.publicarproducto.view.components.*
import com.ejemplo.publicarproducto.viewmodel.*
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.ejemplo.publicarproducto.model.ProductoResponse
import com.ejemplo.publicarproducto.model.remote.ConfiguracionServidor
import com.ejemplo.publicarproducto.view.theme.AmbarFondo
import com.ejemplo.publicarproducto.view.theme.AmbarTexto
import com.ejemplo.publicarproducto.view.theme.GrisTarjeta
import com.ejemplo.publicarproducto.view.theme.GrisTexto
import com.ejemplo.publicarproducto.view.theme.RojoErrorFondo
import com.ejemplo.publicarproducto.view.theme.RojoTextoOscuro
import com.ejemplo.publicarproducto.view.theme.VerdeExitoFondo
import com.ejemplo.publicarproducto.view.theme.VerdePrecio


/**
 * HU 05 - Lista de productos del vendedor (gestión).
 * HU 19 - botón de destacar (Premium).
 * Rediseño: tarjeta con imagen redondeada, insignias (★ Destacado / estado),
 * precio en verde jerárquico y acciones alineadas en fila.
 * El "Editar" precarga el producto (sin digitar ID).
 */
@Composable
fun MisProductosScreen(
    modifier: Modifier = Modifier,
    viewModel: MisProductosViewModel = viewModel(),
    onEditarProducto: (Long) -> Unit = {},
    onVerDetalle: (Long) -> Unit = {}
) {
    LaunchedEffect(Unit) {
        viewModel.cargarProductos()
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Mis productos",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )

        Text(
            text = if (viewModel.uiState == MisProductosUiState.Success) {
                val cantidad = viewModel.productos.size
                if (cantidad == 1) "1 publicación · Retira desde Editar" else "$cantidad publicaciones · Retira desde Editar"
            } else "Inventario de publicaciones",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        when (val state = viewModel.uiState) {
            MisProductosUiState.Loading -> {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CircularProgressIndicator()
                    Text("Cargando productos...")
                }
            }

            MisProductosUiState.Success -> {
                if (viewModel.productos.isEmpty()) {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Todavía no tienes productos publicados. " +
                                    "Toca el botón + para crear el primero.",
                            modifier = Modifier.padding(16.dp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(bottom = 80.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(
                            items = viewModel.productos,
                            key = { it.id ?: 0L }
                        ) { producto ->
                            ProductoItem(
                                producto = producto,
                                guardando = viewModel.guardando(producto.id),
                                error = viewModel.errorDestacado(producto.id),
                                onEditar = {
                                    producto.id?.let(onEditarProducto)
                                },
                                // HU 08 - ver detalle del producto propio
                                onVerDetalle = {
                                    producto.id?.let(onVerDetalle)
                                },
                                // HU 19 - gestionar destacado (Premium)
                                onDestacar = { activar ->
                                    producto.id?.let {
                                        viewModel.gestionarDestacado(it, activar)
                                    }
                                }
                            )
                        }
                    }
                }
            }

            is MisProductosUiState.Error -> {
                Text(
                    text = state.mensaje,
                    color = MaterialTheme.colorScheme.error,
                    fontWeight = FontWeight.SemiBold
                )

                Button(onClick = viewModel::cargarProductos) {
                    Text("Reintentar")
                }
            }
        }
    }
}

/** Insignia compacta de estado (DISPONIBLE / AGOTADO / RETIRADO / INACTIVO). */
@Composable
private fun InsigniaEstado(estado: String) {
    val (fondo, texto) = when (estado.uppercase()) {
        "DISPONIBLE" -> VerdeExitoFondo to VerdePrecio
        "AGOTADO" -> AmbarFondo to AmbarTexto
        "RETIRADO" -> RojoErrorFondo to RojoTextoOscuro
        else -> GrisTarjeta to GrisTexto
    }

    Surface(
        color = fondo,
        shape = MaterialTheme.shapes.small
    ) {
        Text(
            text = estado,
            color = texto,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

/** Insignia ★ Destacado con fondo de marca (antes era texto plano). */
@Composable
private fun InsigniaDestacado() {
    Surface(
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        shape = MaterialTheme.shapes.small
    ) {
        Text(
            text = "★ Destacado",
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun ProductoItem(
    producto: ProductoResponse,
    guardando: Boolean,
    error: String?,
    onEditar: () -> Unit,
    onVerDetalle: () -> Unit,
    onDestacar: (Boolean) -> Unit = {}
) {
    Card(
        // HU 08 - la tarjeta abre el detalle (HU 07)
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = producto.id != null) { onVerDetalle() },
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            ConfiguracionServidor.urlImagen(producto.imagenUrl)?.let { urlImagen ->
                AsyncImage(
                    model = urlImagen,
                    contentDescription = "Imagen de ${producto.nombre.orEmpty()}",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .size(64.dp)
                        .clip(MaterialTheme.shapes.medium)
                )
            }

            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(producto.nombre.orEmpty(), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text("S/ ${producto.precio ?: "0.00"} · Stock: ${producto.stock ?: 0}", style = MaterialTheme.typography.bodyMedium)
            }
            var menu by remember(producto.id) { mutableStateOf(false) }
            Box {
                IconButton(onClick = { menu = true }, enabled = producto.id != null) {
                    Icon(Icons.Default.MoreVert, "Opciones de ${producto.nombre.orEmpty()}")
                }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    DropdownMenuItem(text = { Text("Ver detalle") }, onClick = { menu = false; onVerDetalle() })
                    DropdownMenuItem(text = { Text(if (producto.esDestacado) "Quitar destacado" else "Destacar (Premium)") },
                        enabled = !guardando, onClick = { menu = false; onDestacar(!producto.esDestacado) })
                }
            }
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    InsigniaEstado(producto.estado.orEmpty())
                    if (producto.esDestacado) InsigniaDestacado()
                }
                OutlinedButton(onClick = onEditar, enabled = producto.id != null) {
                    Text("Editar")
                }
            }
            if (guardando) Text("Guardando destacado…", style = MaterialTheme.typography.bodySmall)
            if (error != null) Text(error, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }
    }
}
