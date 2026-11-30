package com.ejemplo.publicarproducto.view

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ejemplo.publicarproducto.model.remote.PagoGrupo
import com.ejemplo.publicarproducto.viewmodel.EntregaViewModel

import com.ejemplo.publicarproducto.view.theme.AzulNocheTecsup
import com.ejemplo.publicarproducto.view.theme.TurquesaTecsup
import kotlinx.coroutines.delay

/**
 * Detalle del cobro y de la entrega de un pedido (HU 63 / HU 64 / HU 65).
 * Presentación abierta para el comprador y controles agrupados para el vendedor.
 */
@Composable
fun CoordinarEntrega(
    id: Long,
    vendedor: Boolean,
    abrirChatInicial: Boolean = false,
    onChatInicialAbierto: () -> Unit = {},
    compacto: Boolean = false,
    mostrarBotonChat: Boolean = true,
    onAbrirChat: () -> Unit = {},
    estadoPedido: String? = null,
    onPagoActualizado: (PagoGrupo?) -> Unit = {}
) {
    val vm: EntregaViewModel = viewModel(key = "entrega-$vendedor-$id")
    var abierto by remember(id) { mutableStateOf(false) }
    val pago = vm.resumen
    LaunchedEffect(id, estadoPedido) { vm.cargar(id) }
    if (!compacto) {
        LaunchedEffect(id) {
            while (true) {
                delay(10_000)
                vm.cargar(id)
            }
        }
    }

    LaunchedEffect(id, abrirChatInicial, pago?.puedeCoordinar) {
        if (abrirChatInicial && pago?.puedeCoordinar == true) {
            abierto = true
            vm.abrirChat(id)
            onChatInicialAbierto()
        }
    }
    var confirmandoCobro by remember(id) { mutableStateOf(false) }
    var rechazando by remember(id) { mutableStateOf(false) }
    var motivo by remember(id) { mutableStateOf("") }
    var confirmandoReembolso by remember(id) { mutableStateOf(false) }

    LifecycleStartEffect(abierto, vm.hilo?.idPedido) {
        if (abierto && vm.hilo != null) vm.iniciarSondeo()
        onStopOrDispose { vm.detenerSondeo() }
    }

    LaunchedEffect(pago) { onPagoActualizado(pago) }

    if (compacto && pago == null) {
        OutlinedButton(onClick = {}, enabled = false, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Coordinar")
        }
    } else if (compacto && pago != null) {
        OutlinedButton(
            onClick = onAbrirChat,
            enabled = pago.puedeCoordinar && !vm.ocupado,
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Coordinar")
        }
    } else if (pago != null) {
        // El comprador ve la información integrada en la página; el vendedor conserva
        // un bloque de herramientas para las acciones de cobro y coordinación.
        Surface(
            color = if (vendedor) Color.White else Color.Transparent,
            shape = if (vendedor) RoundedCornerShape(8.dp) else RectangleShape,
            shadowElevation = if (vendedor) 2.dp else 0.dp,
            tonalElevation = 0.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // El comprador ya ve el número y el total en su resumen: aquí solo necesita
                // entender cómo pagó y qué sigue con la entrega. El vendedor conserva sus datos operativos.
                Surface(
                    color = if (vendedor) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent,
                    shape = if (vendedor) RoundedCornerShape(8.dp) else RectangleShape,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (vendedor) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Pago de la compra", fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer)
                                pago.metodoPago?.let {
                                    Text("Método: ${if (it == "EFECTIVO") "Efectivo" else "Yape"} · ${pago.moneda} ${pago.total}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer)
                                }
                            }
                            Text(pago.estadoPago.orEmpty(), fontWeight = FontWeight.Bold, fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.primary)
                        }
                    } else {
                        Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Pago", fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.titleMedium,
                                color = AzulNocheTecsup)
                            val metodo = if (pago.metodoPago == "EFECTIVO") "Efectivo" else "Yape"
                            val estado = estadoLegible(pago.estadoPago)
                            val colorCancelado = MaterialTheme.colorScheme.error
                            Text(
                                buildAnnotatedString {
                                    append("$metodo · ")
                                    if (pago.estadoPago == "CANCELADO") {
                                        withStyle(SpanStyle(color = colorCancelado, fontWeight = FontWeight.SemiBold)) {
                                            append(estado)
                                        }
                                    } else {
                                        append(estado)
                                    }
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (!pago.puedeCoordinar && pago.estadoEntrega == "REGISTRADO") {
                                Text(
                                    "La coordinación se habilitará cuando el vendedor acepte el pedido.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                pago.estadoReembolso?.let {
                    Text("Devolución: ${if (it == "EN_TRAMITE") "En trámite" else it.lowercase().replace('_', ' ')}",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }

                // Vendedor: cobra (Yape confirmado o efectivo entregado)
                if (pago.estadoPago == "PENDIENTE_YAPE") {
                    Text(
                        "El chat estará disponible cuando se confirme el cobro por Yape.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (vendedor && (pago.estadoPago == "PENDIENTE_YAPE" || pago.estadoPago == "PENDIENTE_EFECTIVO")) {
                    if (pago.estadoPago == "PENDIENTE_YAPE") {
                        Text(
                            if (pago.codigoOperacion.isNullOrBlank()) "El comprador aún no registra el código Yape."
                            else "Código de comprobante: ${pago.codigoOperacion}",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        if (!pago.codigoOperacion.isNullOrBlank()) {
                            Text(
                                "Verifica el comprobante recibido en tu Yape antes de confirmar.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        pago.comentarioPago?.let {
                            Text("Comentario del comprador: $it", style = MaterialTheme.typography.bodySmall)
                        }
                    } else {
                        Text(
                            if (pago.estadoEntrega == "EN_PROCESO") "Cobra en efectivo al entregar el producto."
                            else "Acepta la compra primero; el cobro en efectivo se confirma al entregar.",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            enabled = !vm.ocupado && (
                                (pago.estadoPago == "PENDIENTE_EFECTIVO" && pago.estadoEntrega == "EN_PROCESO")
                                    || (pago.estadoPago == "PENDIENTE_YAPE" && !pago.codigoOperacion.isNullOrBlank())
                            ),
                            onClick = { confirmandoCobro = true },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                when {
                                    pago.estadoPago == "PENDIENTE_EFECTIVO" && pago.estadoEntrega != "EN_PROCESO" -> "Acepta la compra primero"
                                    pago.estadoPago == "PENDIENTE_EFECTIVO" -> "Cobrar efectivo"
                                    else -> "Confirmar Yape"
                                }
                            )
                        }

                        if (pago.estadoPago == "PENDIENTE_YAPE" && !pago.codigoOperacion.isNullOrBlank()) {
                            OutlinedButton(
                                enabled = !vm.ocupado,
                                onClick = { rechazando = true },
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
                            ) {
                                Text("Rechazar")
                            }
                        }
                    }

                    if (confirmandoCobro) {
                        AlertDialog(
                            onDismissRequest = { confirmandoCobro = false },
                            title = { Text(if (pago.estadoPago == "PENDIENTE_EFECTIVO") "Cobro en efectivo" else "Confirmar cobro Yape") },
                            text = { Text("Confirma que recibiste ${pago.moneda} ${pago.total}. La compra quedará como pagada.") },
                            confirmButton = { TextButton(enabled = !vm.ocupado, onClick = { confirmandoCobro = false; vm.confirmarCobro(pago) }) { Text("Confirmar") } },
                            dismissButton = { TextButton(onClick = { confirmandoCobro = false }) { Text("Volver") } }
                        )
                    }

                    if (rechazando) {
                        AlertDialog(
                            onDismissRequest = { rechazando = false },
                            title = { Text("Rechazar comprobante") },
                            text = {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("Indica por qué no coincide el comprobante Yape.")
                                    OutlinedTextField(motivo, { if (it.length <= 120) motivo = it }, label = { Text("Motivo") }, singleLine = true, enabled = !vm.ocupado, modifier = Modifier.fillMaxWidth())
                                }
                            },
                            confirmButton = { TextButton(enabled = !vm.ocupado, onClick = { rechazando = false; vm.rechazarComprobante(pago, motivo); motivo = "" }) { Text("Rechazar") } },
                            dismissButton = { TextButton(onClick = { rechazando = false }) { Text("Volver") } }
                        )
                    }
                }

                // Comprador: pide la devolución mientras no esté entregado
                if (!vendedor && pago.estadoPago == "PAGADO" && pago.estadoEntrega != "ENTREGADO") {
                    if (pago.estadoReembolso == "EN_TRAMITE") {
                        Text("Devolución en trámite: espera la respuesta del vendedor.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                    } else {
                        OutlinedButton(
                            enabled = !vm.ocupado,
                            onClick = { confirmandoReembolso = true },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Solicitar reembolso")
                        }
                    }
                    if (confirmandoReembolso) {
                        AlertDialog(
                            onDismissRequest = { confirmandoReembolso = false },
                            title = { Text("Solicitar devolución") },
                            text = { Text("Se solicitará la devolución de ${pago.moneda} ${pago.total} para este pedido.") },
                            confirmButton = { TextButton(onClick = { confirmandoReembolso = false; vm.solicitar(pago) }) { Text("Confirmar") } },
                            dismissButton = { TextButton(onClick = { confirmandoReembolso = false }) { Text("Volver") } }
                        )
                    }
                }

                // Vendedor: resuelve devolución
                if (vendedor && pago.estadoReembolso == "EN_TRAMITE") {
                    Text("Devolución solicitada por el comprador.", style=MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(enabled = !vm.ocupado, onClick = { vm.devolver(pago, true) }, modifier = Modifier.weight(1f)) { Text("Aprobar") }
                        OutlinedButton(enabled = !vm.ocupado, onClick = { vm.devolver(pago, false) }, modifier = Modifier.weight(1f)) { Text("Rechazar") }
                    }
                }

                // Botón de Chat y Punto de encuentro
                if (mostrarBotonChat && pago.puedeCoordinar) {
                    Button(
                        onClick = { abierto = true; vm.abrirChat(id) },
                        enabled = !vm.ocupado,
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.large
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(if (vendedor) "Chat y punto de encuentro" else "Coordinar entrega")
                    }
                }
            }
        }
    }

    if (!abierto && vm.error != null) {
        Surface(color = MaterialTheme.colorScheme.errorContainer, shape = RoundedCornerShape(8.dp)) {
            Row(modifier = Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(vm.error!!, color = MaterialTheme.colorScheme.onErrorContainer, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                TextButton(onClick = { vm.cargar(id) }) { Text("Reintentar") }
            }
        }
    }

    if (abierto) ChatEntregaScreen(id, vendedor, vm, onCerrar = { abierto = false })
}
