package com.ejemplo.publicarproducto.view

import com.ejemplo.publicarproducto.domain.*
import com.ejemplo.publicarproducto.view.components.*
import com.ejemplo.publicarproducto.viewmodel.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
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
        tonalElevation = 6.dp,
        shadowElevation = 6.dp,
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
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
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier.weight(1f),
                    maxLines = 4
                )

                Button(
                    onClick = { model.enviar(productoId, conversacionId) },
                    enabled = !model.enviando && model.maximo != null &&
                        model.texto.trim().isNotEmpty() && model.texto.trim().length <= (model.maximo ?: 0),
                    shape = RoundedCornerShape(24.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Text(if (model.enviando) "Enviando…" else "Enviar")
                }
            }

            model.maximo?.let { max ->
                Text(
                    text = "${model.texto.length} / $max",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.align(Alignment.End)
                )
            }

            if (model.enviando || model.cargando) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }
            model.exito?.let { Text(it, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodySmall) }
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
    conversacionInicial: Long? = null
) {
    val model = consultasModel()
    var pendienteInicial by remember { mutableStateOf(conversacionInicial) }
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
    BackHandler(enabled = abierta != null) { if (!model.enviando) model.seleccionarConversacion(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .imePadding()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            if (abierta == null) {
                Text("Consultas", modifier = Modifier.weight(1f), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            } else {
                TextButton(onClick = { model.seleccionarConversacion(null) }, enabled = !model.enviando, modifier = Modifier.weight(1f)) {
                    Text("← Volver a consultas")
                }
            }
            TextButton(onClick = { model.cargar(true) }, enabled = !model.cargando && !model.enviando) {
                Text("Actualizar")
            }
        }

        if (model.cargando) LinearProgressIndicator(Modifier.fillMaxWidth())
        if (abierta == null || !esVendedor) {
            model.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        }

        if (abierta == null) {
            Text(
                text = if (esVendedor) "Consultas sobre tus publicaciones" else "Tus conversaciones sobre productos",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
            if (!model.cargando && model.error == null && model.conversaciones.isEmpty()) {
                Text("Aún no tienes consultas.")
            }
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(model.conversaciones, key = { it.idConversacion }) { c ->
                    Card(
                        onClick = { model.seleccionarConversacion(c.idConversacion) },
                        enabled = !model.enviando,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Row(
                            Modifier.fillMaxWidth().padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            val imagen = ConfiguracionServidor.urlImagen(c.productoImagenUrl)
                            if (imagen != null) {
                                AsyncImage(
                                    model = imagen,
                                    contentDescription = "Imagen de ${c.productoNombre}",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.size(64.dp).clip(RoundedCornerShape(8.dp))
                                )
                            } else {
                                Surface(
                                    modifier = Modifier.size(64.dp),
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text("Sin imagen", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(c.productoNombre, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(
                                    c.ultimoMensaje?.contenido ?: "Sin mensajes",
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text("Consulta #${c.idConversacion}", style = MaterialTheme.typography.labelSmall)
                                if (c.productoDisponible == false) {
                                    Text("Producto ya no disponible", color = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            }
        } else {
            val c = abierta
            // Cabecera de la conversación activa
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    val imagen = ConfiguracionServidor.urlImagen(c.productoImagenUrl)
                    if (imagen != null) {
                        AsyncImage(
                            model = imagen,
                            contentDescription = "Imagen de ${c.productoNombre}",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.size(56.dp).clip(RoundedCornerShape(8.dp))
                        )
                    } else {
                        Surface(
                            modifier = Modifier.size(56.dp),
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text("Img", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(c.productoNombre, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        if (c.productoDisponible != false) {
                            TextButton(onClick = { onVerProducto(c.productoId) }, contentPadding = PaddingValues(0.dp)) {
                                Text("Ver producto")
                            }
                        } else {
                            Text("Producto ya no disponible", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }

            // Lista de mensajes (LazyColumn para scroll fluido y eficiente con teclado)
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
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
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = if (propio) Alignment.CenterEnd else Alignment.CenterStart
                    ) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(0.85f),
                            shape = RoundedCornerShape(16.dp),
                            color = if (propio) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = "${m.emisorRol} · ${fechaHoraPedidoVisible(m.fecha)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = m.contenido,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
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
