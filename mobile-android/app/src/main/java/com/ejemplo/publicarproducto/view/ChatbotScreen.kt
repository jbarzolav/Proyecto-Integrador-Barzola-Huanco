
package com.ejemplo.publicarproducto.view

import com.ejemplo.publicarproducto.domain.*
import com.ejemplo.publicarproducto.view.components.*
import com.ejemplo.publicarproducto.viewmodel.*
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ejemplo.publicarproducto.model.ProductoResumenResponse
import com.ejemplo.publicarproducto.view.theme.VerdePrecio

/**
 * HU 16 - Chatbot de recomendaciones.
 * HU 17 - Consultas técnicas sobre componentes electrónicos.
 */
@Composable
fun ChatbotScreen(
    onSeleccionarProducto: (Long) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ChatbotViewModel = viewModel()
) {
    var consulta by remember { mutableStateOf("") }
    val listaState = rememberLazyListState()

    LaunchedEffect(viewModel.mensajes.size) {
        val ultimo = viewModel.mensajes.indices.lastOrNull() ?: 0
        listaState.animateScrollToItem(ultimo)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "🤖 Asistente PulgaTec",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )

        Text(
            text = "Busca productos o resuelve dudas sobre componentes electrónicos.",
            style = MaterialTheme.typography.bodyMedium
        )

        // HU 16 y HU 17 - Selección del modo del chatbot.
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = viewModel.modo == ModoChatbot.RECOMENDACIONES,
                onClick = {
                    viewModel.cambiarModo(ModoChatbot.RECOMENDACIONES)
                },
                label = { Text("🛒 Recomendaciones") },
                enabled = !viewModel.enviando,
                modifier = Modifier.weight(1f)
            )

            FilterChip(
                selected = viewModel.modo == ModoChatbot.CONSULTAS_TECNICAS,
                onClick = {
                    viewModel.cambiarModo(ModoChatbot.CONSULTAS_TECNICAS)
                },
                label = { Text("🔧 Consultas técnicas") },
                enabled = !viewModel.enviando,
                modifier = Modifier.weight(1f)
            )
        }

        LazyColumn(
            state = listaState,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            itemsIndexed(viewModel.mensajes) { indice, mensaje ->
                BurbujaMensaje(
                    mensaje = mensaje,
                    onSeleccionarProducto = onSeleccionarProducto,
                    mostrarReintento = mensaje.esError && indice == viewModel.mensajes.lastIndex && !viewModel.enviando,
                    onReintentar = viewModel::reintentarUltimaConsulta
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = consulta,
                onValueChange = { consulta = it },
                placeholder = {
                    Text(
                        if (viewModel.modo == ModoChatbot.CONSULTAS_TECNICAS) {
                            "Escribe tu pregunta..."
                        } else {
                            "Busca un producto..."
                        }
                    )
                },
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = {
                    if (consulta.isNotBlank() && !viewModel.enviando) {
                        viewModel.enviarConsulta(consulta)
                        consulta = ""
                    }
                }),
                modifier = Modifier.weight(1f)
            )

            FilledIconButton(
                onClick = {
                    viewModel.enviarConsulta(consulta)
                    consulta = ""
                },
                enabled = consulta.isNotBlank() && !viewModel.enviando,
                shape = CircleShape,
                modifier = Modifier.size(52.dp)
            ) {
                if (viewModel.enviando) {
                    CircularProgressIndicator(
                        modifier = Modifier
                            .height(18.dp)
                            .width(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                } else {
                    Icon(
                        Icons.AutoMirrored.Filled.Send,
                        contentDescription = "Enviar consulta",
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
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
            Surface(
                color = when {
                    mensaje.esError -> MaterialTheme.colorScheme.errorContainer
                    mensaje.esUsuario -> MaterialTheme.colorScheme.primary
                    else -> MaterialTheme.colorScheme.surfaceVariant
                },
                shape = RoundedCornerShape(
                    topStart = 16.dp,
                    topEnd = 16.dp,
                    bottomEnd = if (mensaje.esUsuario) 4.dp else 16.dp,
                    bottomStart = if (mensaje.esUsuario) 16.dp else 4.dp
                )
            ) {
                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                    Text(
                        text = mensaje.texto,
                        color = when {
                            mensaje.esError -> MaterialTheme.colorScheme.onErrorContainer
                            mensaje.esUsuario -> MaterialTheme.colorScheme.onPrimary
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        fontSize = 16.sp,
                        lineHeight = 22.sp
                    )
                    if (mostrarReintento) {
                        TextButton(onClick = onReintentar) { Text("Reintentar") }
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
        shape = MaterialTheme.shapes.medium,
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            MaterialTheme.colorScheme.outlineVariant
        ),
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
                fontSize = 14.sp
            )

            Text(
                text = "S/ ${producto.precio ?: "0.00"}",
                fontWeight = FontWeight.SemiBold,
                color = VerdePrecio,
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
                text = "Tocar para ver el detalle →",
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}
