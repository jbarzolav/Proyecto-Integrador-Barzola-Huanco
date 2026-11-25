package com.ejemplo.publicarproducto.view

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ejemplo.publicarproducto.model.ItemCarritoResponse
import com.ejemplo.publicarproducto.model.remote.*
import com.ejemplo.publicarproducto.viewmodel.PagoGrupoViewModel
import java.math.BigDecimal

@Composable
fun PagoPorVendedor(items: List<ItemCarritoResponse>, recargar: () -> Unit, volver: () -> Unit, cuenta: Long) {
    val vm: PagoGrupoViewModel = viewModel(key="pagar-$cuenta")
    var vendedor by rememberSaveable { mutableStateOf<Long?>(null) }
    var seleccion by rememberSaveable { mutableStateOf(longArrayOf()) }
    var idActual by rememberSaveable { mutableStateOf<Long?>(null) }
    var metodo by rememberSaveable { mutableStateOf("YAPE") }
    var codigo by rememberSaveable { mutableStateOf("") }
    var comentario by rememberSaveable { mutableStateOf("") }
    LaunchedEffect(Unit) { if (vm.pago==null) idActual?.let(vm::refrescar) }
    val pago=vm.pago
    LaunchedEffect(pago?.idPedido) { pago?.let {
        idActual=it.idPedido
        it.metodoPago?.let { m -> metodo=m }
        if (it.estadoPago=="PENDIENTE_YAPE" || it.estadoPago=="RECHAZADO") { codigo=""; comentario="" }
    } }
    if (pago==null) {
        Text("Selecciona los productos de un vendedor", style=MaterialTheme.typography.titleMedium)
        items.groupBy { it.vendedorId }.forEach { (id, grupo) ->
            Text(id?.let { "Vendedor #$it" } ?: "Vendedor no disponible")
            grupo.forEach { item -> Row(verticalAlignment=Alignment.CenterVertically) {
                val itemId=item.id
                Checkbox(checked=id==vendedor && itemId!=null && itemId in seleccion, enabled=id!=null && itemId!=null && !vm.ocupado,
                    onCheckedChange={ marcado -> if(itemId!=null) {
                        val prev=if(vendedor==id) seleccion.toSet() else emptySet()
                        vendedor=id; seleccion=(if(marcado) prev+itemId else prev-itemId).toLongArray()
                    } })
                Text("${item.nombreProducto} × ${item.cantidad} · S/ ${item.subtotal}")
            } }
        }
        Text("¿Cómo quieres pagar?", style=MaterialTheme.typography.titleMedium, modifier=Modifier.padding(top=8.dp))
        Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
            listOf("YAPE" to "Yape", "EFECTIVO" to "Efectivo").forEach { (valor, etiqueta) ->
                FilterChip(selected=metodo==valor, enabled=!vm.ocupado,
                    onClick={ metodo=valor }, label={ Text(etiqueta) })
            }
        }
        Text(if (metodo=="YAPE") "Pagas por Yape y el vendedor confirma el cobro antes de la entrega."
             else "Pagas en efectivo al entregar; el vendedor confirma el cobro.",
            style=MaterialTheme.typography.bodySmall, color=MaterialTheme.colorScheme.onSurfaceVariant)
        val elegidos=items.filter { it.vendedorId==vendedor && it.id in seleccion.toSet() }
        val total=elegidos.fold(BigDecimal.ZERO) { suma,item -> suma+(item.subtotal?:BigDecimal.ZERO) }
        Button(enabled=elegidos.isNotEmpty() && !vm.ocupado, onClick={ vendedor?.let { id ->
            vm.crear(id,elegidos.mapNotNull { it.id },metodo)
        } }) { Text("Ir al checkout · S/ $total") }
    } else {
        Text("Pedido ${pago.codigoPedido}", style=MaterialTheme.typography.titleMedium)
        Text("Vendedor #${pago.vendedorId} · ${pago.moneda} ${pago.total}")
        Text("Método de pago: ${if (pago.metodoPago=="EFECTIVO") "Efectivo" else "Yape"}")
        Text("Estado del pago: ${estadoLegible(pago.estadoPago)}")
        pago.mensaje?.let { Text(it, style=MaterialTheme.typography.bodySmall) }

        when (pago.estadoPago) {
            "PENDIENTE_YAPE", "RECHAZADO" -> if (pago.metodoPago!="EFECTIVO") {
                if (pago.estadoPago=="RECHAZADO") Text("El vendedor rechazó el comprobante: registra otro código de operación.",
                    color=MaterialTheme.colorScheme.error)
                if (pago.estadoPago=="RECHAZADO" || pago.codigoOperacion.isNullOrBlank()) {
                    if (pago.telefonoYape.isNullOrBlank()) {
                        Text("Este pedido no tiene un número Yape configurado. Pide al vendedor que lo configure antes de pagar.",
                            color=MaterialTheme.colorScheme.error)
                    } else Text("1. Yapea ${pago.moneda} ${pago.total} al número del vendedor: ${pago.telefonoYape}.",
                        style=MaterialTheme.typography.bodySmall)
                    Text("2. Ingresa un código de confirmación de 3 dígitos del comprobante. Nunca ingreses tu clave de seguridad de Yape.",
                        style=MaterialTheme.typography.bodySmall)
                    OutlinedTextField(value=codigo, onValueChange={ if (it.length<=3 && it.all { digito -> digito in '0'..'9' }) codigo=it },
                        label={Text("Código del comprobante (3 dígitos)")}, singleLine=true, enabled=!vm.ocupado,
                        keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Number),
                        modifier=Modifier.fillMaxWidth())
                    OutlinedTextField(value=comentario, onValueChange={ if (it.length<=200) comentario=it },
                        label={Text("Comentario para el vendedor (opcional)")}, enabled=!vm.ocupado,
                        modifier=Modifier.fillMaxWidth())
                    Button(enabled=!vm.ocupado && codigo.length==3 && !pago.telefonoYape.isNullOrBlank(),
                        onClick={ vm.pagarYape(pago,codigo,comentario.trim().ifBlank { null }) }) { Text("Enviar comprobante al vendedor") }
                } else {
                    Text("Comprobante ${pago.codigoOperacion} registrado.")
                    pago.comentarioPago?.let { Text("Comentario: $it") }
                    Text("Espera a que el vendedor confirme el cobro.", style=MaterialTheme.typography.bodySmall)
                }
            }
            "PENDIENTE_EFECTIVO" -> {
                Text("Paga en efectivo cuando te entreguen el pedido.")
                Text("El vendedor confirma el cobro al entregar.", style=MaterialTheme.typography.bodySmall)
            }
            "PAGADO" -> Text("Cobro confirmado: el vendedor ya recibió el dinero. Coordina la entrega desde el detalle del pedido.")
            "REEMBOLSADO" -> Text("Pedido reembolsado.")
        }

        if (pago.estadoPago in listOf("RECHAZADO","PENDIENTE","PENDIENTE_YAPE","PENDIENTE_EFECTIVO"))
            TextButton(enabled=!vm.ocupado,onClick={vm.reintentar(pago.idPedido)}) { Text("Reintentar con este pedido") }
        TextButton(enabled=!vm.ocupado,onClick={vm.refrescar(pago.idPedido)}) { Text("Actualizar estado") }
        TextButton(enabled=!vm.ocupado,onClick={ vm.limpiar(); idActual=null; seleccion=longArrayOf(); recargar(); volver() }) { Text("Volver al carrito") }
    }
    vm.error?.let { Text(it,color=MaterialTheme.colorScheme.error) }
}

private fun estadoLegible(estado: String?): String = when (estado) {
    "PENDIENTE_YAPE" -> "Pendiente de confirmación Yape"
    "PENDIENTE_EFECTIVO" -> "Pendiente de pago en efectivo"
    "PAGADO" -> "Pagado"
    "RECHAZADO" -> "Comprobante rechazado"
    "REEMBOLSADO" -> "Reembolsado"
    "CANCELADO" -> "Cancelado"
    else -> estado ?: "Pendiente"
}
