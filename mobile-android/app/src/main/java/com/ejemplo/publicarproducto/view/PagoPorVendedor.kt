package com.ejemplo.publicarproducto.view

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.ejemplo.publicarproducto.model.ItemCarritoResponse
import com.ejemplo.publicarproducto.model.remote.ConfiguracionServidor
import com.ejemplo.publicarproducto.viewmodel.PagoGrupoViewModel
import com.ejemplo.publicarproducto.view.theme.AzulNocheTecsup
import com.ejemplo.publicarproducto.view.theme.AzulProfundoTecsup
import com.ejemplo.publicarproducto.view.theme.FondoTurquesaSuave
import com.ejemplo.publicarproducto.view.theme.GrisBorde
import com.ejemplo.publicarproducto.view.theme.RojoPulgaTecOscuro
import java.math.BigDecimal

private val AzulAccionPago = com.ejemplo.publicarproducto.view.theme.TurquesaTecsup
private val AcentoPago = FondoTurquesaSuave
private val BordePago = GrisBorde

@Composable
fun PagoPorVendedor(
    items: List<ItemCarritoResponse>,
    imagenesProductos: Map<Long, String?>,
    recargar: () -> Unit,
    volver: () -> Unit,
    cuenta: Long,
    onAbrirCoordinacion: (Long) -> Unit
) {
    val vm: PagoGrupoViewModel = viewModel(key = "pagar-$cuenta")
    var seleccion by remember(items) {
        mutableStateOf(items.filter { it.vendedorId != null && (it.stockDisponible ?: 0) >= (it.cantidad ?: 1) }.mapNotNull { it.id }.toLongArray())
    }
    var idActual by rememberSaveable { mutableStateOf<Long?>(null) }
    var metodo by rememberSaveable { mutableStateOf("YAPE") }
    var codigo by rememberSaveable { mutableStateOf("") }
    var comentario by rememberSaveable { mutableStateOf("") }
    var confirmarCambioMetodo by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(Unit) { if (vm.pago == null) idActual?.let(vm::refrescar) }
    val pago = vm.pago

    LaunchedEffect(pago?.idPedido) {
        pago?.let {
            idActual = it.idPedido
            it.metodoPago?.let { m -> metodo = m }
            if (it.estadoPago == "PENDIENTE_YAPE" || it.estadoPago == "RECHAZADO") {
                codigo = ""
                comentario = ""
            }
        }
    }

    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        if (confirmarCambioMetodo && pago != null) {
            AlertDialog(
                onDismissRequest = { confirmarCambioMetodo = false },
                title = { Text("Cambiar método de pago") },
                text = {
                    Text("Se cancelará esta reserva, que aún no fue aceptada ni pagada, y sus productos volverán al carrito para que elijas Yape o efectivo.")
                },
                confirmButton = {
                    TextButton(
                        enabled = !vm.ocupado,
                        onClick = {
                            confirmarCambioMetodo = false
                            val idsSeleccionados = seleccion.toSet()
                            val lineasSeleccionadas = items.filter { it.id != null && it.id in idsSeleccionados }
                            vm.cancelarParaCambiarMetodo(lineasSeleccionadas) {
                                idActual = null
                                codigo = ""
                                comentario = ""
                                seleccion = longArrayOf()
                                recargar()
                            }
                        }
                    ) { Text("Cancelar reserva") }
                },
                dismissButton = {
                    TextButton(onClick = { confirmarCambioMetodo = false }) { Text("Seguir con el pedido") }
                }
            )
        }
        if (pago == null) {
            if (vm.requiereRetiroCarrito) {
                Text(
                    "Hay productos de una compra anterior que aún deben retirarse del carrito.",
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium
                )
                OutlinedButton(
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !vm.ocupado,
                    onClick = vm::reintentarRetiroDelCarrito,
                    shape = MaterialTheme.shapes.medium
                ) {
                    Text(if (vm.ocupado) "Actualizando carrito…" else "Reintentar actualización del carrito")
                }
            }
            Text("Confirma tu compra", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold,
                color = RojoPulgaTecOscuro)
            Text("Confirma una sola vez. PulgaTec separará la compra en un pedido y un total para cada vendedor.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)

            items.groupBy { it.vendedorId }.forEach { (id, grupo) ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = androidx.compose.foundation.BorderStroke(1.dp, BordePago)
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "Productos de esta tienda · vendedor ${id ?: "sin identificar"}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = RojoPulgaTecOscuro
                        )
                        HorizontalDivider(color = BordePago)
                        grupo.forEach { item ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                val itemId = item.id
                                val sinStock = item.stockDisponible?.let { it < (item.cantidad ?: 1) } != false
                                Checkbox(
                                    checked = itemId != null && itemId in seleccion,
                                    enabled = id != null && itemId != null && !vm.ocupado && !sinStock,
                                    colors = CheckboxDefaults.colors(checkedColor = AzulProfundoTecsup),
                                    onCheckedChange = { marcado ->
                                        if (itemId != null) {
                                            val prev = seleccion.toSet()
                                            seleccion = (if (marcado) prev + itemId else prev - itemId).toLongArray()
                                        }
                                    }
                                )
                                val imagen = item.productoId?.let(imagenesProductos::get)
                                    ?.let(ConfiguracionServidor::urlImagen)
                                if (imagen != null) {
                                    AsyncImage(
                                        model = imagen,
                                        contentDescription = item.nombreProducto ?: "Imagen del producto",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.size(56.dp).clip(RoundedCornerShape(4.dp))
                                    )
                                } else {
                                    Surface(
                                        modifier = Modifier.size(56.dp),
                                        shape = RoundedCornerShape(4.dp),
                                        color = AcentoPago
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(Icons.Default.Inventory2, contentDescription = null,
                                                tint = AzulNocheTecsup)
                                        }
                                    }
                                }
                                Column(Modifier.weight(1f)) {
                                    Text(item.nombreProducto.orEmpty(), style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold,
                                        color = RojoPulgaTecOscuro)
                                    Text("Cantidad: ${item.cantidad}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    if (sinStock) {
                                        Text(
                                            "Compra no disponible: este producto está sin stock.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.error,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                                Text("S/ ${item.subtotal}", fontWeight = FontWeight.Bold, color = AzulNocheTecsup)
                            }
                        }
                        val totalTienda = grupo.filter { it.id in seleccion.toSet() }
                            .fold(BigDecimal.ZERO) { suma, item -> suma + (item.subtotal ?: BigDecimal.ZERO) }
                        Text("Subtotal de esta tienda: S/ $totalTienda", fontWeight = FontWeight.Bold,
                            color = AzulNocheTecsup, modifier = Modifier.align(Alignment.End))
                    }
                }
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = androidx.compose.foundation.BorderStroke(1.dp, BordePago)
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Método de pago", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold,
                        color = RojoPulgaTecOscuro)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("YAPE" to "Yape", "EFECTIVO" to "Efectivo").forEach { (valor, etiqueta) ->
                            FilterChip(
                                selected = metodo == valor,
                                enabled = !vm.ocupado,
                                onClick = { metodo = valor },
                                label = { Text(etiqueta) },
                                shape = RoundedCornerShape(50.dp),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = com.ejemplo.publicarproducto.view.theme.TurquesaTecsup,
                                    selectedLabelColor = com.ejemplo.publicarproducto.view.theme.GrafitoPulgaTec
                                )
                            )
                        }
                    }
                    Text(
                        text = if (metodo == "YAPE") "Pagas por Yape y el vendedor confirma el cobro antes de la entrega."
                        else "Pagas en efectivo al entregar; el vendedor confirma el cobro.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    val idsElegidos = seleccion.toSet()
                    val elegidos = items.filter { it.id in idsElegidos }
                    val hayElegidosSinStock = elegidos.any { item ->
                        val cantidad = item.cantidad ?: 1
                        item.stockDisponible?.let { it < cantidad } != false
                    }
                    val total = elegidos.fold(BigDecimal.ZERO) { suma, item -> suma + (item.subtotal ?: BigDecimal.ZERO) }
                    Surface(shape = MaterialTheme.shapes.medium, color = AcentoPago) {
                        Row(Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically) {
                            Text("Total de la compra", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold,
                                color = RojoPulgaTecOscuro)
                            Text("S/ $total", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold,
                                color = AzulNocheTecsup)
                        }
                    }
                    Button(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.medium,
                        colors = ButtonDefaults.buttonColors(containerColor = AzulAccionPago, contentColor = com.ejemplo.publicarproducto.view.theme.GrafitoPulgaTec),
                        enabled = elegidos.isNotEmpty() && !hayElegidosSinStock && !vm.ocupado && !vm.requiereRetiroCarrito,
                        onClick = { vm.crear(elegidos, metodo) }
                    ) {
                        Text(if (vm.ocupado) "Confirmando compra…" else "Confirmar compra")
                    }
                }
            }
        } else {
            val (tituloConfirmacion, textoSiguientePaso) = when {
                pago.estadoEntrega == "CANCELADO" || pago.estadoPago == "CANCELADO" ->
                    "Pedido cancelado" to "Este pedido ya no está activo. Puedes consultar el historial de tus compras."
                pago.estadoPago == "REEMBOLSADO" ->
                    "Reembolso realizado" to "El reembolso de este pedido fue registrado."
                pago.estadoPago == "RECHAZADO" ->
                    "El pago necesita atención" to "Revisa las instrucciones para enviar nuevamente los datos del comprobante."
                pago.estadoPago == "PAGADO" ->
                    "¡Pedido registrado con éxito!" to "El pago está confirmado. Puedes continuar la coordinación de la entrega desde tus pedidos."
                pago.metodoPago == "EFECTIVO" ->
                    "¡Pedido registrado con éxito!" to "El pedido fue enviado al vendedor. Cuando lo acepte, podrán coordinar la entrega y pagar al recibirlo."
                !pago.codigoOperacion.isNullOrBlank() && pago.estadoPago == "PENDIENTE_YAPE" ->
                    "¡Pedido registrado con éxito!" to "Tu comprobante fue enviado. El vendedor debe confirmar el pago para continuar."
                else ->
                    "¡Pedido registrado con éxito!" to "Sigue las instrucciones de pago para que el vendedor pueda confirmar tu pedido."
            }
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = AcentoPago,
                shape = MaterialTheme.shapes.large
            ) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        tituloConfirmacion,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = RojoPulgaTecOscuro
                    )
                    Text(textoSiguientePaso, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (vm.pagos.size > 1) {
                        Text(
                            "Tu compra se organizó en ${vm.pagos.size} pedidos, uno por tienda.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            if (vm.pagos.size > 1) {
                Text("Pedidos de tu compra", style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold, color = RojoPulgaTecOscuro)
                vm.pagos.forEachIndexed { indice, pedido ->
                    val seleccionado = pedido.idPedido == pago.idPedido
                    OutlinedButton(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { vm.seleccionarPago(pedido.idPedido) },
                        shape = MaterialTheme.shapes.medium,
                        border = androidx.compose.foundation.BorderStroke(
                            if (seleccionado) 2.dp else 1.dp,
                            if (seleccionado) AzulProfundoTecsup else BordePago
                        )
                    ) {
                        Text("Pedido ${indice + 1} · ${pedido.moneda} ${pedido.total} · ${estadoLegible(pedido.estadoPago)}")
                    }
                }
                Text("Cada tienda gestiona su pago por separado.",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = AcentoPago),
                border = androidx.compose.foundation.BorderStroke(1.dp, BordePago)
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Tu compra", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold,
                        color = RojoPulgaTecOscuro)
                    Text("${pago.moneda} ${pago.total}", fontWeight = FontWeight.SemiBold,
                        color = RojoPulgaTecOscuro)
                    Text("Método de pago: ${if (pago.metodoPago == "EFECTIVO") "Efectivo" else "Yape"}", color = RojoPulgaTecOscuro)
                    Text("Estado del pago: ${estadoLegible(pago.estadoPago)}", fontWeight = FontWeight.Bold, color = AzulNocheTecsup)
                }
            }

            if (vm.requiereRestaurarCarrito) {
                OutlinedButton(
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !vm.ocupado,
                    onClick = {
                        vm.reintentarRestauracionCarrito {
                            idActual = null
                            seleccion = longArrayOf()
                            recargar()
                        }
                    }
                ) {
                    Text(if (vm.ocupado) "Restaurando productos…" else "Reintentar devolver productos al carrito")
                }
            } else if (vm.pagos.size <= 1 &&
                pago.estadoEntrega == "REGISTRADO" &&
                pago.codigoOperacion.isNullOrBlank() &&
                pago.estadoPago in listOf("PENDIENTE", "PENDIENTE_YAPE", "PENDIENTE_EFECTIVO", "RECHAZADO")
            ) {
                Text(
                    "¿Elegiste otro método? Puedes cancelar esta reserva pendiente y volver a seleccionar Yape o efectivo.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedButton(
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !vm.ocupado && !vm.requiereRetiroCarrito,
                    onClick = { confirmarCambioMetodo = true }
                ) {
                    Text("Cambiar método de pago")
                }
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = androidx.compose.foundation.BorderStroke(1.dp, BordePago)
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Instrucciones de pago", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold,
                        color = RojoPulgaTecOscuro)
                    when (pago.estadoPago) {
                        "PENDIENTE_YAPE", "RECHAZADO" -> if (pago.metodoPago != "EFECTIVO") {
                            if (pago.estadoPago == "RECHAZADO") {
                                Surface(
                                    color = MaterialTheme.colorScheme.errorContainer,
                                    shape = MaterialTheme.shapes.medium,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        "El vendedor rechazó el comprobante: por favor registra un nuevo código de operación.",
                                        color = MaterialTheme.colorScheme.onErrorContainer,
                                        modifier = Modifier.padding(12.dp),
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                }
                            }
                            if (pago.estadoPago == "RECHAZADO" || pago.codigoOperacion.isNullOrBlank()) {
                                if (pago.telefonoYape.isNullOrBlank()) {
                                    Text(
                                        "Este pedido no tiene un número Yape configurado por el vendedor.",
                                        color = MaterialTheme.colorScheme.error
                                    )
                                } else {
                                    Surface(
                                        color = RojoPulgaTecOscuro,
                                        shape = MaterialTheme.shapes.large,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Text("Número Yape del vendedor:", style = MaterialTheme.typography.labelLarge,
                                                color = Color.White.copy(alpha = 0.8f))
                                            Text(pago.telefonoYape, style = MaterialTheme.typography.headlineMedium,
                                                fontWeight = FontWeight.ExtraBold, color = Color.White)
                                            Text("Monto a transferir: ${pago.moneda} ${pago.total}",
                                                style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = AcentoPago)
                                        }
                                    }
                                }
                                Text(
                                    "Ingresa los 3 dígitos del código de confirmación del comprobante de Yape:",
                                    style = MaterialTheme.typography.bodySmall
                                )
                                OutlinedTextField(
                                    value = codigo,
                                    onValueChange = { if (it.length <= 3 && it.all { digito -> digito in '0'..'9' }) codigo = it },
                                    label = { Text("Código del comprobante (3 dígitos)") },
                                    singleLine = true,
                                    enabled = !vm.ocupado,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(16.dp),
                                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = AzulProfundoTecsup,
                                        focusedLabelColor = AzulProfundoTecsup, cursorColor = AzulProfundoTecsup)
                                )
                                OutlinedTextField(
                                    value = comentario,
                                    onValueChange = { if (it.length <= 200) comentario = it },
                                    label = { Text("Comentario para el vendedor (opcional)") },
                                    enabled = !vm.ocupado,
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(16.dp),
                                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = AzulProfundoTecsup,
                                        focusedLabelColor = AzulProfundoTecsup, cursorColor = AzulProfundoTecsup)
                                )
                                Button(
                                    modifier = Modifier.fillMaxWidth(),
                                    enabled = !vm.ocupado && codigo.length == 3 && !pago.telefonoYape.isNullOrBlank(),
                                    onClick = { vm.pagarYape(pago, codigo, comentario.trim().ifBlank { null }) },
                                    shape = MaterialTheme.shapes.medium,
                                    colors = ButtonDefaults.buttonColors(containerColor = AzulAccionPago, contentColor = com.ejemplo.publicarproducto.view.theme.GrafitoPulgaTec)
                                ) {
                                    Text("Enviar comprobante al vendedor")
                                }
                            } else {
                                Surface(
                                    color = AcentoPago,
                                    shape = MaterialTheme.shapes.medium,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text("Comprobante enviado con éxito.", fontWeight = FontWeight.Bold,
                                            color = RojoPulgaTecOscuro)
                                        pago.comentarioPago?.let { Text("Comentario: $it", style = MaterialTheme.typography.bodySmall) }
                                        Text("Espera a que el vendedor verifique y confirme el cobro.", style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                            }
                        }

                        "PENDIENTE_EFECTIVO" -> {
                            Surface(
                                color = AcentoPago,
                                shape = MaterialTheme.shapes.medium,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text("Pago en efectivo al entregar", fontWeight = FontWeight.Bold, color = RojoPulgaTecOscuro)
                                    Text("El vendedor confirmará la recepción del dinero al momento de la entrega del producto.", style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }

                        "PAGADO" -> {
                            Surface(
                                color = AcentoPago,
                                shape = MaterialTheme.shapes.medium,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Cobro confirmado: el vendedor recibió el pago. Pueden coordinar la entrega en el chat.",
                                    modifier = Modifier.padding(12.dp), fontWeight = FontWeight.Bold, color = RojoPulgaTecOscuro)
                            }
                        }

                        "REEMBOLSADO" -> Text("Pedido reembolsado.")
                    }
                }
            }

            OutlinedButton(modifier = Modifier.fillMaxWidth(), enabled = !vm.ocupado,
                onClick = { vm.refrescar(pago.idPedido) }, shape = MaterialTheme.shapes.medium,
                border = androidx.compose.foundation.BorderStroke(1.dp, BordePago),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = RojoPulgaTecOscuro)) {
                Text(if (vm.ocupado) "Actualizando…" else "Actualizar estado del pago")
            }
            if (pago.puedeCoordinar) {
                Button(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { onAbrirCoordinacion(pago.idPedido) },
                    shape = MaterialTheme.shapes.medium,
                    colors = ButtonDefaults.buttonColors(containerColor = AzulAccionPago, contentColor = com.ejemplo.publicarproducto.view.theme.GrafitoPulgaTec)
                ) {
                    Text("Coordinar entrega")
                }

            } else if (!pago.codigoOperacion.isNullOrBlank() && pago.estadoPago == "PENDIENTE_YAPE") {
                Text(
                    "El chat se habilitará cuando el vendedor confirme el pago. Pulsa «Actualizar estado del pago» para consultar cambios.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (pago.estadoPago in listOf("RECHAZADO", "PENDIENTE", "PENDIENTE_YAPE", "PENDIENTE_EFECTIVO")
                && !(pago.metodoPago == "EFECTIVO" && pago.estadoEntrega == "EN_PROCESO")) {
                TextButton(enabled = !vm.ocupado, onClick = { vm.reintentar(pago.idPedido) },
                    colors = ButtonDefaults.textButtonColors(contentColor = AzulProfundoTecsup)) {
                    Text("Reintentar con este pedido")
                }
            }
            if (vm.requiereRetiroCarrito) {
                OutlinedButton(
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !vm.ocupado,
                    onClick = vm::reintentarRetiroDelCarrito,
                    shape = MaterialTheme.shapes.medium
                ) {
                    Text(if (vm.ocupado) "Actualizando carrito…" else "Reintentar actualización del carrito")
                }
            }
            TextButton(
                enabled = !vm.ocupado,
                colors = ButtonDefaults.textButtonColors(contentColor = RojoPulgaTecOscuro),
                onClick = {
                    vm.limpiar()
                    idActual = null
                    seleccion = longArrayOf()
                    recargar()
                    volver()
                }
            ) {
                Text("Volver al carrito")
            }
        }
        vm.error?.let {
            Surface(color = MaterialTheme.colorScheme.errorContainer, shape = MaterialTheme.shapes.medium) {
                Text(it, modifier = Modifier.padding(16.dp), color = MaterialTheme.colorScheme.onErrorContainer)
            }
        }
    }
}

internal fun estadoLegible(estado: String?): String = when (estado) {
    "PENDIENTE_YAPE" -> "Pendiente de confirmación Yape"
    "PENDIENTE_EFECTIVO" -> "Pendiente de pago en efectivo"
    "PAGADO" -> "Pagado"
    "RECHAZADO" -> "Comprobante rechazado"
    "REEMBOLSADO" -> "Reembolsado"
    "CANCELADO" -> "Cancelado"
    else -> estado ?: "Pendiente"
}
