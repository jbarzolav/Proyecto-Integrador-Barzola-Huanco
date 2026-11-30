
package com.ejemplo.publicarproducto.view

import com.ejemplo.publicarproducto.domain.*
import com.ejemplo.publicarproducto.view.components.*
import com.ejemplo.publicarproducto.viewmodel.*
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.ButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ejemplo.publicarproducto.model.ProductoResumenResponse
import com.ejemplo.publicarproducto.view.theme.FondoNeutro
import com.ejemplo.publicarproducto.view.theme.RojoPulgaTec
import com.ejemplo.publicarproducto.view.theme.RojoPulgaTecOscuro
import com.ejemplo.publicarproducto.view.theme.RojoPulgaTecSuave

/**
 * HU 16 - Chatbot de recomendaciones.
 * HU 17 - Consultas técnicas sobre componentes electrónicos.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatbotScreen(
    onSeleccionarProducto: (Long) -> Unit,
    modifier: Modifier = Modifier,
    onVolver: () -> Unit = {},
    viewModel: ChatbotViewModel = viewModel()
) {
    var consulta by rememberSaveable { mutableStateOf("") }
    val listaState = rememberLazyListState()

    LaunchedEffect(viewModel.mensajes.size, viewModel.enviando) {
        val ultimo = viewModel.mensajes.lastIndex
        if (ultimo >= 0) listaState.animateScrollToItem(ultimo)
    }

    Scaffold(
        modifier = modifier.fillMaxSize().imePadding(),
        containerColor = FondoNeutro,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Asistente PulgaTec", fontWeight = FontWeight.Bold)
                        Text("Compras y soporte técnico", style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.76f))
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onVolver) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver al inicio")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.secondary,
                    titleContentColor = MaterialTheme.colorScheme.onSecondary,
                    navigationIconContentColor = MaterialTheme.colorScheme.onSecondary
                )
            )
        },
        bottomBar = {
            Surface(color = FondoNeutro, shadowElevation = 8.dp) {
                Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = consulta,
                            onValueChange = { consulta = it },
                            placeholder = { Text(if (viewModel.modo == ModoChatbot.CONSULTAS_TECNICAS)
                                "Escribe tu pregunta" else "Busca un producto") },
                            modifier = Modifier.weight(1f),
                            maxLines = 3,
                            shape = MaterialTheme.shapes.large,
                            enabled = !viewModel.enviando,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                            keyboardActions = KeyboardActions(onSend = {
                                if (consulta.isNotBlank() && !viewModel.enviando) {
                                    viewModel.enviarConsulta(consulta.trim())
                                    consulta = ""
                                }
                            }),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = RojoPulgaTec,
                                focusedLabelColor = RojoPulgaTec,
                                cursorColor = RojoPulgaTec
                            )
                        )
                        FilledIconButton(
                            onClick = {
                                viewModel.enviarConsulta(consulta.trim())
                                consulta = ""
                            },
                            enabled = consulta.isNotBlank() && !viewModel.enviando,
                            shape = CircleShape,
                            modifier = Modifier.size(52.dp),
                            colors = androidx.compose.material3.IconButtonDefaults.filledIconButtonColors(
                                containerColor = RojoPulgaTec,
                                contentColor = com.ejemplo.publicarproducto.view.theme.GrafitoPulgaTec
                            )
                        ) {
                            if (viewModel.enviando) {
                                CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp, color = com.ejemplo.publicarproducto.view.theme.GrafitoPulgaTec)
                            } else {
                                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Enviar consulta")
                            }
                        }
                    }
                    Text("PulgaTec puede equivocarse. Verifica los datos importantes.",
                        style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 8.dp))
                }
            }
        }
    ) { innerPadding ->
        Column(Modifier.fillMaxSize().padding(innerPadding)) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = viewModel.modo == ModoChatbot.RECOMENDACIONES,
                    onClick = { viewModel.cambiarModo(ModoChatbot.RECOMENDACIONES) },
                    label = { Text("Recomendaciones") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    enabled = !viewModel.enviando,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(16.dp),
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = RojoPulgaTec,
                        selectedLabelColor = com.ejemplo.publicarproducto.view.theme.GrafitoPulgaTec, selectedLeadingIconColor = com.ejemplo.publicarproducto.view.theme.GrafitoPulgaTec)
                )
                FilterChip(
                    selected = viewModel.modo == ModoChatbot.CONSULTAS_TECNICAS,
                    onClick = { viewModel.cambiarModo(ModoChatbot.CONSULTAS_TECNICAS) },
                    label = { Text("Consultas técnicas") },
                    leadingIcon = { Icon(Icons.Default.Build, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    enabled = !viewModel.enviando,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(16.dp),
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = RojoPulgaTec,
                        selectedLabelColor = com.ejemplo.publicarproducto.view.theme.GrafitoPulgaTec, selectedLeadingIconColor = com.ejemplo.publicarproducto.view.theme.GrafitoPulgaTec)
                )
            }

            LazyColumn(
                state = listaState,
                modifier = Modifier.fillMaxWidth().weight(1f),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(start = 16.dp, end = 16.dp, bottom = 18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (viewModel.mensajes.isEmpty()) {
                    item(key = "chatbot-bienvenida") {
                        BienvenidaChatbot(
                            modo = viewModel.modo,
                            onElegir = { sugerencia ->
                                if (!viewModel.enviando) viewModel.enviarConsulta(sugerencia)
                            }
                        )
                    }
                }
                itemsIndexed(viewModel.mensajes, key = { index, _ -> "mensaje-$index" }) { indice, mensaje ->
                    BurbujaMensaje(
                        mensaje = mensaje,
                        onSeleccionarProducto = onSeleccionarProducto,
                        mostrarReintento = mensaje.esError && indice == viewModel.mensajes.lastIndex && !viewModel.enviando,
                        onReintentar = viewModel::reintentarUltimaConsulta
                    )
                }
                if (viewModel.enviando) {
                    item(key = "chatbot-escribiendo") { IndicadorEscribiendo() }
                }
            }
        }
    }
}

@Composable
private fun BienvenidaChatbot(modo: ModoChatbot, onElegir: (String) -> Unit) {
    Column(Modifier.fillMaxWidth().padding(top = 18.dp, bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Surface(shape = RoundedCornerShape(28.dp), color = RojoPulgaTec, modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(22.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(if (modo == ModoChatbot.CONSULTAS_TECNICAS) "Resuelve tus dudas técnicas" else "Encuentra lo que necesitas",
                    style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = com.ejemplo.publicarproducto.view.theme.GrafitoPulgaTec)
                Text(if (modo == ModoChatbot.CONSULTAS_TECNICAS)
                    "Pregunta sobre componentes electrónicos, compatibilidad y uso."
                    else "Cuéntame qué producto buscas, para qué lo necesitas y tu presupuesto.",
                    style = MaterialTheme.typography.bodyMedium, color = com.ejemplo.publicarproducto.view.theme.GrafitoPulgaTec.copy(alpha = 0.82f))
            }
        }
        Text("Prueba con una de estas consultas", style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold, color = RojoPulgaTecOscuro)
        val sugerencias = if (modo == ModoChatbot.CONSULTAS_TECNICAS) {
            listOf("¿Qué fuente necesito para una tira LED?", "¿Cuál es la diferencia entre Arduino Uno y Nano?")
        } else {
            listOf("Busco audífonos inalámbricos económicos", "Necesito un cargador USB-C de carga rápida")
        }
        sugerencias.forEach { sugerencia ->
            Surface(
                modifier = Modifier.fillMaxWidth().clickable { onElegir(sugerencia) },
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, RojoPulgaTecSuave)
            ) {
                Text(sugerencia, Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    style = MaterialTheme.typography.bodyMedium, color = RojoPulgaTecOscuro)
            }
        }
    }
}

@Composable
private fun IndicadorEscribiendo() {
    Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, RojoPulgaTecSuave)) {
        Row(Modifier.padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp, color = com.ejemplo.publicarproducto.view.theme.TurquesaTexto)
            Text("Preparando respuesta…", style = MaterialTheme.typography.bodySmall, color = RojoPulgaTecOscuro)
        }
    }
}

@Composable
private fun BurbujaMensaje(
    mensaje: ChatbotMensaje,
    onSeleccionarProducto: (Long) -> Unit,
    mostrarReintento: Boolean,
    onReintentar: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (mensaje.esUsuario) {
            Alignment.End
        } else {
            Alignment.Start
        }
    ) {
        Column(modifier = Modifier.widthIn(max = 320.dp)) {
            Text(
                text = when {
                    mensaje.esError -> "Aviso"
                    mensaje.esUsuario -> "Tú"
                    else -> "Asistente PulgaTec"
                },
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = RojoPulgaTecOscuro,
                modifier = Modifier.padding(start = 4.dp, bottom = 4.dp)
            )
            Surface(
                color = when {
                    mensaje.esError -> MaterialTheme.colorScheme.errorContainer
                    mensaje.esUsuario -> RojoPulgaTec
                    else -> MaterialTheme.colorScheme.surface
                },
                border = if (mensaje.esUsuario || mensaje.esError) null else BorderStroke(1.dp, RojoPulgaTecSuave),
                shape = RoundedCornerShape(
                    topStart = 22.dp,
                    topEnd = 22.dp,
                    bottomEnd = if (mensaje.esUsuario) 6.dp else 22.dp,
                    bottomStart = if (mensaje.esUsuario) 22.dp else 6.dp
                )
            ) {
                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                    Text(
                        text = mensaje.texto,
                        color = when {
                            mensaje.esError -> MaterialTheme.colorScheme.onErrorContainer
                            mensaje.esUsuario -> com.ejemplo.publicarproducto.view.theme.GrafitoPulgaTec
                            else -> MaterialTheme.colorScheme.onSurface
                        },
                        fontSize = 16.sp,
                        lineHeight = 22.sp
                    )
                    if (mostrarReintento) {
                        TextButton(onClick = onReintentar,
                            colors = ButtonDefaults.textButtonColors(contentColor = com.ejemplo.publicarproducto.view.theme.TurquesaTexto)) { Text("Reintentar") }
                    }
                }
            }

            // Las tarjetas tienen su propio ancho: no quedan apretadas dentro del texto.
            if (mensaje.productos.isNotEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    mensaje.productos.forEach { producto ->
                        TarjetaProducto(
                            producto = producto,
                            onClick = { producto.id?.let(onSeleccionarProducto) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TarjetaProducto(
    producto: ProductoResumenResponse,
    onClick: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(1.dp, RojoPulgaTecSuave),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = producto.nombre.orEmpty(),
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                color = RojoPulgaTecOscuro
            )

            Text(
                text = "S/ ${producto.precio ?: "0.00"}",
                fontWeight = FontWeight.SemiBold,
                color = com.ejemplo.publicarproducto.view.theme.TurquesaTexto,
                fontSize = 14.sp
            )

            producto.categoria?.let { categoria ->
                Text(
                    text = categoria,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Text(
                text = "Ver producto →",
                fontSize = 11.sp,
                color = com.ejemplo.publicarproducto.view.theme.TurquesaTexto,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}
