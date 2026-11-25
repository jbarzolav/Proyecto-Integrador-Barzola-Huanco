package com.ejemplo.publicarproducto.view

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ejemplo.publicarproducto.viewmodel.EntregaViewModel

/**
 * Detalle del cobro y de la entrega de un pedido (HU 63 / HU 64 / HU 65).
 *
 * - El comprador ve cómo debe pagar (Yape o efectivo), registra el código
 *   de operación y puede pedir la devolución de un pedido pagado.
 * - El vendedor confirma o rechaza el cobro y resuelve la devolución.
 */
@Composable
fun CoordinarEntrega(id:Long, vendedor:Boolean) {
    val vm:EntregaViewModel=viewModel(key="entrega-$vendedor-$id")
    LaunchedEffect(id) { vm.cargar(id) }
    var abierto by remember(id) { mutableStateOf(false) }
    var confirmandoCobro by remember(id) { mutableStateOf(false) }
    var rechazando by remember(id) { mutableStateOf(false) }
    var motivo by remember(id) { mutableStateOf("") }
    var confirmandoReembolso by remember(id) { mutableStateOf(false) }
    val pago=vm.resumen
    if(pago!=null) {
        Text("Pedido ${pago.codigoPedido} · Pago: ${pago.estadoPago}",style=MaterialTheme.typography.bodySmall)
        TextButton(enabled=!vm.ocupado,onClick={vm.cargar(id)}) { Text("Actualizar pago") }
        pago.metodoPago?.let {
            Text("Método: ${if (it=="EFECTIVO") "Efectivo" else "Yape"} · ${pago.moneda} ${pago.total}",
                style=MaterialTheme.typography.bodySmall)
        }
        pago.estadoReembolso?.let { Text("Reembolso: $it · ${pago.moneda} ${pago.total}") }

        // Vendedor: cobra (Yape confirmado o efectivo entregado) mientras el pedido esté pendiente.
        if(vendedor && (pago.estadoPago=="PENDIENTE_YAPE" || pago.estadoPago=="PENDIENTE_EFECTIVO")) {
            if(pago.estadoPago=="PENDIENTE_YAPE") {
                Text(if(pago.codigoOperacion.isNullOrBlank()) "El comprador aún no registra el código Yape. Actualiza el pago para consultarlo."
                     else "Código informado por el comprador: ${pago.codigoOperacion}", style=MaterialTheme.typography.bodySmall)
                if(!pago.codigoOperacion.isNullOrBlank())
                    Text("Compáralo con el comprobante recibido en tu Yape. Confirma solo si coincide; nunca solicites la clave de seguridad del comprador.",
                        style=MaterialTheme.typography.bodySmall)
                pago.comentarioPago?.let { Text("Comentario del comprador: $it", style=MaterialTheme.typography.bodySmall) }
            }
            else Text("Cobra en efectivo al entregar y confirma el cobro.", style=MaterialTheme.typography.bodySmall)
            Button(enabled=!vm.ocupado && (pago.estadoPago=="PENDIENTE_EFECTIVO" || !pago.codigoOperacion.isNullOrBlank()),onClick={confirmandoCobro=true}) {
                Text(if(pago.estadoPago=="PENDIENTE_EFECTIVO") "Cobrar en efectivo" else "Confirmar cobro Yape")
            }
            if(pago.estadoPago=="PENDIENTE_YAPE") TextButton(enabled=!vm.ocupado && !pago.codigoOperacion.isNullOrBlank(),onClick={rechazando=true}) { Text("Rechazar comprobante") }
            if(confirmandoCobro) AlertDialog(onDismissRequest={confirmandoCobro=false},
                title={Text(if(pago.estadoPago=="PENDIENTE_EFECTIVO") "Cobro en efectivo" else "Confirmar cobro Yape")},
                text={Text("Confirma que recibiste ${pago.moneda} ${pago.total} del pedido ${pago.codigoPedido}${if(pago.estadoPago=="PENDIENTE_YAPE") " y que el código coincide con tu Yape" else ""}. El pedido quedará como pagado.")},
                confirmButton={TextButton(enabled=!vm.ocupado,onClick={confirmandoCobro=false; vm.confirmarCobro(pago)}) { Text("Confirmar cobro") }},
                dismissButton={TextButton(onClick={confirmandoCobro=false}) { Text("Volver") }})
            if(rechazando) AlertDialog(onDismissRequest={rechazando=false}, title={Text("Rechazar comprobante")},
                text={Column {
                    Text("Indica por qué no coincide el comprobante Yape.")
                    OutlinedTextField(motivo,{if(it.length<=120) motivo=it},label={Text("Motivo (opcional)")},singleLine=true,enabled=!vm.ocupado)
                }},
                confirmButton={TextButton(enabled=!vm.ocupado,onClick={rechazando=false; vm.rechazarComprobante(pago,motivo); motivo=""}) { Text("Rechazar") }},
                dismissButton={TextButton(onClick={rechazando=false}) { Text("Volver") }})
        }

        // Comprador: pide la devolución mientras el pedido pagado no esté entregado.
        if(!vendedor && pago.estadoPago=="PAGADO" && pago.estadoEntrega!="ENTREGADO") {
            if(pago.estadoReembolso=="EN_TRAMITE") Text("Devolución en trámite: espera la respuesta del vendedor.")
            else TextButton(enabled=!vm.ocupado,onClick={confirmandoReembolso=true}) { Text("Solicitar reembolso") }
            if(confirmandoReembolso) AlertDialog(onDismissRequest={confirmandoReembolso=false}, title={Text("Solicitar devolución total")},
                text={Text("Se solicitará la devolución de ${pago.moneda} ${pago.total} para este pedido.")},
                confirmButton={TextButton(onClick={confirmandoReembolso=false; vm.solicitar(pago)}) { Text("Confirmar solicitud") }},
                dismissButton={TextButton(onClick={confirmandoReembolso=false}) { Text("Volver") }})
        }

        // Vendedor: resuelve la devolución solicitada por el comprador.
        if(vendedor && pago.estadoReembolso=="EN_TRAMITE") {
            Text("Devolución solicitada por el comprador.", style=MaterialTheme.typography.bodySmall)
            TextButton(enabled=!vm.ocupado,onClick={vm.devolver(pago,true)}) { Text("Aprobar devolución") }
            TextButton(enabled=!vm.ocupado,onClick={vm.devolver(pago,false)}) { Text("Rechazar devolución") }
        }

        if(pago.estadoPago=="PAGADO") TextButton(onClick={abierto=true; vm.leer(id)}) { Text("Coordinar entrega") }
    }
    if(!abierto && vm.error!=null) {
        Text(vm.error!!, color=MaterialTheme.colorScheme.error, style=MaterialTheme.typography.bodySmall)
        TextButton(onClick={vm.cargar(id)}) { Text("Reintentar consulta del pago") }
    }
    if(abierto) AlertDialog(onDismissRequest={abierto=false},title={Text("Coordinar entrega en Tecsup")},text={
        Column {
            LazyColumn(Modifier.fillMaxWidth().heightIn(max=220.dp)) { items(vm.mensajes,key={it.id}) { m ->
                Text("Usuario #${m.autorId}: ${m.texto}",modifier=Modifier.padding(vertical=4.dp))
            } }
            TextButton(enabled=!vm.ocupado,onClick={vm.leer(id)}) { Text("Actualizar mensajes") }
            OutlinedTextField(vm.borrador,{if(it.length<=2000) vm.borrador=it},label={Text("Punto de encuentro, día y hora")},enabled=!vm.ocupado)
            vm.error?.let { Text(it,color=MaterialTheme.colorScheme.error) }
        }
    },confirmButton={TextButton(enabled=!vm.ocupado && vm.borrador.isNotBlank(),onClick={vm.enviar(id)}) { Text("Enviar") }},
        dismissButton={TextButton(onClick={abierto=false}) { Text("Cerrar") }})
}
