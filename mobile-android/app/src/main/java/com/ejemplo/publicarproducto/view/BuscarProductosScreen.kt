package com.ejemplo.publicarproducto.view

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.core.tween
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.togetherWith
import androidx.compose.animation.animateContentSize
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items as lazyListItems
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Computer
import androidx.compose.material.icons.filled.DevicesOther
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Style
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.focus.onFocusChanged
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
import com.ejemplo.publicarproducto.view.theme.AzulNocheTecsup
import com.ejemplo.publicarproducto.view.theme.FondoNeutro
import com.ejemplo.publicarproducto.view.theme.TurquesaTecsup
import com.ejemplo.publicarproducto.viewmodel.*
import java.math.BigDecimal
import java.text.Normalizer
import kotlin.math.sign
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.delay

/** Catálogo: el encabezado se recoge al avanzar y reaparece al volver hacia arriba. */
@Composable
@OptIn(ExperimentalMaterial3Api::class)
fun BuscarProductosScreen(
    modifier: Modifier = Modifier,
    viewModel: BuscarProductosViewModel = viewModel(),
    usuarioId: Long? = null,
    onSeleccionarProducto: (Long) -> Unit = {},
    puedeGuardarFavoritos: Boolean = false,
    onAbrirNotificaciones: () -> Unit = {},
    onAbrirPerfil: () -> Unit = {}
) {
    var mostrarFiltros by rememberSaveable { mutableStateOf(false) }
    var categoriaFiltro by rememberSaveable { mutableStateOf("") }
    var precioMinFiltro by rememberSaveable { mutableStateOf("") }
    var precioMaxFiltro by rememberSaveable { mutableStateOf("") }
    var ordenFiltro by rememberSaveable { mutableStateOf("") }
    var vendedorFiltroId by rememberSaveable { mutableStateOf<Long?>(null) }
    var vendedorFiltroNombre by rememberSaveable { mutableStateOf<String?>(null) }
    var mostrarFavoritos by rememberSaveable { mutableStateOf(false) }
    var busquedaActiva by rememberSaveable { mutableStateOf(false) }
    var historialBusqueda by rememberSaveable { mutableStateOf("") }
    var idsVistos by rememberSaveable { mutableStateOf("") }
    val teclado = LocalSoftwareKeyboardController.current
    val perfilViewModel: PerfilViewModel = viewModel()
    LaunchedEffect(usuarioId) { viewModel.establecerVendedorExcluido(usuarioId) }
    LaunchedEffect(Unit) {
        if (perfilViewModel.estado !is PerfilUiState.Exito) perfilViewModel.cargarPerfil()
    }
    val inicialUsuario = (perfilViewModel.estado as? PerfilUiState.Exito)?.perfil?.let { perfil ->
        perfil.nombre?.trim()?.firstOrNull()?.uppercaseChar()
            ?: perfil.correo.trim().firstOrNull()?.uppercaseChar()
    } ?: 'U'
    BackHandler(enabled = mostrarFavoritos) { mostrarFavoritos = false }
    val foco = LocalFocusManager.current
    BackHandler(enabled = busquedaActiva) {
        busquedaActiva = false
        foco.clearFocus()
        teclado?.hide()
    }
    val catalogoPaginado = if (!mostrarFavoritos) {
        viewModel.catalogoPaginado.collectAsLazyPagingItems()
    } else null
    val buscar = {
        viewModel.nombre.trim().takeIf(String::isNotEmpty)?.let { termino ->
            historialBusqueda = (listOf(termino) + historialBusqueda.split("|").filter(String::isNotBlank))
                .distinct().take(6).joinToString("|")
        }
        busquedaActiva = false
        foco.clearFocus()
        viewModel.buscarProductos()
        teclado?.hide()
        Unit
    }
    val filtrarPorVendedor: (Long, String) -> Unit = { id, nombre ->
        vendedorFiltroId = id
        vendedorFiltroNombre = nombre
        mostrarFavoritos = false
        viewModel.cambiarNombre("")
        viewModel.aplicarFiltrosCatalogo(FiltrosCatalogo(
            sort = ordenFiltro.takeIf(String::isNotBlank),
            categoria = categoriaFiltro.trim().takeIf(String::isNotBlank),
            precioMin = precioMinFiltro.trim().toBigDecimalOrNull(),
            precioMax = precioMaxFiltro.trim().toBigDecimalOrNull(),
            vendedorId = id
        ))
    }
    LaunchedEffect(puedeGuardarFavoritos) {
        if (puedeGuardarFavoritos) viewModel.cargarFavoritos()
    }
    val estadoScrollCatalogo = rememberLazyStaggeredGridState()
    val estadoScrollFavoritos = rememberLazyStaggeredGridState()
    val estadoCatalogoScroll = if (mostrarFavoritos) estadoScrollFavoritos else estadoScrollCatalogo
    val favoritosVisibles = viewModel.favoritos.filterNot { usuarioId != null && it.vendedorId == usuarioId }
    val productosBusquedaVisibles = viewModel.productos.filterNot { usuarioId != null && it.vendedorId == usuarioId }
    val recomendacionesVisibles = viewModel.recomendacionesVisibles.filterNot { usuarioId != null && it.vendedorId == usuarioId }
    val idsFavoritos = remember(favoritosVisibles) { favoritosVisibles.mapNotNull { it.id }.toSet() }
    val productosCargados = catalogoPaginado?.itemSnapshotList?.items.orEmpty()
    val categoriasDisponibles = remember(productosCargados) {
        productosCargados.mapNotNull { it.categoria?.trim()?.takeIf(String::isNotEmpty) }
            .distinctBy(::claveCategoria).take(10)
    }
    val productosVistos = remember(idsVistos, productosCargados) {
        val ids = idsVistos.split(",").mapNotNull(String::toLongOrNull)
        ids.mapNotNull { id -> productosCargados.firstOrNull { it.id == id } }
    }
    val seleccionarProducto: (Long) -> Unit = { id ->
        idsVistos = (listOf(id.toString()) + idsVistos.split(",").filter(String::isNotBlank))
            .distinct().take(12).joinToString(",")
        busquedaActiva = false
        foco.clearFocus()
        onSeleccionarProducto(id)
    }
    val estadoMensajes = remember { SnackbarHostState() }
    val densidad = LocalDensity.current
    val umbralDireccionPx = with(densidad) { 56.dp.toPx() }
    var encabezadoVisible by rememberSaveable { mutableStateOf(true) }
    LaunchedEffect(mostrarFavoritos) { encabezadoVisible = true }
    LaunchedEffect(estadoCatalogoScroll, mostrarFavoritos, umbralDireccionPx) {
        var anterior = estadoCatalogoScroll.firstVisibleItemIndex to estadoCatalogoScroll.firstVisibleItemScrollOffset
        var desplazamientoAcumulado = 0f
        snapshotFlow {
            estadoCatalogoScroll.firstVisibleItemIndex to estadoCatalogoScroll.firstVisibleItemScrollOffset
        }.collect { actual ->
            val delta = if (actual.first == anterior.first) {
                (actual.second - anterior.second).toFloat()
            } else {
                (actual.first - anterior.first) * umbralDireccionPx
            }
            if (actual.first == 0 && actual.second == 0) {
                encabezadoVisible = true
                desplazamientoAcumulado = 0f
            } else if (delta != 0f) {
                desplazamientoAcumulado = if (delta.sign == desplazamientoAcumulado.sign) {
                    desplazamientoAcumulado + delta
                } else delta
                if (desplazamientoAcumulado >= umbralDireccionPx) encabezadoVisible = false
                else if (desplazamientoAcumulado <= -umbralDireccionPx) encabezadoVisible = true
            }
            anterior = actual
        }
    }
    LaunchedEffect(viewModel.avisoFavorito) {
        viewModel.avisoFavorito?.let { estadoMensajes.showSnackbar(it) }
    }

    BoxWithConstraints(modifier.fillMaxSize()) {
        val columnas = when {
            mostrarFavoritos -> StaggeredGridCells.Fixed(1)
            maxWidth < 340.dp -> StaggeredGridCells.Fixed(1)
            else -> StaggeredGridCells.Adaptive(156.dp)
        }
        if (!mostrarFavoritos && !busquedaActiva) {
            Canvas(Modifier.matchParentSize()) {
                drawRect(FondoNeutro)
                val tercioPantalla = size.height * 0.35f
                val curva = Path().apply {
                    moveTo(0f, 0f)
                    lineTo(size.width, 0f)
                    lineTo(size.width, tercioPantalla * 0.60f)
                    cubicTo(
                        size.width, tercioPantalla * 1.15f,
                        0f, tercioPantalla * 1.15f,
                        0f, tercioPantalla * 0.60f
                    )
                    close()
                }
                drawPath(
                    path = curva,
                    brush = Brush.verticalGradient(
                        colorStops = arrayOf(
                            0f to AzulNocheTecsup.copy(alpha = 0.18f),
                            0.42f to TurquesaTecsup.copy(alpha = 0.24f),
                            1f to Color.Transparent
                        ),
                        startY = 0f,
                        endY = tercioPantalla * 1.08f
                    )
                )
            }
        }
        Column(Modifier.fillMaxSize()) {
            AnimatedVisibility(
                visible = encabezadoVisible,
                enter = expandVertically(expandFrom = Alignment.Top, animationSpec = tween(220)) + fadeIn(tween(160)),
                exit = shrinkVertically(shrinkTowards = Alignment.Top, animationSpec = tween(180)) + fadeOut(tween(140)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.fillMaxWidth().animateContentSize(animationSpec = tween(180))) {
                    if (!mostrarFavoritos) {
                        Row(
                            modifier = Modifier.fillMaxWidth().background(TurquesaTecsup).padding(horizontal = 12.dp, vertical = 7.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (busquedaActiva) {
                                IconButton(onClick = {
                                    busquedaActiva = false
                                    foco.clearFocus()
                                    teclado?.hide()
                                }, modifier = Modifier.size(40.dp)) {
                                    Icon(Icons.AutoMirrored.Filled.ArrowBack, "Volver a explorar", tint = com.ejemplo.publicarproducto.view.theme.GrafitoPulgaTec)
                                }
                            } else {
                                Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surface,
                                    modifier = Modifier.size(38.dp).clickable(onClick = onAbrirPerfil)) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(inicialUsuario.toString(), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold,
                                            color = AzulNocheTecsup)
                                    }
                                }
                            }
                            OutlinedTextField(
                                value = viewModel.nombre,
                                onValueChange = viewModel::cambiarNombre,
                                placeholder = { Text("Buscar en PulgaTec", maxLines = 1) },
                                singleLine = true,
                                trailingIcon = {
                                    IconButton(onClick = {
                                        if (viewModel.nombre.isBlank()) buscar()
                                        else viewModel.cambiarNombre("")
                                    }) {
                                        Icon(if (viewModel.nombre.isBlank()) Icons.Default.Search else Icons.Default.Close,
                                            if (viewModel.nombre.isBlank()) "Buscar" else "Limpiar búsqueda")
                                    }
                                },
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                keyboardActions = KeyboardActions(onSearch = { buscar() }),
                                shape = CircleShape,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                                    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                                    focusedBorderColor = MaterialTheme.colorScheme.surface,
                                    unfocusedBorderColor = MaterialTheme.colorScheme.surface,
                                    focusedTextColor = MaterialTheme.colorScheme.onSurface,
                                    unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                                    cursorColor = MaterialTheme.colorScheme.primary
                                ),
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                    .onFocusChanged { if (it.isFocused) busquedaActiva = true }
                            )
                            if (!busquedaActiva) {
                                IconButton(onClick = onAbrirNotificaciones, modifier = Modifier.size(42.dp)) {
                                    Icon(Icons.Default.Notifications, contentDescription = "Notificaciones",
                                        tint = Color.White)
                                }
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth().background(com.ejemplo.publicarproducto.view.theme.FondoNeutro)
                                .padding(horizontal = 8.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(onClick = { mostrarFavoritos = false }, modifier = Modifier.size(42.dp)) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver al catálogo",
                                    tint = com.ejemplo.publicarproducto.view.theme.GrafitoPulgaTec)
                            }
                            Column(Modifier.weight(1f)) {
                                Text("Favoritos", style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.SemiBold, color = com.ejemplo.publicarproducto.view.theme.GrafitoPulgaTec)
                                Text("${favoritosVisibles.size} productos guardados", style = MaterialTheme.typography.labelSmall,
                                    color = com.ejemplo.publicarproducto.view.theme.GrisTexto)
                            }
                            Icon(Icons.Default.Favorite, contentDescription = null, tint = com.ejemplo.publicarproducto.view.theme.RojoCorazon)
                        }
                    }

                    if (!mostrarFavoritos && !busquedaActiva) {
                        Row(Modifier.fillMaxWidth().padding(start = 12.dp, end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            LazyRow(Modifier.weight(1f), contentPadding = PaddingValues(end = 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(22.dp)) {
                                item(key = "todo") {
                                    Column(Modifier.clickable {
                                        categoriaFiltro = ""
                                        viewModel.aplicarFiltrosCatalogo(FiltrosCatalogo(vendedorId = vendedorFiltroId))
                                    }, horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text("Todo", Modifier.padding(vertical = 10.dp), style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold)
                                        Box(Modifier.width(32.dp).height(3.dp).clip(CircleShape)
                                            .background(if (categoriaFiltro.isBlank()) MaterialTheme.colorScheme.onSecondary else Color.Transparent))
                                    }
                                }
                                lazyListItems(categoriasDisponibles, key = { "cat-${it.lowercase()}" }) { categoria ->
                                    Column(Modifier.clickable {
                                        categoriaFiltro = categoria
                                        viewModel.aplicarFiltrosCatalogo(FiltrosCatalogo(categoria = categoria, vendedorId = vendedorFiltroId))
                                    }, horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(etiquetaCategoria(categoria), Modifier.padding(vertical = 10.dp), maxLines = 1,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = if (categoriaFiltro.equals(categoria, true)) FontWeight.SemiBold else FontWeight.Normal)
                                        Box(Modifier.width(32.dp).height(3.dp).clip(CircleShape)
                                            .background(if (categoriaFiltro.equals(categoria, true)) MaterialTheme.colorScheme.onSecondary else Color.Transparent))
                                    }
                                }
                            }
                            IconButton(onClick = { mostrarFiltros = true }, modifier = Modifier.size(42.dp)) {
                                Icon(Icons.Default.FilterList, contentDescription = "Filtrar productos", tint = MaterialTheme.colorScheme.onSecondary)
                            }
                            if (puedeGuardarFavoritos) IconButton(onClick = {
                                mostrarFavoritos = true
                                viewModel.cargarFavoritos()
                            }, modifier = Modifier.size(42.dp)) {
                                Icon(Icons.Default.FavoriteBorder, contentDescription = "Ver favoritos", tint = com.ejemplo.publicarproducto.view.theme.RojoCorazon)
                            }
                        }
                    }
                }
            }

            if (busquedaActiva && viewModel.nombre.isBlank()) {
                Column(
                    Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)
                        .verticalScroll(rememberScrollState()).padding(top = 16.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    Text("¿Qué estás buscando?", Modifier.padding(horizontal = 16.dp),
                        style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                    val sugerencias = (historialBusqueda.split("|").filter(String::isNotBlank) + categoriasDisponibles)
                        .distinctBy(String::lowercase).take(12)
                    if (sugerencias.isNotEmpty()) {
                        LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            lazyListItems(sugerencias) { sugerencia ->
                                SuggestionChip(
                                    onClick = {
                                        viewModel.cambiarNombre(sugerencia)
                                        buscar()
                                    },
                                    label = { Text(sugerencia, maxLines = 1) },
                                    shape = CircleShape,
                                    colors = SuggestionChipDefaults.suggestionChipColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                                )
                            }
                        }
                    } else {
                        Text("Busca productos por nombre o categoría.", Modifier.padding(horizontal = 16.dp),
                            style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (productosVistos.isNotEmpty()) {
                        SeccionProductosHorizontal("Recién vistos", productosVistos, puedeGuardarFavoritos,
                            idsFavoritos, viewModel, seleccionarProducto, filtrarPorVendedor)
                    }
                    SeccionProductosHorizontal("Te puede interesar", productosCargados.take(10), puedeGuardarFavoritos,
                        idsFavoritos, viewModel, seleccionarProducto, filtrarPorVendedor)
                    if (favoritosVisibles.isNotEmpty()) {
                        SeccionProductosHorizontal("Tus favoritos", favoritosVisibles.take(10), true,
                            idsFavoritos, viewModel, seleccionarProducto, filtrarPorVendedor)
                    }
                }
            } else {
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
                state = estadoCatalogoScroll,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalItemSpacing = 12.dp
            ) {
                if (mostrarFavoritos) {
                    when {
                        viewModel.cargandoFavoritos -> item(span = StaggeredGridItemSpan.FullLine) { CargandoCatalogo() }
                        viewModel.errorFavoritos != null -> item(span = StaggeredGridItemSpan.FullLine) {
                            Text(viewModel.errorFavoritos.orEmpty(), color = MaterialTheme.colorScheme.error)
                        }
                        favoritosVisibles.isEmpty() -> item(span = StaggeredGridItemSpan.FullLine) {
                            Text("Aún no has guardado productos como favoritos.")
                        }
                        else -> {
                            items(favoritosVisibles, key = { "fav-${it.id ?: 0L}" }) { producto ->
                                FilaFavorito(
                                    producto = producto,
                                    quitando = viewModel.idQuitandoFavorito == producto.id,
                                    onAbrir = { producto.id?.let(onSeleccionarProducto) },
                                    onQuitar = { viewModel.quitarFavorito(producto) },
                                    modifier = Modifier.animateItem(fadeInSpec = tween(150), fadeOutSpec = tween(100), placementSpec = tween(170))
                                )
                            }
                            val sugeridos = productosCargados.filter { it.id == null || it.id !in idsFavoritos }.take(8)
                            if (sugeridos.isNotEmpty()) {
                                item(key = "sugerencias-favoritos", span = StaggeredGridItemSpan.FullLine) {
                                    SeccionProductosHorizontal("También te puede interesar", sugeridos, true,
                                        idsFavoritos, viewModel, seleccionarProducto, filtrarPorVendedor)
                                }
                            }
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
                        item(key = "banner-pulgatec", span = StaggeredGridItemSpan.FullLine) { BannerPulgaTec() }
                        item(key = "resultados-paginados", span = StaggeredGridItemSpan.FullLine) {
                            Row(Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 2.dp),
                                horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(vendedorFiltroNombre?.let { "Productos de $it" } ?: "Productos disponibles",
                                    modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                if (vendedorFiltroId != null) {
                                    IconButton(onClick = {
                                        vendedorFiltroId = null
                                        vendedorFiltroNombre = null
                                        viewModel.aplicarFiltrosCatalogo(FiltrosCatalogo(
                                            sort = ordenFiltro.takeIf(String::isNotBlank),
                                            categoria = categoriaFiltro.trim().takeIf(String::isNotBlank),
                                            precioMin = precioMinFiltro.trim().toBigDecimalOrNull(),
                                            precioMax = precioMaxFiltro.trim().toBigDecimalOrNull()
                                        ))
                                    }, modifier = Modifier.size(34.dp)) {
                                        Icon(Icons.Default.Close, contentDescription = "Quitar filtro de vendedor")
                                    }
                                }
                                Text("${itemsPagina.itemCount} artículos", style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        items((0 until itemsPagina.itemCount).toList(), key = { index ->
                            "catalogo-$index"
                        }) { index ->
                            itemsPagina[index]?.let { producto ->
                                if (usuarioId == null || producto.vendedorId != usuarioId) {
                                    TarjetaProductoListado(producto, seleccionarProducto, puedeGuardarFavoritos,
                                        producto.id != null && producto.id in idsFavoritos,
                                        viewModel.idGuardandoFavorito == producto.id || viewModel.idQuitandoFavorito == producto.id,
                                        viewModel::agregarFavorito, viewModel::quitarFavorito,
                                        Modifier, filtrarPorVendedor)
                                }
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
                                Text(if (productosBusquedaVisibles.isEmpty()) "No se encontraron productos disponibles."
                                    else "${productosBusquedaVisibles.size} productos", style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            items(productosBusquedaVisibles, key = { "producto-${it.id ?: 0L}" }) { producto ->
                                TarjetaProductoListado(producto, onSeleccionarProducto, puedeGuardarFavoritos,
                                    producto.id != null && producto.id in idsFavoritos,
                                    viewModel.idGuardandoFavorito == producto.id || viewModel.idQuitandoFavorito == producto.id,
                                    viewModel::agregarFavorito, viewModel::quitarFavorito,
                                Modifier.animateItem(fadeInSpec = tween(150), fadeOutSpec = tween(100), placementSpec = tween(170)),
                                filtrarPorVendedor)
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
                                        if (recomendacionesVisibles.isEmpty()) {
                                            item(span = StaggeredGridItemSpan.FullLine) { Text("No hay recomendaciones relacionadas con esta búsqueda.") }
                                        }
                                        items(recomendacionesVisibles, key = { "rec-${it.id ?: 0L}" }) { producto ->
                                            TarjetaProductoListado(producto, onSeleccionarProducto, puedeGuardarFavoritos,
                                                producto.id != null && producto.id in idsFavoritos,
                                                viewModel.idGuardandoFavorito == producto.id || viewModel.idQuitandoFavorito == producto.id,
                                                viewModel::agregarFavorito, viewModel::quitarFavorito,
                                Modifier.animateItem(fadeInSpec = tween(150), fadeOutSpec = tween(100), placementSpec = tween(170)),
                                filtrarPorVendedor)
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
        SnackbarHost(
            hostState = estadoMensajes,
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 8.dp)
        )
    }

    if (mostrarFiltros) {
        val min = precioMinFiltro.trim().takeIf(String::isNotEmpty)?.toBigDecimalOrNull()
        val max = precioMaxFiltro.trim().takeIf(String::isNotEmpty)?.toBigDecimalOrNull()
        val errorPrecio = (precioMinFiltro.isNotBlank() && min == null) ||
            (precioMaxFiltro.isNotBlank() && max == null) || (min != null && max != null && min > max)
        ModalBottomSheet(
            onDismissRequest = { mostrarFiltros = false },
            containerColor = Color.White,
            shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
        ) {
            Column(
                Modifier.fillMaxWidth().imePadding().verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp).padding(bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("Filtrar catálogo", modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold,
                        color = com.ejemplo.publicarproducto.view.theme.GrafitoPulgaTec)
                    IconButton(onClick = { mostrarFiltros = false }) {
                        Icon(Icons.Default.Close, contentDescription = "Cerrar filtros", tint = com.ejemplo.publicarproducto.view.theme.GrafitoPulgaTec)
                    }
                }
                OutlinedTextField(
                    value = categoriaFiltro,
                    onValueChange = { categoriaFiltro = it },
                    label = { Text("Categoría (opcional)") }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text, imeAction = ImeAction.Next),
                    modifier = Modifier.fillMaxWidth().onFocusChanged { if (it.isFocused) teclado?.show() },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = MaterialTheme.colorScheme.onSurface,
                        unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = com.ejemplo.publicarproducto.view.theme.GrisBordeInteractivo,
                        focusedLabelColor = MaterialTheme.colorScheme.primary,
                        unfocusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        cursorColor = MaterialTheme.colorScheme.primary,
                        focusedContainerColor = Color.White, unfocusedContainerColor = Color.White
                    )
                )
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = precioMinFiltro, onValueChange = { precioMinFiltro = it },
                        label = { Text("Precio mínimo") }, singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f).onFocusChanged { if (it.isFocused) teclado?.show() },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = MaterialTheme.colorScheme.onSurface,
                            unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = com.ejemplo.publicarproducto.view.theme.GrisBordeInteractivo,
                            focusedLabelColor = MaterialTheme.colorScheme.primary,
                            unfocusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            cursorColor = MaterialTheme.colorScheme.primary,
                            focusedContainerColor = Color.White, unfocusedContainerColor = Color.White
                        )
                    )
                    OutlinedTextField(
                        value = precioMaxFiltro, onValueChange = { precioMaxFiltro = it },
                        label = { Text("Precio máximo") }, singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f).onFocusChanged { if (it.isFocused) teclado?.show() },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = MaterialTheme.colorScheme.onSurface,
                            unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = com.ejemplo.publicarproducto.view.theme.GrisBordeInteractivo,
                            focusedLabelColor = MaterialTheme.colorScheme.primary,
                            unfocusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            cursorColor = MaterialTheme.colorScheme.primary,
                            focusedContainerColor = Color.White, unfocusedContainerColor = Color.White
                        )
                    )
                }
                Text("Ordenar por", style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold, color = com.ejemplo.publicarproducto.view.theme.GrafitoPulgaTec)
                val opcionesOrden = listOf("" to "Destacados", "precio_asc" to "Menor precio", "precio_desc" to "Mayor precio", "nombre_asc" to "Nombre A-Z")
                opcionesOrden.chunked(2).forEach { fila ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        fila.forEach { (valor, etiqueta) ->
                            FilterChip(
                                selected = ordenFiltro == valor,
                                onClick = { ordenFiltro = valor },
                                label = { Text(etiqueta, maxLines = 1) },
                                shape = RoundedCornerShape(6.dp),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                                    containerColor = Color.White, labelColor = com.ejemplo.publicarproducto.view.theme.GrisTextoAccesible
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true, selected = ordenFiltro == valor,
                                    borderColor = com.ejemplo.publicarproducto.view.theme.GrisBordeInteractivo,
                                    selectedBorderColor = MaterialTheme.colorScheme.primary
                                )
                            )
                        }
                    }
                }
                if (errorPrecio) Text("Revisa los precios: deben ser números y el mínimo no puede superar al máximo.", color = MaterialTheme.colorScheme.error)
                Button(
                    onClick = {
                        viewModel.aplicarFiltrosCatalogo(FiltrosCatalogo(
                            sort = ordenFiltro.takeIf(String::isNotBlank),
                            categoria = categoriaFiltro.trim().takeIf(String::isNotBlank),
                            precioMin = min,
                            precioMax = max,
                            vendedorId = vendedorFiltroId
                        ))
                        if (viewModel.nombre.isNotBlank()) viewModel.cambiarOrden(ordenFiltro)
                        mostrarFiltros = false
                    },
                    enabled = !errorPrecio,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = com.ejemplo.publicarproducto.view.theme.TurquesaTecsup, contentColor = com.ejemplo.publicarproducto.view.theme.GrafitoPulgaTec,
                        disabledContainerColor = Color(0xFFE8E8E8), com.ejemplo.publicarproducto.view.theme.GrisTextoAccesible
                    )
                ) { Text("Aplicar filtros") }
                TextButton(onClick = {
                    categoriaFiltro = ""; precioMinFiltro = ""; precioMaxFiltro = ""; ordenFiltro = ""
                    vendedorFiltroId = null; vendedorFiltroNombre = null
                    viewModel.aplicarFiltrosCatalogo(FiltrosCatalogo())
                    mostrarFiltros = false
                }, modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.textButtonColors(contentColor = com.ejemplo.publicarproducto.view.theme.GrafitoPulgaTec)) { Text("Limpiar filtros") }
            }
        }
    }
}

@Composable
private fun CargandoCatalogo() {
    Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(modifier = Modifier.size(32.dp), strokeWidth = 3.dp)
    }
}

@Composable
private fun BannerPulgaTec() {
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondary),
        modifier = Modifier.fillMaxWidth().height(132.dp)
    ) {
        Row(Modifier.fillMaxSize().padding(start = 18.dp, end = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text("PULGATEC · CERCA DE TI", style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSecondary.copy(alpha = 0.72f))
                Text("Compra y vende\nsin complicarte", style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSecondary, lineHeight = MaterialTheme.typography.headlineSmall.lineHeight)
                Text("Encuentra algo bueno en tu comunidad", style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSecondary.copy(alpha = 0.82f), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Image(painterResource(R.drawable.hero_pulgatec), contentDescription = null,
                modifier = Modifier.size(108.dp), contentScale = ContentScale.Fit)
        }
    }
}


private fun claveCategoria(valor: String): String = Normalizer.normalize(valor, Normalizer.Form.NFD)
    .replace(Regex("\\p{Mn}+"), "").lowercase().trim()

private fun etiquetaCategoria(valor: String): String = when (claveCategoria(valor)) {
    "computadoras" -> "Tecnología"
    "electronica" -> "Electrónica"
    "perifericos" -> "Periféricos"
    "accesorios" -> "Accesorios"
    "otros" -> "Otros"
    else -> valor.replaceFirstChar { it.uppercase() }
}

private fun iconoCategoria(valor: String) = when (claveCategoria(valor)) {
    "computadoras" -> Icons.Default.Computer
    "electronica" -> Icons.Default.Headphones
    "perifericos" -> Icons.Default.DevicesOther
    "accesorios" -> Icons.Default.Style
    else -> Icons.Default.Category
}

@Composable
private fun SeccionProductosHorizontal(
    titulo: String,
    productos: List<ProductoResponse>,
    puedeGuardarFavoritos: Boolean,
    idsFavoritos: Set<Long>,
    viewModel: BuscarProductosViewModel,
    onSeleccionarProducto: (Long) -> Unit,
    onSeleccionarVendedor: (Long, String) -> Unit
) {
    if (productos.isEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(titulo, Modifier.padding(horizontal = 16.dp), style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold)
        LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            lazyListItems(productos.distinctBy { it.id }) { producto ->
                TarjetaProductoListado(
                    producto = producto,
                    onSeleccionarProducto = onSeleccionarProducto,
                    puedeGuardarFavoritos = puedeGuardarFavoritos,
                    esFavorito = producto.id != null && producto.id in idsFavoritos,
                    guardando = viewModel.idGuardandoFavorito == producto.id || viewModel.idQuitandoFavorito == producto.id,
                    onGuardarFavorito = viewModel::agregarFavorito,
                    onQuitarFavorito = viewModel::quitarFavorito,
                    modifier = Modifier.width(164.dp),
                    onSeleccionarVendedor = onSeleccionarVendedor
                )
            }
        }
    }
}

@Composable
private fun FilaFavorito(
    producto: ProductoResponse,
    quitando: Boolean,
    onAbrir: () -> Unit,
    onQuitar: () -> Unit,
    modifier: Modifier = Modifier
) {
    val imagen = remember(producto.id, producto.imagenUrl, producto.imagenes) {
        (producto.imagenes.orEmpty().ifEmpty { listOfNotNull(producto.imagenUrl) })
            .firstNotNullOfOrNull(ConfiguracionServidor::urlImagen)
    }
    Card(
        modifier = modifier.fillMaxWidth().clickable(enabled = producto.id != null, onClick = onAbrir),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            Modifier.fillMaxWidth().padding(10.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier.size(width = 112.dp, height = 126.dp).clip(MaterialTheme.shapes.small)
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                if (imagen != null) {
                    ImagenCatalogo(imagen, producto.nombre, Modifier.fillMaxSize())
                } else {
                    Icon(Icons.Default.Category, contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(30.dp))
                }
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(producto.nombre.orEmpty(), style = MaterialTheme.typography.bodyLarge,
                    maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text("S/ ${producto.precio ?: "0.00"}", style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                if (producto.estadoVisibleEnVitrina() == "DISPONIBLE") {
                    Text("Disponible", style = MaterialTheme.typography.labelMedium,
                        color = com.ejemplo.publicarproducto.view.theme.VerdeExito)
                } else if (!producto.estado.isNullOrBlank()) {
                    Text(producto.estadoVisibleEnVitrina().replace('_', ' ').lowercase().replaceFirstChar(Char::uppercase),
                        style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = onQuitar, enabled = !quitando,
                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 4.dp),
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onSurfaceVariant)) {
                        Text(if (quitando) "Quitando…" else "Quitar")
                    }
                    Spacer(Modifier.weight(1f))
                    Icon(Icons.Default.Favorite, contentDescription = "Guardado en favoritos",
                        tint = com.ejemplo.publicarproducto.view.theme.RojoCorazon, modifier = Modifier.size(18.dp))
                }
            }
        }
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
    onQuitarFavorito: (ProductoResponse) -> Unit,
    modifier: Modifier = Modifier,
    onSeleccionarVendedor: (Long, String) -> Unit = { _, _ -> }
) {
    Card(
        modifier = modifier.fillMaxWidth().clickable(enabled = producto.id != null) { producto.id?.let(onSeleccionarProducto) },
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(Modifier.fillMaxWidth()) {
            val imagenes = remember(producto.id, producto.imagenUrl, producto.imagenes) {
                (producto.imagenes.orEmpty().ifEmpty { listOfNotNull(producto.imagenUrl) })
                    .mapNotNull(ConfiguracionServidor::urlImagen)
                    .distinct()
            }
            ImagenTarjetaProducto(
                imagenes = imagenes,
                nombre = producto.nombre,
                puedeGuardarFavoritos = puedeGuardarFavoritos,
                esFavorito = esFavorito,
                guardando = guardando,
                onGuardar = { if (esFavorito) onQuitarFavorito(producto) else onGuardarFavorito(producto) }
            )
            Column(Modifier.fillMaxWidth().padding(horizontal = 11.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(producto.nombre.orEmpty(), style = MaterialTheme.typography.bodyMedium,
                    minLines = 2, maxLines = 2, overflow = TextOverflow.Ellipsis, lineHeight = MaterialTheme.typography.bodyMedium.lineHeight)
                producto.vendedorNombre?.takeIf(String::isNotBlank)?.let { vendedor ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Vendido por ", style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                        Text(vendedor, modifier = Modifier.clickable {
                            producto.vendedorId?.let { onSeleccionarVendedor(it, vendedor) }
                        }, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold,
                            color = AzulNocheTecsup, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                Text("S/ ${producto.precio ?: "0.00"}", style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (!producto.estado.isNullOrBlank()) {
                        Text(producto.estadoVisibleEnVitrina().replace('_', ' '), style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}


@Composable
private fun ImagenTarjetaProducto(
    imagenes: List<String>,
    nombre: String?,
    puedeGuardarFavoritos: Boolean,
    esFavorito: Boolean,
    guardando: Boolean,
    onGuardar: () -> Unit
) {
    Box(
        Modifier.fillMaxWidth().aspectRatio(0.94f).clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.tertiaryContainer),
        contentAlignment = Alignment.Center
    ) {
        when (imagenes.size) {
            0 -> Text("Sin imagen", style = MaterialTheme.typography.labelSmall)
            1 -> ImagenCatalogo(imagenes.first(), nombre, Modifier.fillMaxSize())
            else -> {
                val pagerState = rememberPagerState(pageCount = { imagenes.size })
                HorizontalPager(
                    state = pagerState,
                    key = { pagina -> imagenes[pagina] },
                    modifier = Modifier.fillMaxSize()
                ) { pagina ->
                    ImagenCatalogo(imagenes[pagina], nombre, Modifier.fillMaxSize())
                }
                Text(
                    "${pagerState.currentPage + 1}/${imagenes.size}",
                    modifier = Modifier.align(Alignment.BottomEnd).padding(8.dp)
                        .background(MaterialTheme.colorScheme.secondary.copy(alpha = 0.75f), MaterialTheme.shapes.small)
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    color = MaterialTheme.colorScheme.onSecondary,
                    style = MaterialTheme.typography.labelSmall
                )
            }
        }
        if (puedeGuardarFavoritos) {
            IconButton(
                onClick = onGuardar,
                enabled = !guardando,
                modifier = Modifier.align(Alignment.TopEnd).padding(6.dp).size(40.dp)
                    .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.96f), CircleShape)
            ) {
                val colorCorazon by animateColorAsState(
                    targetValue = com.ejemplo.publicarproducto.view.theme.RojoCorazon,
                    animationSpec = tween(140),
                    label = "color de favorito"
                )
                Icon(
                    if (esFavorito) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                    contentDescription = if (esFavorito) "Quitar de favoritos" else "Guardar en favoritos",
                    tint = colorCorazon
                )
            }
        }
    }
}

@Composable
private fun ImagenCatalogo(url: String, nombre: String?, modifier: Modifier = Modifier) {
    val contexto = LocalContext.current
    val solicitud = remember(contexto, url) {
        ImageRequest.Builder(contexto).data(url).crossfade(false).build()
    }
    AsyncImage(
        model = solicitud,
        contentDescription = nombre,
        contentScale = ContentScale.Crop,
        modifier = modifier
    )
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
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                shape = MaterialTheme.shapes.large,
                modifier = Modifier.fillMaxWidth().heightIn(min = 92.dp, max = 108.dp)
            ) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(mensajes[page].first, style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSecondaryContainer, maxLines = 1,
                            overflow = TextOverflow.Ellipsis)
                        Text(mensajes[page].second, style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.82f), maxLines = 2,
                            overflow = TextOverflow.Ellipsis)
                    }
                    Image(painterResource(R.drawable.hero_pulgatec), null,
                        modifier = Modifier.size(60.dp), contentScale = ContentScale.Fit)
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
