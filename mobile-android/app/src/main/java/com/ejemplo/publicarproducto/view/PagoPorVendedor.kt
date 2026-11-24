package com.ejemplo.publicarproducto.view

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ejemplo.publicarproducto.model.ItemCarritoResponse
import com.ejemplo.publicarproducto.model.remote.*
import com.ejemplo.publicarproducto.viewmodel.PagoGrupoViewModel
import java.math.BigDecimal

/**
 * Cobro del pedido al estilo inDrive: el comprador elige Yape o efectivo;
 * con Yape registra el código de operación y con efectivo paga al entregar.
 * En ambos casos el vendedor es quien confirma el cobro desde sus pedidos.
 */
@Composable
fun PagoPorVendedor(items: List<ItemCarritoResponse>, recargar: () -> Unit, volver: () -> Unit, cuenta: Long) {
    val vm: PagoGrupoViewModel = viewModel(key="pagar-$cuenta")
    var vendedor by rememberSaveable { mutableStateOf<Long?>(null) }
    var seleccion by rememberSaveable { mutableStateOf(longArrayOf()) }
    var idActual by rememberSaveable { mutableStateOf<Long?>(null) }
    var metodo by rememberSaveable { mutableStateOf("YAPE") }
    var codigo by rememberSaveable { mutableStateOf("") }
    LaunchedEffect(Unit) { if (vm.pago==null) idActual?.let(vm::refrescar) }
    val pago=vm.pago
    LaunchedEffect(pago?.idPedido) { pago?.let {
        idActual=it.idPedido
        it.metodoPago?.let { m -> metodo=m }
        if (it.estadoPago=="PENDIENTE_YAPE" || it.estadoPago=="RECHAZADO") codigo=""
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
                    Text("1. Transfiere ${pago.moneda} ${pago.total} por Yape al ${pago.telefonoYape ?: "número indicado por el vendedor"}.",
                        style=MaterialTheme.typography.bodySmall)
                    Text("2. Copia el código de operación del comprobante y regístralo aquí.",
                        style=MaterialTheme.typography.bodySmall)
                    OutlinedTextField(value=codigo, onValueChange={ if (it.length<=40) codigo=it },
                        label={Text("Código de operación")}, singleLine=true, enabled=!vm.ocupado,
                        modifier=Modifier.fillMaxWidth())
                    Button(enabled=!vm.ocupado && codigo.trim().length>=6,
                        onClick={ vm.pagarYape(pago,codigo.trim()) }) { Text("Registrar comprobante") }
                } else {
                    Text("Comprobante ${pago.codigoOperacion} registrado.")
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

/** Texto amigable del estado del cobro para quien compra. */
private fun estadoLegible(estado: String?): String = when (estado) {
    "PENDIENTE_YAPE" -> "Pendiente de confirmación Yape"
    "PENDIENTE_EFECTIVO" -> "Pendiente de pago en efectivo"
    "PAGADO" -> "Pagado"
    "RECHAZADO" -> "Comprobante rechazado"
    "REEMBOLSADO" -> "Reembolsado"
    "CANCELADO" -> "Cancelado"
    else -> estado ?: "Pendiente"
}
