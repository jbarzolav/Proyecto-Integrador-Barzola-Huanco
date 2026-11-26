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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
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
import com.ejemplo.publicarproducto.view.theme.VerdePrecio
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
    modifier: Modifier = Modifier,
    viewModel: DetalleProductoViewModel = viewModel()
) {
    LaunchedEffect(productoId, puedeComprar) {
        viewModel.cargarProducto(productoId)
        if (puedeComprar) viewModel.cargarEstadoFavorito(productoId)
    }

    val producto = viewModel.producto
    val disponibilidad = viewModel.disponibilidad
    val mostrarFooter = puedeComprar && producto != null && disponibilidad != null

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = FondoNeutro,
        topBar = {
            TopAppBar(
                title = { Text("Detalle del producto", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onVolver) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Volver")
                    }
                },
                actions = {
                    disponibilidad?.let { disp ->
                        val esDisponibleReal = disp.disponible && (disp.stock > 0) && disp.estado != "AGOTADO" && disp.estado != "RETIRADO" && disp.estado != "INACTIVO"
                        val textoEstado = when {
                            disp.estado == "RETIRADO" -> "RETIRADO"
                            disp.estado == "INACTIVO" -> "INACTIVO"
                            !esDisponibleReal || disp.stock <= 0 || disp.estado == "AGOTADO" -> "AGOTADO"
                            else -> "DISPONIBLE"
                        }
                        EstadoBadge(estado = textoEstado)
                    }
                },
                colors = androidx.compose.material3.TopAppBarDefaults.topAppBarColors(
                    containerColor = RojoPulgaTecOscuro,
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White,
                    actionIconContentColor = Color.White
                )
            )
        },
        bottomBar = {
            if (mostrarFooter && producto != null && disponibilidad != null) {
                Surface(
                    tonalElevation = 8.dp,
                    shadowElevation = 8.dp,
                    color = FondoNeutro
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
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
                                color = RojoPulgaTecOscuro
                            )

                            Button(
                                onClick = { viewModel.cambiarCantidad(-1) },
                                enabled = viewModel.cantidad > 1,
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = RojoPulgaTec),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("−")
                            }

                            Text(
                                text = "${viewModel.cantidad}",
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp,
                                color = RojoPulgaTecOscuro
                            )

                            Button(
                                onClick = { viewModel.cambiarCantidad(1) },
                                enabled = viewModel.cantidad < (disponibilidad.stock ?: 0),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = RojoPulgaTec),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("+")
                            }

                            Text(
                                text = "Stock: ${disponibilidad.stock ?: 0}",
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        val esDisponibleReal = disponibilidad.disponible && (disponibilidad.stock > 0) && disponibilidad.estado != "AGOTADO" && disponibilidad.estado != "RETIRADO" && disponibilidad.estado != "INACTIVO"

                        Button(
                            onClick = { viewModel.agregarAlCarrito() },
                            enabled = esDisponibleReal && !viewModel.agregandoCarrito,
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = RojoPulgaTec),
                            shape = RoundedCornerShape(18.dp)
                        ) {
                            Text(
                                if (viewModel.agregandoCarrito) "Agregando..."
                                else if (!esDisponibleReal) "Producto agotado"
                                else "Agregar al carrito"
                            )
                        }

                        viewModel.mensajeCarrito?.let { mensaje ->
                            Surface(
                                color = VerdeExitoFondo,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = mensaje,
                                    color = VerdePrecio,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(8.dp)
                                )
                            }

                            Button(
                                onClick = onIrACarrito,
                                modifier = Modifier.fillMaxWidth(),
                                colors = ButtonDefaults.buttonColors(containerColor = RojoPulgaTec),
                                shape = RoundedCornerShape(18.dp)
                            ) {
                                Text("Ir a carrito")
                            }
                        }

                        viewModel.errorCarrito?.let { error ->
                            Surface(
                                color = RojoErrorFondo,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = error,
                                    color = RojoTextoOscuro,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(8.dp)
                                )
                            }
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
                .background(FondoNeutro)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (val state = viewModel.uiState) {
                DetalleProductoUiState.Loading -> {
                    CircularProgressIndicator(
                        modifier = Modifier.align(Alignment.CenterHorizontally),
                        color = RojoPulgaTec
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
                        colors = ButtonDefaults.buttonColors(containerColor = RojoPulgaTec)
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
                            puedeComprar = puedeComprar
                        )
                        if (puedeComprar && disponibilidad.estado in setOf("DISPONIBLE", "AGOTADO")) {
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
    puedeComprar: Boolean = false
) {
    val imagenes = remember(producto.id, producto.imagenUrl, producto.imagenes) {
        (producto.imagenes.orEmpty().ifEmpty { listOfNotNull(producto.imagenUrl) })
            .mapNotNull(ConfiguracionServidor::urlImagen)
            .distinct()
    }
    val pagerState = rememberPagerState(pageCount = { imagenes.size })
    var zoomDialogVisible by remember { mutableStateOf(false) }

    if (imagenes.isNotEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(300.dp)
                .clip(RoundedCornerShape(28.dp))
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
            if (imagenes.size > 1) {
                Text(
                    "${pagerState.currentPage + 1}/${imagenes.size}",
                    modifier = Modifier.align(Alignment.BottomEnd).padding(10.dp)
                        .background(RojoPulgaTecOscuro.copy(alpha = 0.88f), RoundedCornerShape(20.dp))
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
                .clip(RoundedCornerShape(28.dp))
                .background(RojoPulgaTecSuave),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Sin imagen disponible",
                color = RojoPulgaTecOscuro.copy(alpha = 0.72f),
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
        Surface(
            color = RojoPulgaTecSuave,
            shape = RoundedCornerShape(999.dp)
        ) {
            Text(
                text = categoria.uppercase(),
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = RojoPulgaTecOscuro,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
            )
        }
    }

    Text(
        text = producto.nombre.orEmpty(),
        style = MaterialTheme.typography.headlineSmall,
        fontWeight = FontWeight.Bold,
        color = RojoPulgaTecOscuro
    )

    Text(
        text = "S/ ${producto.precio ?: "0.00"}",
        fontSize = 30.sp,
        fontWeight = FontWeight.ExtraBold,
        color = RojoPulgaTec
    )

    val esDisponibleReal = disponibilidad.disponible && (disponibilidad.stock > 0) && disponibilidad.estado != "AGOTADO" && disponibilidad.estado != "RETIRADO" && disponibilidad.estado != "INACTIVO"

    // Ficha técnica
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.dp, RojoPulgaTecSuave),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            FilaDetalle(
                "Disponibilidad",
                when {
                    disponibilidad.estado == "RETIRADO" -> "Retirado"
                    disponibilidad.estado == "INACTIVO" -> "Inactivo"
                    !esDisponibleReal -> "Agotado (Sin stock)"
                    else -> "Disponible"
                }
            )
            FilaDetalle("Stock", "${disponibilidad.stock} unidades")
            FilaDetalle("Estado", disponibilidad.estado)
            FilaDetalle("Categoría", producto.categoria.orEmpty().ifBlank { "Sin categoría" })
            FilaDetalle("Vendedor", "#${producto.vendedorId ?: "-"}")
            FilaDetalle("ID del producto", "#${producto.id ?: "-"}")
        }
    }

    // HU 43 - Resumen público del vendedor asociado al producto.
    ResumenCalificacionesVendedor(viewModel)

    Text(
        text = "Descripción",
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        color = RojoPulgaTecOscuro
    )

    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(1.dp, RojoPulgaTecSuave),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = producto.descripcion.orEmpty(),
            color = MaterialTheme.colorScheme.onSurface,
            lineHeight = 22.sp,
            modifier = Modifier.padding(12.dp)
        )
    }

    // HU 44 - Reseñas públicas asociadas a compras de este producto.
    ResenasProducto(viewModel)

    if (!esDisponibleReal) {
        Surface(
            color = RojoErrorFondo,
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = when {
                    disponibilidad.estado == "RETIRADO" -> "Este producto fue retirado y no se encuentra disponible para compra."
                    disponibilidad.estado == "INACTIVO" -> "Este producto se encuentra inactivo."
                    else -> "Este producto se encuentra agotado y no hay unidades disponibles para compra."
                },
                color = RojoTextoOscuro,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(12.dp)
            )
        }
    }

    // HU 31 - Guardar el producto para encontrarlo luego desde la lista de favoritos.
    if (puedeComprar) {
        Button(
            onClick = viewModel::agregarFavorito,
            enabled = !viewModel.cargandoFavorito && !viewModel.guardandoFavorito && !viewModel.esFavorito,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = RojoPulgaTec),
            shape = RoundedCornerShape(18.dp)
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
                color = if (mensaje.startsWith("Producto guardado")) RojoPulgaTec
                else MaterialTheme.colorScheme.error
            )
        }
    }
}

@Composable
private fun ResumenCalificacionesVendedor(viewModel: DetalleProductoViewModel) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.dp, RojoPulgaTecSuave),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("Calificaciones del vendedor", fontWeight = FontWeight.Bold, color = RojoPulgaTecOscuro)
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
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(RojoPulgaTecSuave)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(fraccion)
                                        .height(8.dp)
                                        .background(RojoPulgaTec)
                                )
                            }
                            Text(total.toString(), fontSize = 12.sp, modifier = Modifier.width(20.dp))
                        }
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
            color = RojoPulgaTecOscuro)
        when {
            viewModel.cargandoResenasProducto -> Text("Cargando reseñas…")
            viewModel.errorResenasProducto != null -> Text(
                viewModel.errorResenasProducto.orEmpty(),
                color = MaterialTheme.colorScheme.error
            )
            viewModel.resenasProducto.isEmpty() -> Text("Este producto aún no tiene reseñas.")
            else -> viewModel.resenasProducto.forEach { resena ->
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(22.dp),
                    border = BorderStroke(1.dp, RojoPulgaTecSuave),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(resena.nombreAutor.ifBlank { "Usuario" }, fontWeight = FontWeight.SemiBold, color = RojoPulgaTecOscuro)
                        val calificacion = resena.calificacion?.let { "$it / 5 estrellas" } ?: "Sin calificación"
                        val fecha = resena.fecha.take(10)
                        Text(
                            "$calificacion · $fecha",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 12.sp
                        )
                        Text(resena.texto, color = MaterialTheme.colorScheme.onSurface, lineHeight = 22.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun FilaDetalle(etiqueta: String, valor: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(etiqueta, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 14.sp)
        Text(valor, color = RojoPulgaTecOscuro, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun EstadoBadge(estado: String) {
    val (colorFondo, colorTexto) = when (estado.uppercase()) {
        "DISPONIBLE" -> VerdeExitoFondo to VerdePrecio
        "AGOTADO" -> AmbarFondo to AmbarTexto
        "RETIRADO" -> RojoErrorFondo to RojoTextoOscuro
        else -> MaterialTheme.colorScheme.outlineVariant to MaterialTheme.colorScheme.onSurface
    }

    Surface(
        color = colorFondo,
        shape = RoundedCornerShape(999.dp)
    ) {
        Text(
            text = estado,
            color = colorTexto,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
        )
    }
}
