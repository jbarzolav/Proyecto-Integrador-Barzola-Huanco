package com.ejemplo.publicarproducto.view

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ejemplo.publicarproducto.model.PedidoResponse
import com.ejemplo.publicarproducto.view.theme.RojoPulgaTec
import com.ejemplo.publicarproducto.view.theme.RojoPulgaTecOscuro
import com.ejemplo.publicarproducto.viewmodel.MisPedidosViewModel

/** Calificación y reseñas del pedido: usa los endpoints existentes del backend. */
@Composable
internal fun ExperienciaPedidoSection(
    pedido: PedidoResponse,
    viewModel: MisPedidosViewModel,
    modifier: Modifier = Modifier,
    soloLectura: Boolean = pedido.estado != "ENTREGADO"
) {
    val idPedido = pedido.idPedido ?: return
    val resenas = pedido.resenas.orEmpty()
    if (soloLectura && pedido.calificacion == null && resenas.isEmpty()) return
    var expandido by rememberSaveable(idPedido) { mutableStateOf(false) }
    var calificacion by rememberSaveable(idPedido) {
        mutableStateOf(pedido.calificacion?.valor ?: 0)
    }
    var destino by rememberSaveable(idPedido) { mutableStateOf("PRODUCTO") }
    var texto by rememberSaveable(idPedido) { mutableStateOf("") }
    var menuDestino by remember { mutableStateOf(false) }
    var editandoResena by rememberSaveable(idPedido, destino) { mutableStateOf(false) }
    var textoEdicion by rememberSaveable(idPedido, destino) { mutableStateOf("") }

    LaunchedEffect(pedido.calificacion?.valor) {
        pedido.calificacion?.valor?.let { calificacion = it }
    }

    val resena = resenas.firstOrNull { it.destino.equals(destino, ignoreCase = true) }
    LaunchedEffect(resena?.texto, resena?.fechaModificacion) {
        if (resena != null && editandoResena && resena.texto == textoEdicion.trim()) {
            editandoResena = false
        }
    }
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        TextButton(onClick = { expandido = !expandido }, modifier = Modifier.fillMaxWidth()) {
            Text(
                if (pedido.calificacion != null || resenas.isNotEmpty()) "Tu experiencia"
                else "Calificar compra y escribir reseña",
                modifier = Modifier.weight(1f), fontWeight = FontWeight.SemiBold,
                color = RojoPulgaTecOscuro
            )
            Text(if (expandido) "Ocultar" else "Abrir", color = com.ejemplo.publicarproducto.view.theme.TurquesaTexto)
        }

        if (expandido) {
            if (soloLectura) {
                pedido.calificacion?.valor?.let { valor ->
                    Text("Tu calificación", fontWeight = FontWeight.SemiBold, color = RojoPulgaTecOscuro)
                    Text("$valor de 5 estrellas", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                resenas.forEach { guardada ->
                    val titulo = when (guardada.destino?.uppercase()) {
                        "PRODUCTO" -> "Reseña anterior del producto"
                        "VENDEDOR" -> "Reseña anterior del vendedor"
                        else -> "Reseña anterior"
                    }
                    Text(titulo, fontWeight = FontWeight.SemiBold, color = RojoPulgaTecOscuro)
                    guardada.texto?.takeIf(String::isNotBlank)?.let { comentario ->
                        Text(comentario, color = MaterialTheme.colorScheme.onSurface)
                    }
                }
                return@Column
            }

            Text(
                if (pedido.calificacion != null) "Tu calificación" else "Califica tu compra",
                fontWeight = FontWeight.SemiBold,
                color = RojoPulgaTecOscuro
            )
            if (pedido.calificacion != null) {
                Text("Calificaste ${pedido.calificacion.valor ?: 0} de 5 estrellas.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    (1..5).forEach { estrella ->
                        TextButton(
                            onClick = { calificacion = estrella },
                            enabled = !viewModel.guardando,
                            modifier = Modifier.semantics {
                                contentDescription = "Calificar con $estrella ${if (estrella == 1) "estrella" else "estrellas"}"
                            }
                        ) {
                            Text(
                                if (estrella <= calificacion) "★" else "☆",
                                fontSize = 28.sp,
                                color = if (estrella <= calificacion) androidx.compose.ui.graphics.Color(0xFFF2AE00)
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                Button(
                    onClick = { viewModel.calificarPedido(idPedido, calificacion) },
                    enabled = calificacion in 1..5 && !viewModel.guardando,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = RojoPulgaTec, contentColor = com.ejemplo.publicarproducto.view.theme.GrafitoPulgaTec)
                ) { Text(if (viewModel.guardando) "Guardando…" else "Guardar calificación") }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Reseña sobre", fontWeight = FontWeight.SemiBold, color = RojoPulgaTecOscuro)
                TextButton(onClick = { menuDestino = true }, enabled = !viewModel.guardando) {
                    Text(if (destino == "PRODUCTO") "Producto ▾" else "Vendedor ▾", color = com.ejemplo.publicarproducto.view.theme.TurquesaTexto)
                }
                DropdownMenu(expanded = menuDestino, onDismissRequest = { menuDestino = false }) {
                    DropdownMenuItem(text = { Text("Producto") }, onClick = {
                        destino = "PRODUCTO"; editandoResena = false; menuDestino = false
                    })
                    DropdownMenuItem(text = { Text("Vendedor") }, onClick = {
                        destino = "VENDEDOR"; editandoResena = false; menuDestino = false
                    })
                }
            }

            if (resena != null && !editandoResena) {
                Text(resena.texto.orEmpty(), color = MaterialTheme.colorScheme.onSurface)
                TextButton(onClick = {
                    textoEdicion = resena.texto.orEmpty()
                    editandoResena = true
                }, enabled = !viewModel.guardando) {
                    Text("Editar reseña", color = com.ejemplo.publicarproducto.view.theme.TurquesaTexto)
                }
            } else {
                val contenido = if (resena != null) textoEdicion else texto
                OutlinedTextField(
                    value = contenido,
                    onValueChange = { nuevo ->
                        if (nuevo.length <= 1000) {
                            if (resena != null) textoEdicion = nuevo else texto = nuevo
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !viewModel.guardando,
                    minLines = 3,
                    maxLines = 5,
                    placeholder = { Text("Cuéntanos tu experiencia") },
                    supportingText = { Text("${contenido.length} / 1000") },
                    keyboardOptions = KeyboardOptions.Default,
                    shape = RoundedCornerShape(8.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = RojoPulgaTec,
                        focusedLabelColor = RojoPulgaTec,
                        cursorColor = RojoPulgaTec
                    )
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            if (resena != null) {
                                viewModel.editarResena(idPedido, resena.id ?: return@Button, textoEdicion)
                            } else {
                                viewModel.resenarPedido(idPedido, destino, texto)
                            }
                        },
                        enabled = contenido.trim().isNotEmpty() && !viewModel.guardando,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = RojoPulgaTec, contentColor = com.ejemplo.publicarproducto.view.theme.GrafitoPulgaTec)
                    ) {
                        Text(when {
                            viewModel.guardando -> "Guardando…"
                            resena != null -> "Guardar cambios"
                            else -> "Publicar reseña"
                        })
                    }
                    if (resena != null) {
                        TextButton(onClick = { editandoResena = false }, enabled = !viewModel.guardando) {
                            Text("Cancelar", color = com.ejemplo.publicarproducto.view.theme.TurquesaTexto)
                        }
                    }
                }
            }
        }
    }
}
