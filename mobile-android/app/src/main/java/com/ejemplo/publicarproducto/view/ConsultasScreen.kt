package com.ejemplo.publicarproducto.view

import com.ejemplo.publicarproducto.domain.*
import com.ejemplo.publicarproducto.view.components.*
import com.ejemplo.publicarproducto.viewmodel.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import com.ejemplo.publicarproducto.model.di.ProveedorDatos
import com.ejemplo.publicarproducto.model.remote.ResultadoApi
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.CancellationException
import coil.compose.AsyncImage
import com.ejemplo.publicarproducto.model.remote.ConfiguracionServidor
import com.ejemplo.publicarproducto.view.theme.RojoPulgaTecOscuro
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val GrafitoConsultas = com.ejemplo.publicarproducto.view.theme.GrafitoPulgaTec
private val CremaConsultas = com.ejemplo.publicarproducto.view.theme.FondoTurquesaSuave
private val BordeCalidoConsultas = com.ejemplo.publicarproducto.view.theme.GrisBorde
private val EnlaceCalidoConsultas = com.ejemplo.publicarproducto.view.theme.TurquesaTexto

private fun fechaHoraChatVisible(fecha: String): String = runCatching {
    Instant.parse(fecha).atZone(ZoneId.systemDefault())
        .format(DateTimeFormatter.ofPattern("d MMM · HH:mm", Locale("es", "PE")))
}.getOrElse { fechaHoraPedidoVisible(fecha) }

// El estado y los trabajos de red pertenecen à esta pantalla y se descartan al salir.
@Composable
private fun consultasModel(): ConsultasViewModel {
    val owner = remember { object : ViewModelStoreOwner { override val viewModelStore = ViewModelStore() } }
    DisposableEffect(owner) { onDispose { owner.viewModelStore.clear() } }
    return viewModel(viewModelStoreOwner = owner)
}

@Composable
fun ConsultaProducto(productoId: Long) {
    key(productoId) {
        val model = consultasModel()
        LaunchedEffect(Unit) { model.cargar(false) }
        Text("Consultar al vendedor", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        FormularioMensaje(model, productoId, null)
    }
}

@Composable
private fun FormularioMensaje(model: ConsultasViewModel, productoId: Long?, conversacionId: Long?) {
    Surface(
        tonalElevation = 2.dp,
        shadowElevation = 3.dp,
        color = Color(0xFFFFFEFA),
        shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(shape = CircleShape, color = CremaConsultas, modifier = Modifier.size(32.dp)) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, tint = RojoPulgaTecOscuro, modifier = Modifier.size(16.dp))
                    }
                }
                Text("Tu mensaje", style = MaterialTheme.typography.titleSmall, color = RojoPulgaTecOscuro)
                Spacer(Modifier.weight(1f))
                model.maximo?.let { max ->
                    Text("${model.texto.length}/$max", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = model.texto,
                    onValueChange = { model.texto = it },
                    placeholder = { Text("Escribe un mensaje...") },
                    enabled = !model.enviando && model.maximo != null,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.weight(1f),
                    maxLines = 4,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(onSend = { model.enviar(productoId, conversacionId) }),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = RojoPulgaTecOscuro,
                        unfocusedTextColor = RojoPulgaTecOscuro,
                        focusedBorderColor = GrafitoConsultas,
                        unfocusedBorderColor = BordeCalidoConsultas,
                        cursorColor = GrafitoConsultas,
                        focusedContainerColor = Color(0xFFFFFEFA),
                        unfocusedContainerColor = Color(0xFFFFFEFA)
                    )
                )

                val longitudMensaje = model.texto.trim().length
                val sePuedeEnviar = !model.enviando && longitudMensaje in 1..(model.maximo ?: 0)
                IconButton(
                    onClick = { model.enviar(productoId, conversacionId) },
                    enabled = sePuedeEnviar,
                    modifier = Modifier.size(52.dp).background(
                        if (sePuedeEnviar) MaterialTheme.colorScheme.primary else CremaConsultas,
                        CircleShape
                    )
                ) {
                    if (model.enviando) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                    else Icon(
                        Icons.AutoMirrored.Filled.Send,
                        contentDescription = "Enviar mensaje",
                        tint = if (sePuedeEnviar) MaterialTheme.colorScheme.onPrimary
                        else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (model.enviando || model.cargando) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = GrafitoConsultas)
            }
            model.exito?.let { Text(it, color = Color(0xFF008F4C), style = MaterialTheme.typography.bodySmall) }
            model.error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
            if (model.maximo == null && !model.cargando) {
                TextButton(onClick = { model.cargar(conversacionId != null) }) { Text("Reintentar") }
            }
        }
    }
}

@Composable
fun ConsultasScreen(
    esVendedor: Boolean,
    usuarioId: Long? = null,
    modifier: Modifier = Modifier,
    onVerProducto: (Long) -> Unit = {},
    conversacionInicial: Long? = null,
    onConversacionActivaCambiada: (Long?) -> Unit = {}
) {
    val model = consultasModel()
    var pendienteInicial by remember { mutableStateOf(conversacionInicial) }
    var busqueda by rememberSaveable { mutableStateOf("") }
    var filtroActivo by rememberSaveable { mutableStateOf("Todas") }
    var vendedoresPorProducto by remember { mutableStateOf<Map<Long, Long>>(emptyMap()) }
    val idsProductosConversaciones = model.conversaciones.map { it.productoId }.distinct().sorted().joinToString(",")
    LaunchedEffect(Unit) { model.cargar(true) }
    LaunchedEffect(idsProductosConversaciones, usuarioId) {
        if (idsProductosConversaciones.isBlank()) {
            vendedoresPorProducto = emptyMap()
        } else {
            val productos = idsProductosConversaciones.split(',').mapNotNull(String::toLongOrNull)
            val propietarios = coroutineScope {
                productos.map { productoId -> async {
                    val vendedorId = try {
                        when (val producto = ProveedorDatos.actual.productos.obtenerProducto(productoId)) {
                            is ResultadoApi.Exito -> producto.valor.vendedorId
                            is ResultadoApi.Error -> null
                        }
                    } catch (e: CancellationException) {
                        throw e
                    } catch (_: Exception) {
                        null
                    }
                    productoId to vendedorId
                } }.awaitAll()
            }
            vendedoresPorProducto = propietarios.mapNotNull { (productoId, vendedorId) ->
                vendedorId?.let { productoId to it }
            }.toMap()
        }
    }
    LaunchedEffect(model.conversaciones) {
        val idInicial = pendienteInicial ?: return@LaunchedEffect
        if (model.conversaciones.any { it.idConversacion == idInicial }) {
            pendienteInicial = null
            model.seleccionarConversacion(idInicial)
        }
    }
    LifecycleStartEffect(model) {
        model.iniciarSondeo()
        onStopOrDispose { model.detenerSondeo() }
    }
    val abierta = model.conversaciones.find { it.idConversacion == model.conversacionSeleccionada }
    LaunchedEffect(abierta?.idConversacion) {
        onConversacionActivaCambiada(abierta?.idConversacion)
    }
    BackHandler(enabled = abierta != null) { if (!model.enviando) model.seleccionarConversacion(null) }
    val filtros = listOf("Todas", "Mis ventas", "Mis compras", "Con mensajes", "Sin mensajes", "No disponible")
    val conversacionesVisibles = model.conversaciones.filter { conversacion ->
        val coincideTexto = busqueda.isBlank() || conversacion.productoNombre.contains(busqueda.trim(), ignoreCase = true) ||
            conversacion.ultimoMensaje?.contenido?.contains(busqueda.trim(), ignoreCase = true) == true
        val coincideFiltro = when (filtroActivo) {
            "Mis ventas" -> usuarioId != null && vendedoresPorProducto[conversacion.productoId] == usuarioId
            "Mis compras" -> usuarioId != null && vendedoresPorProducto[conversacion.productoId]?.let { it != usuarioId } == true
            "Con mensajes" -> conversacion.ultimoMensaje != null
            "Sin mensajes" -> conversacion.ultimoMensaje == null
            "No disponible" -> conversacion.productoDisponible == false
            else -> true
        }
        coincideTexto && coincideFiltro
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .imePadding()
            .background(Color.White),
        verticalArrangement = Arrangement.spacedBy(0.dp)
    ) {
        if (abierta == null) {
            Column(
                Modifier.fillMaxWidth().padding(horizontal = 18.dp).padding(top = 10.dp, bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Consultas", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.SemiBold,
                            color = GrafitoConsultas)
                        Text("Tus compras y ventas en un solo lugar",
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = { model.cargar(true) }, enabled = !model.cargando && !model.enviando,
                        modifier = Modifier.size(44.dp).clip(RoundedCornerShape(10.dp)).background(CremaConsultas)) {
                        Icon(Icons.Default.Refresh, contentDescription = "Actualizar consultas", tint = GrafitoConsultas)
                    }
                }

                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(Modifier.size(42.dp).clip(RoundedCornerShape(10.dp)).background(CremaConsultas), contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.ChatBubbleOutline, contentDescription = null, tint = GrafitoConsultas, modifier = Modifier.size(22.dp))
                    }
                    Column(Modifier.weight(1f)) {
                        Text("Hablemos", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = GrafitoConsultas)
                        Text(if (esVendedor) "Responde consultas y coordina ventas." else "Pregunta por un producto y coordina con su vendedor.",
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("${model.conversaciones.size}", style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold, color = GrafitoConsultas)
                        Text("chats", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }

                OutlinedTextField(
                    value = busqueda,
                    onValueChange = { busqueda = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("Buscar producto o mensaje") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = RojoPulgaTecOscuro) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = GrafitoConsultas, unfocusedTextColor = GrafitoConsultas,
                        focusedBorderColor = MaterialTheme.colorScheme.primary, unfocusedBorderColor = BordeCalidoConsultas,
                        focusedLabelColor = GrafitoConsultas, cursorColor = GrafitoConsultas,
                        focusedContainerColor = Color.White, unfocusedContainerColor = Color.White
                    )
                )

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(end = 8.dp)) {
                    items(filtros) { filtro ->
                        FilterChip(
                            selected = filtroActivo == filtro,
                            onClick = { filtroActivo = filtro },
                            label = { Text(filtro) },
                            shape = RoundedCornerShape(10.dp),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = CremaConsultas,
                                selectedLabelColor = GrafitoConsultas,
                                selectedLeadingIconColor = GrafitoConsultas,
                                containerColor = Color.White,
                                labelColor = GrafitoConsultas
                            )
                        )
                    }
                }
            }
        } else {
            Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { model.seleccionarConversacion(null) }, enabled = !model.enviando) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver a consultas", tint = GrafitoConsultas)
                }
                Text(abierta.otroParticipanteNombre?.takeIf(String::isNotBlank) ?: "Conversación", modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold, color = GrafitoConsultas)
                IconButton(onClick = { model.cargarMensajes(abierta.idConversacion) }, enabled = !model.cargandoMensajes) {
                    Icon(Icons.Default.Refresh, contentDescription = "Actualizar mensajes", tint = GrafitoConsultas)
                }
            }
        }

        if (model.cargando) LinearProgressIndicator(Modifier.fillMaxWidth(), color = GrafitoConsultas)
        if (abierta == null || !esVendedor) {
            model.error?.let { error ->
                Text(error, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp))
            }
        }

        if (abierta == null) {
            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 4.dp, bottom = 18.dp),
                        verticalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                if (!model.cargando && model.error == null && conversacionesVisibles.isEmpty()) {
                    item(key = "sin-consultas") {
                        Column(Modifier.fillMaxWidth().padding(vertical = 36.dp), horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center) {
                                Box(Modifier.size(56.dp).clip(RoundedCornerShape(6.dp)).background(CremaConsultas), contentAlignment = Alignment.Center) {
                                    Icon(Icons.Default.ChatBubbleOutline, contentDescription = null, tint = GrafitoConsultas, modifier = Modifier.size(28.dp))
                                }
                                Text(if (busqueda.isBlank() && filtroActivo == "Todas") "Aún no tienes consultas" else "No encontramos conversaciones",
                                    style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold,
                                    color = GrafitoConsultas, modifier = Modifier.padding(top = 14.dp))
                                Text(if (busqueda.isBlank() && filtroActivo == "Todas") "Cuando alguien pregunte por un producto, aparecerá aquí."
                                    else "Prueba otro texto o cambia el filtro.", style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(top = 6.dp))
                        }
                    }
                }
                items(conversacionesVisibles, key = { it.idConversacion }) { c ->
                    Column(Modifier.fillMaxWidth().clickable(enabled = !model.enviando) {
                        model.seleccionarConversacion(c.idConversacion)
                    }) {
                        Row(
                            Modifier.fillMaxWidth().padding(vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            val imagen = ConfiguracionServidor.urlImagen(c.productoImagenUrl)
                            Box {
                                if (imagen != null) {
                                    AsyncImage(model = imagen, contentDescription = "Imagen de ${c.productoNombre}",
                                        contentScale = ContentScale.Crop, modifier = Modifier.size(60.dp).clip(RoundedCornerShape(8.dp)))
                                } else {
                                    Box(modifier = Modifier.size(60.dp).clip(RoundedCornerShape(8.dp)).background(CremaConsultas)) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(Icons.Default.ChatBubbleOutline, contentDescription = null, tint = GrafitoConsultas)
                                        }
                                    }
                                }
                                if (c.productoDisponible == false) {
                                    Box(Modifier.align(Alignment.BottomEnd).size(15.dp).background(MaterialTheme.colorScheme.error, CircleShape))
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(c.productoNombre, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold,
                                    color = GrafitoConsultas, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                val propietarioId = vendedoresPorProducto[c.productoId]
                                val etiquetaTipo = when {
                                    propietarioId == null -> null
                                    propietarioId == usuarioId -> "Venta"
                                    else -> "Compra"
                                }
                                etiquetaTipo?.let { Text(it, style = MaterialTheme.typography.labelSmall, color = EnlaceCalidoConsultas) }
                                Text(
                                    c.ultimoMensaje?.contenido ?: "Sin mensajes",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(c.otroParticipanteNombre?.takeIf(String::isNotBlank) ?: if (c.ultimoMensaje == null) "Nueva consulta" else c.ultimoMensaje.emisorRol.lowercase().replaceFirstChar(Char::uppercase),
                                        style = MaterialTheme.typography.labelSmall, color = GrafitoConsultas)
                                    if (c.productoDisponible != false) {
                                        Text("· Producto", style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                                if (c.productoDisponible == false) {
                                    Text("Producto no disponible", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                            Text(c.ultimoMensaje?.fecha?.let(::fechaHoraChatVisible).orEmpty(),
                                style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f), thickness = 1.dp)
                    }
                }
            }
        } else {
            val c = abierta
            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 4.dp)) {
                Row(
                    modifier = Modifier.padding(vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    val imagen = ConfiguracionServidor.urlImagen(c.productoImagenUrl)
                    if (imagen != null) {
                        AsyncImage(
                            model = imagen,
                            contentDescription = "Imagen de ${c.productoNombre}",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.size(56.dp).clip(MaterialTheme.shapes.small)
                        )
                    } else {
                        Box(Modifier.size(56.dp).clip(MaterialTheme.shapes.small).background(CremaConsultas), contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.ChatBubbleOutline, contentDescription = null, tint = GrafitoConsultas)
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(c.productoNombre, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold,
                            color = GrafitoConsultas, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(if (c.productoDisponible == false) "Producto no disponible" else "Consulta sobre este producto",
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1, overflow = TextOverflow.Ellipsis)
                        if (c.productoDisponible != false) {
                            TextButton(onClick = { onVerProducto(c.productoId) }, contentPadding = PaddingValues(0.dp),
                                colors = ButtonDefaults.textButtonColors(contentColor = GrafitoConsultas)) {
                                Text("Ver producto  ›")
                            }
                        }
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
            }

            // Lista de mensajes (LazyColumn para scroll fluido y eficiente con teclado)
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                contentPadding = PaddingValues(vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (model.tieneMensajesAnteriores) {
                    item {
                        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                            TextButton(
                                onClick = { model.cargarMensajes(c.idConversacion, model.paginaMensajes + 1) },
                                enabled = !model.cargandoMensajes
                            ) {
                                Text(if (model.cargandoMensajes) "Cargando…" else "Cargar mensajes anteriores")
                            }
                        }
                    }
                }
                if (model.cargandoMensajes) {
                    item {
                        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                    }
                }
                model.errorMensajes?.let { err ->
                    item { Text(err, color = MaterialTheme.colorScheme.error) }
                }

                items(model.mensajes, key = { it.id }) { m ->
                    val propio = usuarioId != null && m.emisorId == usuarioId
                    BoxWithConstraints(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = if (propio) Alignment.CenterEnd else Alignment.CenterStart
                    ) {
                        Surface(
                            modifier = Modifier.widthIn(max = maxWidth * 0.84f),
                            shape = if (propio) RoundedCornerShape(16.dp, 16.dp, 6.dp, 16.dp)
                                else RoundedCornerShape(16.dp, 16.dp, 16.dp, 6.dp),
                            color = if (propio) CremaConsultas else MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = "${if (propio) "Tú" else if (m.emisorRol.equals("VENDEDOR", ignoreCase = true)) "Vendedor" else "Cliente"} · ${fechaHoraChatVisible(m.fecha)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = m.contenido,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = GrafitoConsultas
                                )
                            }
                        }
                    }
                }
            }

            // Barra de entrada de mensaje fija abajo
            FormularioMensaje(model, null, c.idConversacion)
        }
    }
}
