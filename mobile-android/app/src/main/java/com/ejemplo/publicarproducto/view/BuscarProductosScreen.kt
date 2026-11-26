package com.ejemplo.publicarproducto.view

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalContext
import androidx.paging.LoadState
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.ejemplo.publicarproducto.R
import com.ejemplo.publicarproducto.model.ProductoResponse
import com.ejemplo.publicarproducto.model.repository.FiltrosCatalogo
import com.ejemplo.publicarproducto.model.remote.ConfiguracionServidor
import com.ejemplo.publicarproducto.viewmodel.*
import com.ejemplo.publicarproducto.view.components.AnimacionCorazonPulga
import java.math.BigDecimal

/** Catálogo: búsqueda fija y un único scroll para la promoción y los productos. */
@Composable
@OptIn(ExperimentalMaterial3Api::class)
fun BuscarProductosScreen(
    modifier: Modifier = Modifier,
    viewModel: BuscarProductosViewModel = viewModel(),
    onSeleccionarProducto: (Long) -> Unit = {},
    puedeGuardarFavoritos: Boolean = false,
    onAbrirNotificaciones: () -> Unit = {}
) {
    var mostrarFiltros by rememberSaveable { mutableStateOf(false) }
    var categoriaFiltro by rememberSaveable { mutableStateOf("") }
    var precioMinFiltro by rememberSaveable { mutableStateOf("") }
    var precioMaxFiltro by rememberSaveable { mutableStateOf("") }
    var ordenFiltro by rememberSaveable { mutableStateOf("") }
    var mostrarFavoritos by rememberSaveable { mutableStateOf(false) }
    val catalogoPaginado = if (!mostrarFavoritos && viewModel.nombre.isBlank()) {
        viewModel.catalogoPaginado.collectAsLazyPagingItems()
    } else null
    val teclado = LocalSoftwareKeyboardController.current
    val buscar = {
        viewModel.buscarProductos()
        teclado?.hide()
        Unit
    }
    LaunchedEffect(puedeGuardarFavoritos) {
        if (puedeGuardarFavoritos) viewModel.cargarFavoritos()
    }

    BoxWithConstraints(modifier.fillMaxSize()) {
        val columnas = if (maxWidth < 340.dp) StaggeredGridCells.Fixed(1) else StaggeredGridCells.Adaptive(156.dp)
        Column(Modifier.fillMaxSize()) {
            if (!mostrarFavoritos) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = viewModel.nombre,
                        onValueChange = viewModel::cambiarNombre,
                        placeholder = { Text("Buscar productos", maxLines = 1) },
                        singleLine = true,
                        trailingIcon = {
                            IconButton(onClick = buscar) { Icon(Icons.Default.Search, "Buscar") }
                        },
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { buscar() }),
                        shape = MaterialTheme.shapes.large,
                        modifier = Modifier.weight(1f)
                    )
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                    ) {
                        IconButton(
                            onClick = onAbrirNotificaciones,
                            modifier = Modifier.size(56.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Notifications,
                                contentDescription = "Notificaciones",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    if (mostrarFavoritos) "Mis favoritos" else "Catálogo",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                if (puedeGuardarFavoritos) {
                    TextButton(onClick = {
                        mostrarFavoritos = !mostrarFavoritos
                        if (mostrarFavoritos) viewModel.cargarFavoritos()
                    }) {
                        Text(if (mostrarFavoritos) "Ver catálogo" else "Favoritos (${viewModel.favoritos.size})")
                    }
                }
                if (!mostrarFavoritos) {
                    TextButton(onClick = { mostrarFiltros = true }) {
                        Icon(Icons.Default.FilterList, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text("Filtros")
                    }
                }
            }

            val estadoCatalogo = catalogoPaginado?.loadState
            val refrescando = if (catalogoPaginado != null) {
                estadoCatalogo?.refresh is LoadState.Loading
            } else if (mostrarFavoritos) viewModel.cargandoFavoritos
            else viewModel.uiState == BuscarProductosUiState.Loading

            PullToRefreshBox(
                isRefreshing = refrescando,
                onRefresh = {
                    when {
                        catalogoPaginado != null -> catalogoPaginado.refresh()
                        mostrarFavoritos -> viewModel.cargarFavoritos()
                        else -> viewModel.buscarProductos()
                    }
                },
                modifier = Modifier.weight(1f).fillMaxWidth()
            ) {
            LazyVerticalStaggeredGrid(
                columns = columnas,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalItemSpacing = 12.dp
            ) {
                if (!mostrarFavoritos && viewModel.nombre.isBlank()) {
                    item(key = "comunidad", span = StaggeredGridItemSpan.FullLine) {
                        CarruselInicio()
                    }
                }
                if (puedeGuardarFavoritos) {
                    viewModel.avisoFavorito?.let { aviso ->
                        item(key = "aviso-favorito", span = StaggeredGridItemSpan.FullLine) {
                            Text(aviso, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
                if (mostrarFavoritos) {
                    when {
                        viewModel.cargandoFavoritos -> item(span = StaggeredGridItemSpan.FullLine) { CargandoCatalogo() }
                        viewModel.errorFavoritos != null -> item(span = StaggeredGridItemSpan.FullLine) {
                            Text(viewModel.errorFavoritos.orEmpty(), color = MaterialTheme.colorScheme.error)
                        }
                        viewModel.favoritos.isEmpty() -> item(span = StaggeredGridItemSpan.FullLine) {
                            Text("Aún no has guardado productos como favoritos.")
                        }
                        else -> items(viewModel.favoritos, key = { "fav-${it.id ?: 0L}" }) { producto ->
                            TarjetaProductoListado(producto, onSeleccionarProducto, true, true,
                                viewModel.idQuitandoFavorito == producto.id,
                                viewModel::agregarFavorito, viewModel::quitarFavorito)
                        }
                    }
                } else if (viewModel.nombre.isBlank()) {
                    val itemsPagina = catalogoPaginado
                    when (val refresh = estadoCatalogo?.refresh) {
                        is LoadState.Error -> item(span = StaggeredGridItemSpan.FullLine) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth().padding(20.dp)) {
                                Text("No se pudo cargar el catálogo.", color = MaterialTheme.colorScheme.error)
                                TextButton(onClick = { itemsPagina?.retry() }) { Text("Reintentar") }
                            }
                        }
                        LoadState.Loading -> if (itemsPagina?.itemCount == 0) {
                            item(span = StaggeredGridItemSpan.FullLine) { CargandoCatalogo() }
                        }
                        else -> Unit
                    }
                    if (itemsPagina != null) {
                        item(key = "resultados-paginados", span = StaggeredGridItemSpan.FullLine) {
                            Text("${itemsPagina.itemCount} productos cargados", style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        items(itemsPagina.itemCount, key = { index -> "catalogo-${itemsPagina.peek(index)?.id ?: index}" }) { index ->
                            itemsPagina[index]?.let { producto ->
                                TarjetaProductoListado(producto, onSeleccionarProducto, puedeGuardarFavoritos,
                                    producto.id != null && viewModel.favoritos.any { it.id == producto.id },
                                    viewModel.idGuardandoFavorito == producto.id || viewModel.idQuitandoFavorito == producto.id,
                                    viewModel::agregarFavorito, viewModel::quitarFavorito)
                            }
                        }
                        when (val append = itemsPagina.loadState.append) {
                            LoadState.Loading -> item(span = StaggeredGridItemSpan.FullLine) { CargandoCatalogo() }
                            is LoadState.Error -> item(span = StaggeredGridItemSpan.FullLine) {
                                TextButton(onClick = { itemsPagina.retry() }, modifier = Modifier.fillMaxWidth()) { Text("Cargar más") }
                            }
                            else -> Unit
                        }
                    }
                } else {
                    when (val estado = viewModel.uiState) {
                        BuscarProductosUiState.Initial -> Unit
                        BuscarProductosUiState.Loading -> item(span = StaggeredGridItemSpan.FullLine) { CargandoCatalogo() }
                        is BuscarProductosUiState.Error -> item(span = StaggeredGridItemSpan.FullLine) {
                            Text(estado.mensaje, color = MaterialTheme.colorScheme.error)
                        }
                        BuscarProductosUiState.Success -> {
                            item(key = "resultados", span = StaggeredGridItemSpan.FullLine) {
                                Text(if (viewModel.productos.isEmpty()) "No se encontraron productos disponibles."
                                    else "${viewModel.productos.size} productos", style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            items(viewModel.productos, key = { "producto-${it.id ?: 0L}" }) { producto ->
                                TarjetaProductoListado(producto, onSeleccionarProducto, puedeGuardarFavoritos,
                                    producto.id != null && viewModel.favoritos.any { it.id == producto.id },
                                    viewModel.idGuardandoFavorito == producto.id || viewModel.idQuitandoFavorito == producto.id,
                                    viewModel::agregarFavorito, viewModel::quitarFavorito)
                            }
                            val termino = viewModel.terminoRecomendaciones
                            if (viewModel.nombre.trim().isNotBlank() && termino.isNotBlank()) {
                                item(key = "recomendaciones", span = StaggeredGridItemSpan.FullLine) {
                                    Text("Recomendaciones para “$termino”", style = MaterialTheme.typography.titleMedium)
                                }
                                when (val recomendaciones = viewModel.uiStateRecomendaciones) {
                                    RecomendacionesUiState.Initial -> Unit
                                    RecomendacionesUiState.Loading -> item(span = StaggeredGridItemSpan.FullLine) { Text("Buscando recomendaciones...") }
                                    is RecomendacionesUiState.Error -> item(span = StaggeredGridItemSpan.FullLine) {
                                        Text(recomendaciones.mensaje, color = MaterialTheme.colorScheme.error)
                                    }
                                    RecomendacionesUiState.Success -> {
                                        if (viewModel.recomendacionesVisibles.isEmpty()) {
                                            item(span = StaggeredGridItemSpan.FullLine) { Text("No hay recomendaciones relacionadas con esta búsqueda.") }
                                        }
                                        items(viewModel.recomendacionesVisibles, key = { "rec-${it.id ?: 0L}" }) { producto ->
                                            TarjetaProductoListado(producto, onSeleccionarProducto, puedeGuardarFavoritos,
                                                producto.id != null && viewModel.favoritos.any { it.id == producto.id },
                                                viewModel.idGuardandoFavorito == producto.id || viewModel.idQuitandoFavorito == producto.id,
                                                viewModel::agregarFavorito, viewModel::quitarFavorito)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            }
        }
    }

    if (mostrarFiltros) {
        val min = precioMinFiltro.trim().takeIf(String::isNotEmpty)?.toBigDecimalOrNull()
        val max = precioMaxFiltro.trim().takeIf(String::isNotEmpty)?.toBigDecimalOrNull()
        val errorPrecio = (precioMinFiltro.isNotBlank() && min == null) ||
            (precioMaxFiltro.isNotBlank() && max == null) || (min != null && max != null && min > max)
        ModalBottomSheet(onDismissRequest = { mostrarFiltros = false }) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 28.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Filtrar catálogo", style = MaterialTheme.typography.headlineSmall)
                OutlinedTextField(
                    value = categoriaFiltro,
                    onValueChange = { categoriaFiltro = it },
                    label = { Text("Categoría (opcional)") }, singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = precioMinFiltro, onValueChange = { precioMinFiltro = it },
                        label = { Text("Precio mínimo") }, singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = precioMaxFiltro, onValueChange = { precioMaxFiltro = it },
                        label = { Text("Precio máximo") }, singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                }
                Text("Ordenar por", style = MaterialTheme.typography.titleSmall)
                listOf("" to "Destacados", "precio_asc" to "Menor precio", "precio_desc" to "Mayor precio", "nombre_asc" to "Nombre A-Z").forEach { (valor, etiqueta) ->
                    FilterChip(selected = ordenFiltro == valor, onClick = { ordenFiltro = valor }, label = { Text(etiqueta) })
                }
                if (errorPrecio) Text("Revisa los precios: deben ser números y el mínimo no puede superar al máximo.", color = MaterialTheme.colorScheme.error)
                Button(
                    onClick = {
                        viewModel.aplicarFiltrosCatalogo(FiltrosCatalogo(
                            sort = ordenFiltro.takeIf(String::isNotBlank),
                            categoria = categoriaFiltro.trim().takeIf(String::isNotBlank),
                            precioMin = min,
                            precioMax = max
                        ))
                        if (viewModel.nombre.isNotBlank()) viewModel.cambiarOrden(ordenFiltro)
                        mostrarFiltros = false
                    },
                    enabled = !errorPrecio,
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Aplicar filtros") }
                TextButton(onClick = {
                    categoriaFiltro = ""; precioMinFiltro = ""; precioMaxFiltro = ""; ordenFiltro = ""
                    viewModel.aplicarFiltrosCatalogo(FiltrosCatalogo())
                    mostrarFiltros = false
                }, modifier = Modifier.fillMaxWidth()) { Text("Limpiar filtros") }
            }
        }
    }
}

@Composable
private fun CargandoCatalogo() {
    Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
        AnimacionCorazonPulga(Modifier.size(64.dp), repetir = true)
    }
}

/** La tarjeta conserva los mismos eventos de detalle y favoritos. */
@Composable
private fun TarjetaProductoListado(
    producto: ProductoResponse,
    onSeleccionarProducto: (Long) -> Unit,
    puedeGuardarFavoritos: Boolean,
    esFavorito: Boolean,
    guardando: Boolean,
    onGuardarFavorito: (ProductoResponse) -> Unit,
    onQuitarFavorito: (ProductoResponse) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable(enabled = producto.id != null) { producto.id?.let(onSeleccionarProducto) },
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            val imagenes = remember(producto.id, producto.imagenUrl, producto.imagenes) {
                (producto.imagenes.orEmpty().ifEmpty { listOfNotNull(producto.imagenUrl) })
                    .mapNotNull(ConfiguracionServidor::urlImagen)
                    .distinct()
            }
            val pagerState = rememberPagerState(pageCount = { imagenes.size })
            val proporcionImagen = when ((producto.id ?: 0L).rem(3).toInt()) {
                0 -> 0.82f
                1 -> 0.96f
                else -> 1.12f
            }
            Box(
                Modifier.fillMaxWidth().aspectRatio(proporcionImagen)
                    .background(MaterialTheme.colorScheme.tertiaryContainer, MaterialTheme.shapes.large),
                contentAlignment = Alignment.Center
            ) {
                if (imagenes.isNotEmpty()) {
                    HorizontalPager(state = pagerState, modifier = Modifier.fillMaxSize()) { pagina ->
                        AsyncImage(model = ImageRequest.Builder(LocalContext.current).data(imagenes[pagina]).crossfade(true).build(), contentDescription = producto.nombre,
                            contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                    }
                } else {
                    Text("Sin imagen", style = MaterialTheme.typography.labelSmall)
                }
                if (imagenes.size > 1) {
                    Text("${pagerState.currentPage + 1}/${imagenes.size}",
                        modifier = Modifier.align(Alignment.BottomEnd).padding(8.dp)
                            .background(MaterialTheme.colorScheme.secondary.copy(alpha = 0.75f), MaterialTheme.shapes.small)
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        color = MaterialTheme.colorScheme.onSecondary,
                        style = MaterialTheme.typography.labelSmall)
                }
            }
            Text(producto.nombre.orEmpty(), style = MaterialTheme.typography.bodyMedium,
                minLines = 2, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text("S/ ${producto.precio ?: "0.00"}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            if (producto.esDestacado) {
                Text("★ Destacado", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            }
            if (!producto.estado.isNullOrBlank()) {
                Text(producto.estado.orEmpty(), style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (puedeGuardarFavoritos) {
                TextButton(
                    onClick = { if (esFavorito) onQuitarFavorito(producto) else onGuardarFavorito(producto) },
                    enabled = !guardando,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (esFavorito) AnimacionCorazonPulga(Modifier.size(30.dp))
                        Text(
                            if (guardando) "Guardando..." else if (esFavorito) "Guardado · Quitar" else "♡ Favorito",
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CarruselInicio() {
    val mensajes = listOf(
        "Tecnología para tu día a día" to "Compra y vende productos en tu comunidad.",
        "Descubre algo nuevo" to "Explora artículos disponibles y encuentra lo que buscas.",
        "Guarda tus favoritos" to "Ten tus productos preferidos siempre a la mano."
    )
    val pager = rememberPagerState(pageCount = { mensajes.size })
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        HorizontalPager(state = pager, pageSpacing = 10.dp) { page ->
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondary),
                shape = MaterialTheme.shapes.extraLarge,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(mensajes[page].first, style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSecondary)
                        Text(mensajes[page].second, style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondary.copy(alpha = 0.82f))
                    }
                    Image(painterResource(R.drawable.hero_pulgatec), null,
                        modifier = Modifier.size(76.dp), contentScale = ContentScale.Fit)
                }
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
            repeat(mensajes.size) { index ->
                Box(
                    Modifier.padding(horizontal = 3.dp).size(if (pager.currentPage == index) 16.dp else 6.dp, 6.dp)
                        .background(
                            if (pager.currentPage == index) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.outlineVariant,
                            MaterialTheme.shapes.small
                        )
                )
            }
        }
    }
}


