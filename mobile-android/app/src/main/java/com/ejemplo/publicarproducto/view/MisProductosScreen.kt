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
import androidx.compose.material.icons.filled.Star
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
 * HU 19 - botón de destacar (Premium).
 * Rediseño: tarjeta con imagen redondeada, insignias (★ Destacado / estado),
 * precio en verde jerárquico y acciones alineadas en fila.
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
    val filtros = listOf("Todos", "Disponibles", "Agotados", "Destacados")
    val productosVisibles = viewModel.productos.filter { producto ->
        val coincideBusqueda = busqueda.isBlank() || producto.nombre.orEmpty().contains(busqueda.trim(), ignoreCase = true)
        val coincideFiltro = when (filtro) {
            "Disponibles" -> producto.estado.equals("DISPONIBLE", ignoreCase = true)
            "Agotados" -> producto.estado.equals("AGOTADO", ignoreCase = true)
            "Destacados" -> producto.esDestacado
            else -> true
        }
        coincideBusqueda && coincideFiltro
    }
    val disponibles = viewModel.productos.count { it.estado.equals("DISPONIBLE", ignoreCase = true) }
    val destacados = viewModel.productos.count { it.esDestacado }

    LazyVerticalStaggeredGrid(
        columns = StaggeredGridCells.Adaptive(170.dp),
        modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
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
                        fontWeight = FontWeight.Bold, color = RojoPulgaTecOscuro)
                    Text("Administra tu vitrina y tus publicaciones", style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                IconButton(onClick = viewModel::cargarProductos, enabled = viewModel.uiState != MisProductosUiState.Loading,
                    modifier = Modifier.size(46.dp).background(RojoPulgaTecSuave, CircleShape)) {
                    Icon(Icons.Default.Refresh, contentDescription = "Actualizar productos", tint = RojoPulgaTecOscuro)
                }
            }

            Card(shape = RoundedCornerShape(22.dp), colors = CardDefaults.cardColors(containerColor = RojoPulgaTecOscuro),
                modifier = Modifier.fillMaxWidth()) {
                Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(shape = RoundedCornerShape(20.dp), color = CoralPulgaTecVivo, modifier = Modifier.size(46.dp)) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.Inventory2, contentDescription = null, tint = Color.White, modifier = Modifier.size(28.dp))
                        }
                    }
                    Column(Modifier.weight(1f)) {
                        Text("Tu vitrina", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = Color.White)
                        Text("Publica, edita y destaca tus artículos", style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.78f))
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("${viewModel.productos.size}", style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold, color = Color.White)
                        Text("productos", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.75f))
                    }
                }
            }

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ResumenProducto("Disponibles", disponibles.toString(), Modifier.weight(1f), RojoPulgaTecSuave, RojoPulgaTecOscuro)
                ResumenProducto("Destacados", destacados.toString(), Modifier.weight(1f), MaterialTheme.colorScheme.tertiaryContainer,
                    MaterialTheme.colorScheme.onTertiaryContainer)
            }

            OutlinedTextField(
                value = busqueda,
                onValueChange = { busqueda = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Buscar en mis productos") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = RojoPulgaTecOscuro) },
                singleLine = true,
                shape = RoundedCornerShape(20.dp),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { teclado?.hide() })
            )

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                lazyItems(filtros) { valor ->
                    FilterChip(
                        selected = filtro == valor,
                        onClick = { filtro = valor },
                        label = { Text(valor) },
                        shape = RoundedCornerShape(50.dp),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = RojoPulgaTecOscuro,
                            selectedLabelColor = Color.White
                        )
                    )
                }
            }
        }
        }

        when (val state = viewModel.uiState) {
            MisProductosUiState.Loading -> item(span = StaggeredGridItemSpan.FullLine) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    CircularProgressIndicator(color = RojoPulgaTec)
                    Text("Cargando publicaciones…", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            MisProductosUiState.Success -> {
                if (productosVisibles.isEmpty()) {
                    item(span = StaggeredGridItemSpan.FullLine) {
                        Card(Modifier.fillMaxWidth().padding(vertical = 8.dp), shape = RoundedCornerShape(26.dp)) {
                            Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(if (viewModel.productos.isEmpty()) "Aún no publicaste productos" else "No encontramos productos",
                                    style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = RojoPulgaTecOscuro)
                                Text(if (viewModel.productos.isEmpty()) "Toca el botón + para crear tu primera publicación."
                                    else "Prueba otra búsqueda o cambia el filtro.", modifier = Modifier.padding(top = 6.dp),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                } else {
                    items(productosVisibles, key = { it.id ?: 0L }) { producto ->
                        ProductoItem(
                            producto = producto,
                            guardando = viewModel.guardando(producto.id),
                            error = viewModel.errorDestacado(producto.id),
                            onEditar = { producto.id?.let(onEditarProducto) },
                            onVerDetalle = { producto.id?.let(onVerDetalle) },
                            onDestacar = { activar -> producto.id?.let { viewModel.gestionarDestacado(it, activar) } }
                        )
                    }
                }
            }
            is MisProductosUiState.Error -> item(span = StaggeredGridItemSpan.FullLine) {
                Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(state.mensaje, color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.SemiBold)
                    Button(onClick = viewModel::cargarProductos, colors = ButtonDefaults.buttonColors(containerColor = RojoPulgaTec)) {
                        Text("Reintentar")
                    }
                }
            }
        }
    }
}

@Composable
private fun ResumenProducto(titulo: String, valor: String, modifier: Modifier, fondo: Color, texto: Color) {
    Surface(modifier, shape = RoundedCornerShape(18.dp), color = fondo) {
        Row(Modifier.padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(valor, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = texto)
            Text(titulo, style = MaterialTheme.typography.labelSmall, color = texto, maxLines = 1)
        }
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ProductoItem(
    producto: ProductoResponse,
    guardando: Boolean,
    error: String?,
    onEditar: () -> Unit,
    onVerDetalle: () -> Unit,
    onDestacar: (Boolean) -> Unit = {}
) {
    var opcionesAbiertas by rememberSaveable(producto.id) { mutableStateOf(false) }
    val fotos = remember(producto.id, producto.imagenUrl, producto.imagenes) {
        (producto.imagenes.orEmpty().ifEmpty { listOfNotNull(producto.imagenUrl) })
            .mapNotNull(ConfiguracionServidor::urlImagen)
            .distinct()
    }
    val pager = rememberPagerState(pageCount = { fotos.size })
    val proporcion = when ((producto.id ?: 0L).rem(3).toInt()) {
        0 -> 0.88f
        1 -> 1.02f
        else -> 1.12f
    }

    Card(
        modifier = Modifier.fillMaxWidth().clickable(enabled = producto.id != null) { onVerDetalle() },
        shape = RoundedCornerShape(26.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
    ) {
        Column(Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
            Box(
                Modifier.fillMaxWidth().aspectRatio(proporcion)
                    .clip(RoundedCornerShape(20.dp))
                    .background(RojoPulgaTecSuave),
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
                        Icon(Icons.Default.Inventory2, contentDescription = null, tint = RojoPulgaTecOscuro, modifier = Modifier.size(30.dp))
                        Text("Sin foto", color = RojoPulgaTecOscuro, style = MaterialTheme.typography.labelSmall)
                    }
                }
                if (!producto.estado.isNullOrBlank()) {
                    Box(Modifier.align(Alignment.TopStart).padding(8.dp)) { InsigniaEstado(producto.estado.orEmpty()) }
                }
                if (producto.esDestacado) {
                    Surface(Modifier.align(Alignment.TopEnd).padding(8.dp), shape = CircleShape, color = RojoPulgaTec) {
                        Icon(Icons.Default.Star, contentDescription = "Producto destacado", tint = Color.White,
                            modifier = Modifier.padding(7.dp).size(18.dp))
                    }
                }
                IconButton(
                    onClick = { opcionesAbiertas = true },
                    enabled = producto.id != null,
                    modifier = Modifier.align(Alignment.BottomEnd).padding(8.dp)
                        .background(Color.White.copy(alpha = 0.94f), CircleShape)
                ) {
                    Icon(Icons.Default.MoreVert, contentDescription = "Más opciones de ${producto.nombre.orEmpty()}", tint = RojoPulgaTecOscuro)
                }
                if (fotos.size > 1) {
                    Surface(Modifier.align(Alignment.BottomStart).padding(8.dp), shape = RoundedCornerShape(50.dp),
                        color = RojoPulgaTecOscuro.copy(alpha = 0.82f)) {
                        Text("${pager.currentPage + 1}/${fotos.size}", color = Color.White,
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp))
                    }
                }
            }

            Text(producto.nombre.orEmpty(), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold,
                color = RojoPulgaTecOscuro, maxLines = 2, overflow = TextOverflow.Ellipsis, minLines = 2)
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("S/ ${producto.precio ?: "0.00"}", style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold, color = PrecioPulgaTec, modifier = Modifier.weight(1f))
                Text("Stock ${producto.stock ?: 0}", style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (producto.esDestacado) InsigniaDestacado()
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                OutlinedButton(onClick = onVerDetalle, enabled = producto.id != null,
                    modifier = Modifier.weight(1f), contentPadding = PaddingValues(horizontal = 5.dp, vertical = 9.dp),
                    shape = RoundedCornerShape(14.dp)) { Text("Ver") }
                Button(onClick = onEditar, enabled = producto.id != null,
                    modifier = Modifier.weight(1f), contentPadding = PaddingValues(horizontal = 5.dp, vertical = 9.dp),
                    shape = RoundedCornerShape(14.dp), colors = ButtonDefaults.buttonColors(containerColor = RojoPulgaTec)) {
                    Text("Editar", maxLines = 1)
                }
            }
            if (guardando) Text("Guardando destacado…", style = MaterialTheme.typography.bodySmall, color = RojoPulgaTecOscuro)
            if (error != null) Text(error, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }
    }

    if (opcionesAbiertas) {
        ModalBottomSheet(onDismissRequest = { opcionesAbiertas = false }) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(producto.nombre.orEmpty(), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold,
                    color = RojoPulgaTecOscuro)
                Text("S/ ${producto.precio ?: "0.00"} · Stock: ${producto.stock ?: 0}",
                    style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                HorizontalDivider(Modifier.padding(vertical = 4.dp))
                Button(onClick = { opcionesAbiertas = false; onEditar() }, modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp), colors = ButtonDefaults.buttonColors(containerColor = RojoPulgaTec)) {
                    Text("Editar publicación")
                }
                OutlinedButton(onClick = { opcionesAbiertas = false; onDestacar(!producto.esDestacado) },
                    enabled = !guardando, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
                    Text(if (producto.esDestacado) "Quitar destacado" else "Destacar con Premium")
                }
                if (guardando) LinearProgressIndicator(Modifier.fillMaxWidth(), color = RojoPulgaTec)
                if (error != null) Text(error, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}
