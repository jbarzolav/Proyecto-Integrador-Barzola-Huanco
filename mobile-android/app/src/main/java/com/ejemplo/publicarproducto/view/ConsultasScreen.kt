package com.ejemplo.publicarproducto.view

import com.ejemplo.publicarproducto.domain.*
import com.ejemplo.publicarproducto.view.components.*
import com.ejemplo.publicarproducto.viewmodel.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.background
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
import coil.compose.AsyncImage
import com.ejemplo.publicarproducto.model.remote.ConfiguracionServidor
import com.ejemplo.publicarproducto.view.theme.RojoPulgaTecOscuro
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val GrafitoConsultas = Color(0xFF292B30)
private val CremaConsultas = Color(0xFFFFF4C7)
private val BordeCalidoConsultas = Color(0xFFE6E0D2)
private val EnlaceCalidoConsultas = Color(0xFF725400)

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
        shadowElevation = 10.dp,
        color = Color(0xFFFFFEFA),
        shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp),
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
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Default),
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

                IconButton(
                    onClick = { model.enviar(productoId, conversacionId) },
                    enabled = !model.enviando && model.maximo != null &&
                        model.texto.trim().isNotEmpty() && model.texto.trim().length <= (model.maximo ?: 0),
                    modifier = Modifier.size(52.dp).background(
                        if (model.enviando) MaterialTheme.colorScheme.surfaceVariant else GrafitoConsultas,
                        CircleShape
                    )
                ) {
                    if (model.enviando) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                    else Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Enviar mensaje", tint = Color.White)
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
    modifier: Modifier = Modifier,
    onVerProducto: (Long) -> Unit = {},
    conversacionInicial: Long? = null,
    onConversacionActivaCambiada: (Long?) -> Unit = {}
) {
    val model = consultasModel()
    var pendienteInicial by remember { mutableStateOf(conversacionInicial) }
    var busqueda by rememberSaveable { mutableStateOf("") }
    var filtroActivo by rememberSaveable { mutableStateOf("Todas") }
    LaunchedEffect(Unit) { model.cargar(true) }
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
    val filtros = listOf("Todas", "Con mensajes", "Sin mensajes", "No disponible")
    val conversacionesVisibles = model.conversaciones.filter { conversacion ->
        val coincideTexto = busqueda.isBlank() || conversacion.productoNombre.contains(busqueda.trim(), ignoreCase = true) ||
            conversacion.ultimoMensaje?.contenido?.contains(busqueda.trim(), ignoreCase = true) == true
        val coincideFiltro = when (filtroActivo) {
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
            .background(MaterialTheme.colorScheme.background),
        verticalArrangement = Arrangement.spacedBy(0.dp)
    ) {
        if (abierta == null) {
            Column(
                Modifier.fillMaxWidth().padding(horizontal = 18.dp).padding(top = 10.dp, bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Consultas", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold,
                            color = RojoPulgaTecOscuro)
                        Text(if (esVendedor) "Conversa con quienes buscan tus productos" else "Tus conversaciones de compra",
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = { model.cargar(true) }, enabled = !model.cargando && !model.enviando,
                        modifier = Modifier.size(46.dp).background(CremaConsultas, CircleShape)) {
                        Icon(Icons.Default.Refresh, contentDescription = "Actualizar consultas", tint = RojoPulgaTecOscuro)
                    }
                }

                Card(
                    shape = RoundedCornerShape(28.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondary),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(Modifier.fillMaxWidth().padding(18.dp), verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                                Surface(shape = MaterialTheme.shapes.large, color = Color.White.copy(alpha = 0.76f), modifier = Modifier.size(52.dp)) {
                            Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Default.ChatBubbleOutline, contentDescription = null, tint = GrafitoConsultas, modifier = Modifier.size(26.dp))
                            }
                        }
                        Column(Modifier.weight(1f)) {
                            Text("Hablemos", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSecondary)
                            Text(if (esVendedor) "Responde consultas y coordina ventas." else "Pregunta por un producto y coordina con su vendedor.",
                                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSecondary.copy(alpha = 0.78f))
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("${model.conversaciones.size}", style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSecondary)
                            Text("chats", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSecondary.copy(alpha = 0.75f))
                        }
                    }
                }

                OutlinedTextField(
                    value = busqueda,
                    onValueChange = { busqueda = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("Buscar producto o mensaje") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = RojoPulgaTecOscuro) },
                    singleLine = true,
                    shape = MaterialTheme.shapes.medium
                )

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(end = 8.dp)) {
                    items(filtros) { filtro ->
                        FilterChip(
                            selected = filtroActivo == filtro,
                            onClick = { filtroActivo = filtro },
                            label = { Text(filtro) },
                            shape = RoundedCornerShape(50.dp),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = GrafitoConsultas,
                                selectedLabelColor = Color.White,
                                selectedLeadingIconColor = Color.White
                            )
                        )
                    }
                }
            }
        } else {
            Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { model.seleccionarConversacion(null) }, enabled = !model.enviando) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver a consultas", tint = RojoPulgaTecOscuro)
                }
                Text("Conversación", modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold, color = RojoPulgaTecOscuro)
                IconButton(onClick = { model.cargarMensajes(abierta.idConversacion) }, enabled = !model.cargandoMensajes) {
                    Icon(Icons.Default.Refresh, contentDescription = "Actualizar mensajes", tint = RojoPulgaTecOscuro)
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
                        Card(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 18.dp),
                            shape = RoundedCornerShape(28.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(Modifier.fillMaxWidth().padding(28.dp), horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center) {
                                Surface(shape = CircleShape, color = CremaConsultas, modifier = Modifier.size(76.dp)) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Default.ChatBubbleOutline, contentDescription = null, tint = RojoPulgaTecOscuro, modifier = Modifier.size(34.dp))
                                    }
                                }
                                Text(if (busqueda.isBlank() && filtroActivo == "Todas") "Aún no tienes consultas" else "No encontramos conversaciones",
                                    style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold,
                                    color = RojoPulgaTecOscuro, modifier = Modifier.padding(top = 16.dp))
                                Text(if (busqueda.isBlank() && filtroActivo == "Todas") "Cuando alguien pregunte por un producto, aparecerá aquí."
                                    else "Prueba otro texto o cambia el filtro.", style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(top = 6.dp))
                            }
                        }
                    }
                }
                items(conversacionesVisibles, key = { it.idConversacion }) { c ->
                    Card(
                        onClick = { model.seleccionarConversacion(c.idConversacion) },
                        enabled = !model.enviando,
                        shape = MaterialTheme.shapes.large,
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Row(
                            Modifier.fillMaxWidth().padding(horizontal = 11.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            val imagen = ConfiguracionServidor.urlImagen(c.productoImagenUrl)
                            Box {
                                if (imagen != null) {
                                    AsyncImage(model = imagen, contentDescription = "Imagen de ${c.productoNombre}",
                                        contentScale = ContentScale.Crop, modifier = Modifier.size(68.dp).clip(MaterialTheme.shapes.medium))
                                } else {
                                    Surface(modifier = Modifier.size(68.dp), shape = MaterialTheme.shapes.medium, color = CremaConsultas) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(Icons.Default.ChatBubbleOutline, contentDescription = null, tint = RojoPulgaTecOscuro)
                                        }
                                    }
                                }
                                if (c.productoDisponible == false) {
                                    Box(Modifier.align(Alignment.BottomEnd).size(15.dp).background(MaterialTheme.colorScheme.error, CircleShape))
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(c.productoNombre, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold,
                                    color = RojoPulgaTecOscuro, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    c.ultimoMensaje?.contenido ?: "Sin mensajes",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(if (c.ultimoMensaje == null) "Nueva consulta" else c.ultimoMensaje.emisorRol.lowercase().replaceFirstChar(Char::uppercase),
                                        style = MaterialTheme.typography.labelSmall, color = EnlaceCalidoConsultas)
                                    Text("· ${if (c.productoDisponible == false) "No disponible" else "Producto"}", style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                if (c.productoDisponible == false) {
                                    Text("Producto no disponible", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                            Text(c.ultimoMensaje?.fecha?.let(::fechaHoraChatVisible).orEmpty(),
                                style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        } else {
            val c = abierta
            Card(shape = MaterialTheme.shapes.large, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondary),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)) {
                Row(
                    modifier = Modifier.padding(13.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    val imagen = ConfiguracionServidor.urlImagen(c.productoImagenUrl)
                    if (imagen != null) {
                        AsyncImage(
                            model = imagen,
                            contentDescription = "Imagen de ${c.productoNombre}",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.size(62.dp).clip(MaterialTheme.shapes.medium)
                        )
                    } else {
                        Surface(
                            modifier = Modifier.size(62.dp),
                            shape = MaterialTheme.shapes.medium,
                            color = GrafitoConsultas
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Default.ChatBubbleOutline, contentDescription = null, tint = Color.White)
                            }
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(c.productoNombre, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(if (c.productoDisponible == false) "Producto no disponible" else "Consulta sobre este producto",
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSecondary.copy(alpha = 0.76f),
                            maxLines = 1, overflow = TextOverflow.Ellipsis)
                        if (c.productoDisponible != false) {
                            TextButton(onClick = { onVerProducto(c.productoId) }, contentPadding = PaddingValues(0.dp),
                                colors = ButtonDefaults.textButtonColors(contentColor = EnlaceCalidoConsultas)) {
                                Text("Ver producto  ›")
                            }
                        }
                    }
                }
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
                    val propio = m.emisorRol == (if (esVendedor) "VENDEDOR" else "CLIENTE")
                    BoxWithConstraints(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = if (propio) Alignment.CenterEnd else Alignment.CenterStart
                    ) {
                        Surface(
                            modifier = Modifier.widthIn(max = maxWidth * 0.84f),
                            shape = if (propio) RoundedCornerShape(22.dp, 22.dp, 6.dp, 22.dp)
                                else RoundedCornerShape(22.dp, 22.dp, 22.dp, 6.dp),
                                color = if (propio) GrafitoConsultas else MaterialTheme.colorScheme.surface
                        ) {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = "${if (propio) "Tú" else if (esVendedor) "Cliente" else "Vendedor"} · ${fechaHoraChatVisible(m.fecha)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (propio) Color.White.copy(alpha = 0.8f) else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = m.contenido,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (propio) Color.White else MaterialTheme.colorScheme.onSurface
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
