package com.ejemplo.publicarproducto.view

import com.ejemplo.publicarproducto.domain.*
import com.ejemplo.publicarproducto.view.components.*
import com.ejemplo.publicarproducto.viewmodel.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.TextButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import com.ejemplo.publicarproducto.model.DisponibilidadProductoResponse
import com.ejemplo.publicarproducto.model.ProductoResponse
import com.ejemplo.publicarproducto.model.remote.ConfiguracionServidor
import com.ejemplo.publicarproducto.view.theme.AmbarFondo
import com.ejemplo.publicarproducto.view.theme.AmbarTexto
import com.ejemplo.publicarproducto.view.theme.RojoErrorFondo
import com.ejemplo.publicarproducto.view.theme.RojoTextoOscuro
import com.ejemplo.publicarproducto.view.theme.VerdeExitoFondo
import com.ejemplo.publicarproducto.view.theme.VerdeExito
import com.ejemplo.publicarproducto.view.theme.FondoNeutro
import com.ejemplo.publicarproducto.view.theme.RojoPulgaTec
import com.ejemplo.publicarproducto.view.theme.RojoPulgaTecOscuro
import com.ejemplo.publicarproducto.view.theme.RojoPulgaTecSuave
import com.ejemplo.publicarproducto.view.components.AnimacionCorazonPulga
import java.math.RoundingMode

/**
 * HU 07 - Pantalla de detalle de producto.
 * Galería de imagen + precio, stock, categoría, descripción y estado.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetalleProductoScreen(
    productoId: Long,
    onVolver: () -> Unit,
    onIrACarrito: () -> Unit = {},
    puedeComprar: Boolean = false,
    usuarioId: Long? = null,
    modifier: Modifier = Modifier,
    viewModel: DetalleProductoViewModel = viewModel()
) {
    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(productoId, puedeComprar) {
        viewModel.cargarProducto(productoId)
        if (puedeComprar) viewModel.cargarEstadoFavorito(productoId)
    }
    LaunchedEffect(viewModel.mensajeCarrito) {
        if (viewModel.mensajeCarrito != null) {
            val resultado = snackbarHostState.showSnackbar("Agregado al carrito", actionLabel = "Ver carrito")
            if (resultado == SnackbarResult.ActionPerformed) onIrACarrito()
        }
    }

    val producto = viewModel.producto
    val disponibilidad = viewModel.disponibilidad
    val esProductoPropio = usuarioId != null && producto?.vendedorId == usuarioId
    val mostrarFooter = puedeComprar && !esProductoPropio && producto != null && disponibilidad != null

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = Color.White,
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
            ) { aviso ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = com.ejemplo.publicarproducto.view.theme.FondoTurquesaSuave,
                    border = BorderStroke(1.dp, com.ejemplo.publicarproducto.view.theme.TurquesaBordeSuave),
                    shadowElevation = 8.dp
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(start = 12.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(shape = CircleShape, color = Color.White, modifier = Modifier.width(38.dp).height(38.dp)) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Default.ShoppingCart,
                                    contentDescription = null,
                                    tint = com.ejemplo.publicarproducto.view.theme.TurquesaTexto
                                )
                            }
                        }
                        Column(
                            modifier = Modifier.weight(1f).padding(horizontal = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                aviso.visuals.message,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = com.ejemplo.publicarproducto.view.theme.GrafitoPulgaTec
                            )
                            Text(
                                "Ya está en tu carrito.",
                                style = MaterialTheme.typography.bodySmall,
                                color = com.ejemplo.publicarproducto.view.theme.GrisTextoAccesible
                            )
                        }
                        TextButton(
                            onClick = aviso::performAction,
                            colors = ButtonDefaults.textButtonColors(
                                contentColor = com.ejemplo.publicarproducto.view.theme.TurquesaTexto
                            )
                        ) {
                            Text(aviso.visuals.actionLabel ?: "Ver carrito", maxLines = 1)
                        }
                    }
                }
            }
        },
        bottomBar = {
            if (mostrarFooter && producto != null && disponibilidad != null) {
                Surface(
                    tonalElevation = 8.dp,
                    shadowElevation = 8.dp,
                    color = Color.White
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // HU 11 - selector numérico de cantidad (- / +)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Cantidad",
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 15.sp,
                                color = com.ejemplo.publicarproducto.view.theme.GrafitoPulgaTec
                            )

                            Button(
                                onClick = { viewModel.cambiarCantidad(-1) },
                                enabled = viewModel.cantidad > 1,
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = com.ejemplo.publicarproducto.view.theme.TurquesaTecsup, contentColor = com.ejemplo.publicarproducto.view.theme.GrafitoPulgaTec),
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text("−")
                            }

                            Text(
                                text = "${viewModel.cantidad}",
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp,
                                color = com.ejemplo.publicarproducto.view.theme.GrafitoPulgaTec
                            )

                            Button(
                                onClick = { viewModel.cambiarCantidad(1) },
                                enabled = viewModel.cantidad < (disponibilidad.stock ?: 0),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = com.ejemplo.publicarproducto.view.theme.TurquesaTecsup, contentColor = com.ejemplo.publicarproducto.view.theme.GrafitoPulgaTec),
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text("+")
                            }

                        }

                        val esDisponibleReal = disponibilidad.disponible && (disponibilidad.stock > 0) && disponibilidad.estado != "AGOTADO" && disponibilidad.estado != "RETIRADO" && disponibilidad.estado != "INACTIVO"

                        Button(
                            onClick = { viewModel.agregarAlCarrito(usuarioId) },
                            enabled = esDisponibleReal && !viewModel.agregandoCarrito,
                            modifier = Modifier.fillMaxWidth().height(52.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = com.ejemplo.publicarproducto.view.theme.TurquesaTecsup, contentColor = com.ejemplo.publicarproducto.view.theme.GrafitoPulgaTec),
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                if (viewModel.agregandoCarrito) "Agregando..."
                                else if (!esDisponibleReal) "Producto agotado"
                                else "Agregar al carrito"
                            )
                        }

                        viewModel.errorCarrito?.let { error ->
                            Text(
                                    text = error,
                                    color = RojoTextoOscuro,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(padding)
                .background(Color.White)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (val state = viewModel.uiState) {
                DetalleProductoUiState.Loading -> {
                    CircularProgressIndicator(
                        modifier = Modifier.align(Alignment.CenterHorizontally),
                        color = com.ejemplo.publicarproducto.view.theme.GrafitoPulgaTec
                    )
                }

                is DetalleProductoUiState.Error -> {
                    Text(
                        text = state.mensaje,
                        color = MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.SemiBold
                    )

                    Button(
                        onClick = { viewModel.cargarProducto(productoId) },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = com.ejemplo.publicarproducto.view.theme.TurquesaTecsup, contentColor = com.ejemplo.publicarproducto.view.theme.GrafitoPulgaTec)
                    ) {
                        Text("Reintentar")
                    }
                }

                DetalleProductoUiState.Success -> {
                    if (producto != null && disponibilidad != null) {
                        DetalleContenido(
                            producto = producto,
                            disponibilidad = disponibilidad,
                            viewModel = viewModel,
                            puedeComprar = puedeComprar,
                            usuarioId = usuarioId,
                            onVolver = onVolver
                        )
                        if (puedeComprar && !esProductoPropio && disponibilidad.estado in setOf("DISPONIBLE", "AGOTADO")) {
                            ConsultaProducto(productoId)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DetalleContenido(
    producto: ProductoResponse,
    disponibilidad: DisponibilidadProductoResponse,
    viewModel: DetalleProductoViewModel,
    puedeComprar: Boolean = false,
    usuarioId: Long? = null,
    onVolver: () -> Unit
) {
    val imagenes = remember(producto.id, producto.imagenUrl, producto.imagenes) {
        (producto.imagenes.orEmpty().ifEmpty { listOfNotNull(producto.imagenUrl) })
            .mapNotNull(ConfiguracionServidor::urlImagen)
            .distinct()
    }
    val pagerState = rememberPagerState(pageCount = { imagenes.size })
    var zoomDialogVisible by remember { mutableStateOf(false) }
    val esProductoPropio = usuarioId != null && producto.vendedorId == usuarioId

    if (esProductoPropio) {
        Surface(
            modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
            shape = RoundedCornerShape(10.dp),
            color = com.ejemplo.publicarproducto.view.theme.FondoTurquesaSuave
        ) {
            Text(
                "Esta es tu publicación. Puedes gestionarla desde Mis productos, pero no comprarla.",
                modifier = Modifier.padding(12.dp),
                color = com.ejemplo.publicarproducto.view.theme.GrafitoPulgaTec,
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }

    if (imagenes.isNotEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(300.dp)
                .clip(RoundedCornerShape(12.dp))
                .clickable { zoomDialogVisible = true }
        ) {
            HorizontalPager(state = pagerState, modifier = Modifier.fillMaxSize()) { pagina ->
                AsyncImage(
                    model = imagenes[pagina],
                    contentDescription = "Imagen ${pagina + 1} de ${producto.nombre.orEmpty()}",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            BotonVolverDetalle(onVolver, Modifier.align(Alignment.TopStart).padding(10.dp))
            if (imagenes.size > 1) {
                Text(
                    "${pagerState.currentPage + 1}/${imagenes.size}",
                    modifier = Modifier.align(Alignment.BottomEnd).padding(10.dp)
                    .background(com.ejemplo.publicarproducto.view.theme.GrafitoPulgaTec.copy(alpha = 0.88f), RoundedCornerShape(4.dp))
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    color = Color.White,
                    style = MaterialTheme.typography.labelMedium
                )
            }
        }

        if (zoomDialogVisible) {
            Dialog(
                onDismissRequest = { zoomDialogVisible = false },
                properties = DialogProperties(usePlatformDefaultWidth = false)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black)
                ) {
                    var scale by remember { mutableStateOf(1f) }
                    var offset by remember { mutableStateOf(Offset.Zero) }

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(Unit) {
                                detectTransformGestures { _, pan, zoom, _ ->
                                    scale = (scale * zoom).coerceIn(1f, 5f)
                                    val maxX = (scale - 1) * size.width / 2
                                    val maxY = (scale - 1) * size.height / 2
                                    offset = Offset(
                                        x = (offset.x + pan.x).coerceIn(-maxX, maxX),
                                        y = (offset.y + pan.y).coerceIn(-maxY, maxY)
                                    )
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        AsyncImage(
                            model = imagenes[pagerState.currentPage],
                            contentDescription = "Zoom",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer(
                                    scaleX = scale,
                                    scaleY = scale,
                                    translationX = offset.x,
                                    translationY = offset.y
                                )
                        )
                    }

                    IconButton(
                        onClick = { zoomDialogVisible = false },
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(16.dp)
                            .background(Color.Black.copy(alpha = 0.5f), RoundedCornerShape(999.dp))
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Cerrar",
                            tint = Color.White
                        )
                    }
                }
            }
        }
    } else {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(300.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0xFFF3F3F3)),
            contentAlignment = Alignment.Center
        ) {
            BotonVolverDetalle(onVolver, Modifier.align(Alignment.TopStart).padding(10.dp))
            Text(
                text = "Sin imagen disponible",
                color = com.ejemplo.publicarproducto.view.theme.GrisTextoAccesible,
                fontWeight = FontWeight.SemiBold
            )
        }
    }

    Text(
        text = "Toca la imagen para ampliar y hacer zoom",
        fontSize = 12.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.fillMaxWidth(),
        fontWeight = FontWeight.Medium
    )

    producto.categoria?.takeIf { it.isNotBlank() }?.let { categoria ->
        Text(text = categoria.uppercase(), fontSize = 12.sp, fontWeight = FontWeight.Bold,
            color = com.ejemplo.publicarproducto.view.theme.GrisTextoAccesible)
    }

    Text(
        text = producto.nombre.orEmpty(),
        style = MaterialTheme.typography.headlineSmall,
        fontWeight = FontWeight.Bold,
        color = com.ejemplo.publicarproducto.view.theme.GrafitoPulgaTec
    )

    producto.vendedorNombre?.takeIf(String::isNotBlank)?.let { vendedor ->
        Text(
            text = "Vendido por $vendedor",
            style = MaterialTheme.typography.bodyMedium,
            color = com.ejemplo.publicarproducto.view.theme.AzulNocheTecsup,
            fontWeight = FontWeight.Medium
        )
    }

    Text(
        text = "S/ ${producto.precio ?: "0.00"}",
        fontSize = 30.sp,
        fontWeight = FontWeight.ExtraBold,
        color = com.ejemplo.publicarproducto.view.theme.GrafitoPulgaTec
    )

    val esDisponibleReal = disponibilidad.disponible && (disponibilidad.stock > 0) && disponibilidad.estado != "AGOTADO" && disponibilidad.estado != "RETIRADO" && disponibilidad.estado != "INACTIVO"

    // Ficha técnica
    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            FilaDetalle(
                "Disponibilidad",
                when {
                    disponibilidad.estado == "RETIRADO" -> "Retirado"
                    disponibilidad.estado == "INACTIVO" -> "Inactivo"
                    !esDisponibleReal -> "Agotado (Sin stock)"
                    else -> "Disponible"
                }
            )
            HorizontalDivider(color = Color(0xFFE7E7E7))
            FilaDetalle(
                "Unidades disponibles",
                when {
                    disponibilidad.estado == "RETIRADO" || disponibilidad.estado == "INACTIVO" -> "No disponible"
                    esDisponibleReal -> "${disponibilidad.stock} unidades"
                    else -> "0 unidades"
                }
            )
            HorizontalDivider(color = Color(0xFFE7E7E7))
            FilaDetalle("Categoría", producto.categoria.orEmpty().ifBlank { "Sin categoría" })
    }

    // HU 43 - Resumen público del vendedor asociado al producto.
    ResumenCalificacionesVendedor(viewModel)
    HorizontalDivider(color = Color(0xFFE7E7E7))

    Text(
        text = "Descripción",
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        color = com.ejemplo.publicarproducto.view.theme.GrafitoPulgaTec
    )

    Text(text = producto.descripcion.orEmpty(), color = Color(0xFF444444), lineHeight = 22.sp,
        modifier = Modifier.fillMaxWidth())
    HorizontalDivider(color = Color(0xFFE7E7E7))

    // HU 44 - Reseñas públicas asociadas a compras de este producto.
    ResenasProducto(viewModel)

    if (!esDisponibleReal) {
        Text(
                text = when {
                    disponibilidad.estado == "RETIRADO" -> "Este producto fue retirado y no se encuentra disponible para compra."
                    disponibilidad.estado == "INACTIVO" -> "Este producto se encuentra inactivo."
                    else -> "Este producto se encuentra agotado y no hay unidades disponibles para compra."
                },
                color = RojoTextoOscuro,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
        )
    }

    // HU 31 - Guardar el producto para encontrarlo luego desde la lista de favoritos.
    if (puedeComprar) {
        Button(
            onClick = viewModel::agregarFavorito,
            enabled = !viewModel.cargandoFavorito && !viewModel.guardandoFavorito && !viewModel.esFavorito,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = com.ejemplo.publicarproducto.view.theme.TurquesaTecsup, contentColor = com.ejemplo.publicarproducto.view.theme.GrafitoPulgaTec),
            shape = RoundedCornerShape(6.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (viewModel.esFavorito) AnimacionCorazonPulga(Modifier.width(32.dp).height(32.dp))
                Text(
                    when {
                        viewModel.cargandoFavorito -> "Consultando favorito..."
                        viewModel.guardandoFavorito -> "Guardando..."
                        viewModel.esFavorito -> "Guardado en favoritos"
                        else -> "♡ Guardar en favoritos"
                    }
                )
            }
        }
        viewModel.avisoFavorito?.let { mensaje ->
            Text(
                text = mensaje,
                color = if (mensaje.startsWith("Producto guardado")) com.ejemplo.publicarproducto.view.theme.GrafitoPulgaTec
                else MaterialTheme.colorScheme.error
            )
        }
    }
}

@Composable
private fun BotonVolverDetalle(onVolver: () -> Unit, modifier: Modifier = Modifier) {
    Box(modifier = modifier.clip(RoundedCornerShape(6.dp)).background(Color.White.copy(alpha = 0.94f))) {
        IconButton(onClick = onVolver, modifier = Modifier.width(44.dp).height(44.dp)) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Volver",
                tint = com.ejemplo.publicarproducto.view.theme.GrafitoPulgaTec
            )
        }
    }
}

@Composable
private fun ResumenCalificacionesVendedor(viewModel: DetalleProductoViewModel) {
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Calificaciones del vendedor", fontWeight = FontWeight.Bold, color = com.ejemplo.publicarproducto.view.theme.GrafitoPulgaTec)
            when {
                viewModel.cargandoResumenCalificaciones -> Text("Cargando calificaciones…")
                viewModel.errorResumenCalificaciones != null -> Text(
                    viewModel.errorResumenCalificaciones.orEmpty(),
                    color = MaterialTheme.colorScheme.error
                )
                viewModel.resumenCalificacionesVendedor != null -> {
                    val resumen = viewModel.resumenCalificacionesVendedor!!
                    if (resumen.cantidad == 0L) {
                        Text("Este vendedor aún no tiene calificaciones.")
                    } else {
                        Text(
                            "${resumen.promedio.setScale(2, RoundingMode.HALF_UP).toPlainString()} / 5 · " +
                                    "${resumen.cantidad} calificaciones",
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    (5 downTo 1).forEach { valor ->
                        val total = resumen.distribucion[valor.toString()] ?: 0L
                        val fraccion = if (resumen.cantidad > 0L) {
                            (total.toFloat() / resumen.cantidad).coerceIn(0f, 1f)
                        } else 0f
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("$valor estrellas", fontSize = 12.sp, modifier = Modifier.width(76.dp))
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(com.ejemplo.publicarproducto.view.theme.FondoNeutro)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(fraccion)
                                        .height(8.dp)
                                        .background(com.ejemplo.publicarproducto.view.theme.TurquesaTecsup)
                                )
                            }
                            Text(total.toString(), fontSize = 12.sp, modifier = Modifier.width(20.dp))
                        }
                    }
                }
            }
    }
}

@Composable
private fun ResenasProducto(viewModel: DetalleProductoViewModel) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("Reseñas de compradores", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold,
            color = com.ejemplo.publicarproducto.view.theme.GrafitoPulgaTec)
        when {
            viewModel.cargandoResenasProducto -> Text("Cargando reseñas…")
            viewModel.errorResenasProducto != null -> Text(
                viewModel.errorResenasProducto.orEmpty(),
                color = MaterialTheme.colorScheme.error
            )
            viewModel.resenasProducto.isEmpty() -> Text("Este producto aún no tiene reseñas.")
            else -> viewModel.resenasProducto.forEachIndexed { indice, resena ->
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(resena.nombreAutor.ifBlank { "Usuario" }, fontWeight = FontWeight.SemiBold, color = com.ejemplo.publicarproducto.view.theme.GrafitoPulgaTec)
                        val calificacion = resena.calificacion?.let { "$it / 5 estrellas" } ?: "Sin calificación"
                        val fecha = resena.fecha.take(10)
                        Text(
                            "$calificacion · $fecha",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 12.sp
                        )
                        Text(resena.texto, color = MaterialTheme.colorScheme.onSurface, lineHeight = 22.sp)
                    }
                    if (indice < viewModel.resenasProducto.lastIndex) HorizontalDivider(color = com.ejemplo.publicarproducto.view.theme.GrisBorde)
            }
        }
    }
}

@Composable
private fun FilaDetalle(etiqueta: String, valor: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(etiqueta, color = com.ejemplo.publicarproducto.view.theme.GrisTextoAccesible, fontSize = 14.sp)
        Text(valor, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun EstadoBadge(estado: String) {
    val (colorFondo, colorTexto) = when (estado.uppercase()) {
        "DISPONIBLE" -> VerdeExitoFondo to VerdeExito
        "AGOTADO" -> AmbarFondo to AmbarTexto
        "RETIRADO" -> RojoErrorFondo to RojoTextoOscuro
        else -> MaterialTheme.colorScheme.outlineVariant to MaterialTheme.colorScheme.onSurface
    }

    Text(text = estado, color = colorTexto, fontSize = 13.sp, fontWeight = FontWeight.Bold)
}
