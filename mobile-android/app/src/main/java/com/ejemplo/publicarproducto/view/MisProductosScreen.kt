package com.ejemplo.publicarproducto.view

import com.ejemplo.publicarproducto.domain.*
import com.ejemplo.publicarproducto.view.components.*
import com.ejemplo.publicarproducto.viewmodel.*
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.items as lazyItems
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Refresh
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.runtime.saveable.rememberSaveable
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
import com.ejemplo.publicarproducto.view.theme.PrecioPulgaTec
import com.ejemplo.publicarproducto.view.theme.VerdeExito
import com.ejemplo.publicarproducto.view.theme.RojoPulgaTec
import com.ejemplo.publicarproducto.view.theme.CoralPulgaTecVivo
import com.ejemplo.publicarproducto.view.theme.RojoPulgaTecOscuro
import com.ejemplo.publicarproducto.view.theme.RojoPulgaTecSuave


/**
 * HU 05 - Lista de productos del vendedor (gestión).
 * Rediseño: catálogo en cuadrícula abierta, sin tarjetas envolventes y con
 * acciones compactas de esquinas rectas.
 * El "Editar" precarga el producto (sin digitar ID).
 */
@OptIn(ExperimentalMaterial3Api::class)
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
    var busqueda by rememberSaveable { mutableStateOf("") }
    var filtro by rememberSaveable { mutableStateOf("Todos") }
    val teclado = LocalSoftwareKeyboardController.current
    val filtros = listOf("Todos", "Disponibles", "Agotados")
    val productosVisibles = viewModel.productos.filter { producto ->
        val coincideBusqueda = busqueda.isBlank() || producto.nombre.orEmpty().contains(busqueda.trim(), ignoreCase = true)
        val coincideFiltro = when (filtro) {
            "Disponibles" -> producto.estadoVisibleEnVitrina() == "DISPONIBLE"
            "Agotados" -> producto.estadoVisibleEnVitrina() == "AGOTADO"
            else -> true
        }
        coincideBusqueda && coincideFiltro
    }
    val disponibles = viewModel.productos.count { it.estadoVisibleEnVitrina() == "DISPONIBLE" }

    LazyVerticalStaggeredGrid(
        columns = StaggeredGridCells.Adaptive(170.dp),
        modifier = modifier.fillMaxSize().background(Color.White),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 110.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalItemSpacing = 12.dp
    ) {
        item(span = StaggeredGridItemSpan.FullLine) {
            Column(
                Modifier.fillMaxWidth().padding(bottom = 2.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Mis productos", style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold, color = com.ejemplo.publicarproducto.view.theme.GrafitoPulgaTec)
                    Text("Administra tu vitrina y tus publicaciones", style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                IconButton(onClick = viewModel::cargarProductos, enabled = viewModel.uiState != MisProductosUiState.Loading,
                    modifier = Modifier.size(44.dp).clip(RoundedCornerShape(8.dp)).background(com.ejemplo.publicarproducto.view.theme.FondoTurquesaSuave)) {
                    Icon(Icons.Default.Refresh, contentDescription = "Actualizar productos", tint = com.ejemplo.publicarproducto.view.theme.GrafitoPulgaTec)
                }
            }

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ResumenProducto("Publicados", viewModel.productos.size.toString(), Modifier.weight(1f), com.ejemplo.publicarproducto.view.theme.GrafitoPulgaTec)
                ResumenProducto("Disponibles", disponibles.toString(), Modifier.weight(1f), Color(0xFF16834A))
            }
            OutlinedTextField(
                value = busqueda,
                onValueChange = { busqueda = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Buscar en mis productos") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = RojoPulgaTecOscuro) },
                singleLine = true,
                shape = MaterialTheme.shapes.medium,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { teclado?.hide() })
            )

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                lazyItems(filtros) { valor ->
                    FilterChip(
                        selected = filtro == valor,
                        onClick = { filtro = valor },
                        label = { Text(valor) },
                        shape = MaterialTheme.shapes.medium,
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                            selectedLabelColor = com.ejemplo.publicarproducto.view.theme.GrafitoPulgaTec,
                            containerColor = Color.White,
                            labelColor = com.ejemplo.publicarproducto.view.theme.GrisTextoAccesible
                        )
                    )
                }
            }
        }
        }

        when (val state = viewModel.uiState) {
            MisProductosUiState.Loading -> item(span = StaggeredGridItemSpan.FullLine) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    CircularProgressIndicator(color = com.ejemplo.publicarproducto.view.theme.GrafitoPulgaTec)
                    Text("Cargando publicaciones…", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            MisProductosUiState.Success -> {
                if (productosVisibles.isEmpty()) {
                    item(span = StaggeredGridItemSpan.FullLine) {
                        Column(Modifier.fillMaxWidth().padding(vertical = 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(if (viewModel.productos.isEmpty()) "Aún no publicaste productos" else "No encontramos productos",
                                style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = com.ejemplo.publicarproducto.view.theme.GrafitoPulgaTec)
                            Text(if (viewModel.productos.isEmpty()) "Toca el botón + para crear tu primera publicación."
                                else "Prueba otra búsqueda o cambia el filtro.", modifier = Modifier.padding(top = 6.dp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                } else {
                    items(productosVisibles, key = { it.id ?: 0L }) { producto ->
                        ProductoItem(
                            producto = producto,
                            onEditar = { producto.id?.let(onEditarProducto) },
                            onVerDetalle = { producto.id?.let(onVerDetalle) }
                        )
                    }
                }
            }
            is MisProductosUiState.Error -> item(span = StaggeredGridItemSpan.FullLine) {
                Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(state.mensaje, color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.SemiBold)
                    Button(onClick = viewModel::cargarProductos, colors = ButtonDefaults.buttonColors(containerColor = com.ejemplo.publicarproducto.view.theme.TurquesaTecsup, contentColor = com.ejemplo.publicarproducto.view.theme.GrafitoPulgaTec)) {
                        Text("Reintentar")
                    }
                }
            }
        }
    }
}

@Composable
private fun ResumenProducto(titulo: String, valor: String, modifier: Modifier, acento: Color) {
    Column(modifier.padding(vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(valor, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold, color = acento)
        Text(titulo, style = MaterialTheme.typography.labelSmall, color = com.ejemplo.publicarproducto.view.theme.GrisTextoAccesible, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
internal fun ProductoResponse.estadoVisibleEnVitrina(): String {
    val estadoNormalizado = estado.orEmpty().uppercase()
    return if (estadoNormalizado == "DISPONIBLE" && stock != null && stock <= 0) {
        "AGOTADO"
    } else {
        estadoNormalizado
    }
}

/** Insignia compacta de estado (DISPONIBLE / AGOTADO / RETIRADO / INACTIVO). */
@Composable
private fun InsigniaEstado(estado: String) {
    val (fondo, texto) = when (estado.uppercase()) {
        "DISPONIBLE" -> VerdeExitoFondo to VerdeExito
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
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ProductoItem(
    producto: ProductoResponse,
    onEditar: () -> Unit,
    onVerDetalle: () -> Unit
) {
    var opcionesAbiertas by rememberSaveable(producto.id) { mutableStateOf(false) }
    val fotos = remember(producto.id, producto.imagenUrl, producto.imagenes) {
        (producto.imagenes.orEmpty().ifEmpty { listOfNotNull(producto.imagenUrl) })
            .mapNotNull(ConfiguracionServidor::urlImagen)
            .distinct()
    }
    val pager = rememberPagerState(pageCount = { fotos.size })
    Column(modifier = Modifier.fillMaxWidth().clickable(enabled = producto.id != null) { onVerDetalle() }) {
        Column(Modifier.fillMaxWidth().padding(4.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Box(
                Modifier.fillMaxWidth().aspectRatio(1f)
                    .clip(MaterialTheme.shapes.medium)
                    .background(Color(0xFFF3F3F3)),
                contentAlignment = Alignment.Center
            ) {
                if (fotos.isNotEmpty()) {
                    HorizontalPager(state = pager, modifier = Modifier.fillMaxSize()) { page ->
                        AsyncImage(
                            model = fotos[page],
                            contentDescription = "${producto.nombre.orEmpty()}, foto ${page + 1}",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                } else {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Default.Inventory2, contentDescription = null, tint = com.ejemplo.publicarproducto.view.theme.GrisTextoAccesible, modifier = Modifier.size(30.dp))
                        Text("Sin foto", color = com.ejemplo.publicarproducto.view.theme.GrisTextoAccesible, style = MaterialTheme.typography.labelSmall)
                    }
                }
                val estadoVisible = producto.estadoVisibleEnVitrina()
                if (estadoVisible.isNotBlank()) {
                    Box(Modifier.align(Alignment.TopStart).padding(8.dp)) { InsigniaEstado(estadoVisible) }
                }
                IconButton(
                    onClick = { opcionesAbiertas = true },
                    enabled = producto.id != null,
                    modifier = Modifier.align(Alignment.BottomEnd).padding(8.dp)
                        .clip(MaterialTheme.shapes.medium).background(Color.White.copy(alpha = 0.96f))
                ) {
                    Icon(Icons.Default.MoreVert, contentDescription = "Más opciones de ${producto.nombre.orEmpty()}", tint = com.ejemplo.publicarproducto.view.theme.GrafitoPulgaTec)
                }
                if (fotos.size > 1) {
                    Surface(Modifier.align(Alignment.BottomStart).padding(8.dp), shape = RoundedCornerShape(4.dp),
                        color = com.ejemplo.publicarproducto.view.theme.GrafitoPulgaTec.copy(alpha = 0.82f)) {
                        Text("${pager.currentPage + 1}/${fotos.size}", color = Color.White,
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp))
                    }
                }
            }

            Text(producto.nombre.orEmpty(), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface, maxLines = 2, overflow = TextOverflow.Ellipsis, minLines = 2)
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("S/ ${producto.precio ?: "0.00"}", style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
                Text("Stock ${producto.stock ?: 0}", style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                OutlinedButton(onClick = onVerDetalle, enabled = producto.id != null,
                    modifier = Modifier.weight(1f), contentPadding = PaddingValues(horizontal = 5.dp, vertical = 9.dp),
                    shape = MaterialTheme.shapes.medium, colors = ButtonDefaults.outlinedButtonColors(contentColor = com.ejemplo.publicarproducto.view.theme.TurquesaTexto)) { Text("Ver") }
                Button(onClick = onEditar, enabled = producto.id != null,
                    modifier = Modifier.weight(1f), contentPadding = PaddingValues(horizontal = 5.dp, vertical = 9.dp),
                    shape = MaterialTheme.shapes.medium, colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondaryContainer, contentColor = MaterialTheme.colorScheme.onSecondaryContainer)) {
                    Text("Editar", maxLines = 1)
                }
            }
        }
    }

    if (opcionesAbiertas) {
        ModalBottomSheet(
            onDismissRequest = { opcionesAbiertas = false },
            containerColor = Color.White,
            shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
        ) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(producto.nombre.orEmpty(), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold,
                    color = com.ejemplo.publicarproducto.view.theme.GrafitoPulgaTec)
                Text("S/ ${producto.precio ?: "0.00"} · Stock: ${producto.stock ?: 0}",
                    style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                HorizontalDivider(Modifier.padding(vertical = 4.dp))
                Button(onClick = { opcionesAbiertas = false; onEditar() }, modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.medium, colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondaryContainer, contentColor = MaterialTheme.colorScheme.onSecondaryContainer)) {
                    Text("Editar publicación")
                }
            }
        }
    }
}
