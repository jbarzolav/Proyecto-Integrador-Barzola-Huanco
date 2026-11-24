package com.ejemplo.publicarproducto.view

import com.ejemplo.publicarproducto.domain.*
import com.ejemplo.publicarproducto.view.components.*
import com.ejemplo.publicarproducto.viewmodel.*
import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.Icon
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ejemplo.publicarproducto.model.NotificacionResponse

private val TIPOS = listOf(
    null to "Todos",
    "NUEVO_MENSAJE" to "Mensajes",
    "CAMBIO_ESTADO_PEDIDO" to "Cambios de estado",
    "NUEVA_COMPRA" to "Nuevas compras",
    // HU 58 - Avisos de stock bajo de las publicaciones del vendedor.
    "STOCK_BAJO" to "Stock bajo"
)

private val ESTADOS = listOf(
    null to "Todas",
    "PENDIENTE" to "Sin leer",
    "LEIDA" to "Leídas"
)

private val PRESETS_FECHA = listOf(
    "todas" to "Todas",
    "hoy" to "Hoy",
    "7" to "7 días",
    "30" to "30 días"
)

/** Selector compacto de un filtro de la bandeja (HU 53). */
@Composable
private fun SelectorFiltro(
    etiqueta: String,
    opciones: List<Pair<String?, String>>,
    valor: String?,
    onCambio: (String?) -> Unit
) {
    var abierto by remember { mutableStateOf(false) }
    val actual = opciones.firstOrNull { it.first == valor }?.second ?: etiqueta
    Box {
    TextButton(onClick = { abierto = true }) {
        Text("$etiqueta: $actual")
    }
    androidx.compose.material3.DropdownMenu(expanded = abierto, onDismissRequest = { abierto = false }) {
        opciones.forEach { (opcion, texto) ->
            androidx.compose.material3.DropdownMenuItem(
                text = { Text(texto) },
                onClick = {
                    abierto = false
                    onCambio(opcion)
                }
            )
        }
    }
}
}

/**
 * HU 53/54 - Bandeja unificada de avisos con filtros combinables, paginación,
 * contador de pendientes y lectura individual o masiva.
 */
@Composable
fun BandejaNotificacionesScreen(
    onVerPedido: (Long) -> Unit,
    onVerVentas: () -> Unit,
    onVerConversacion: (Long) -> Unit,
    onVerPublicacion: (Long) -> Unit = {},
    modifier: Modifier = Modifier
) {
    // R7 - Decisión de alcance: la bandeja usa el ViewModel de la `Activity`
    // (`viewModel()`), igual que las otras 20 pantallas. Antes tenía su propio
    // `ViewModelStore`, lo que descartaba filtros, paginación y avisos al
    // salir de la pestaña. No se comparte estado con otras pantallas: cada
    // pantalla sigue teniendo su propio ViewModel, salvo los que
    // deliberadamente comparten (la sesión y los avisos de conversación).
    val model: BandejaNotificacionesViewModel = viewModel()
    LaunchedEffect(Unit) { model.cargar() }

    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        val datos = model.bandeja
        val pendientes = datos?.pendientes ?: 0L
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Notificaciones", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                if (datos != null) Text("$pendientes sin leer en tu bandeja", style = MaterialTheme.typography.bodySmall)
            }
            TextButton(onClick = model::marcarTodas, enabled = !model.accionando && pendientes > 0) {
                Text("Leer todas")
            }
        }

        // Mejora técnica Offline First: modo sin conexión, pendientes y avisos.
        IndicadorOffline(
            sinConexion = model.sinConexion,
            pendientes = model.pendientesSincronizacion,
            aviso = if (model.pendientesSincronizacion > 0) model.aviso else model.avisoSincronizacion,
            rechazo = model.rechazoSincronizacion
        )

        var filtrosAbiertos by rememberSaveable { mutableStateOf(false) }
        val activos = listOf(model.tipo != null, model.presetFecha != "todas").count { it }
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
            ESTADOS.forEach { (estado, titulo) ->
                FilterChip(selected = model.estado == estado, enabled = !model.cargando,
                    onClick = { model.filtrar(model.tipo, estado, model.presetFecha) }, label = { Text(titulo) })
            }
            TextButton(onClick = { filtrosAbiertos = !filtrosAbiertos }) {
                Text(if (activos > 0) "Filtrar ($activos)" else "Filtrar")
            }
        }
        if (filtrosAbiertos && !model.cargando) {
            Column {
                SelectorFiltro("Tipo", TIPOS, model.tipo) { model.filtrar(it, model.estado, model.presetFecha) }
                SelectorFiltro("Fecha", PRESETS_FECHA, model.presetFecha) { model.filtrar(model.tipo, model.estado, it) }
            }
        }

        model.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        if (model.cargando) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        if (!model.cargando && model.error == null && datos?.notificaciones?.isEmpty() == true) {
            Text("No hay notificaciones con los filtros seleccionados.")
        }

        datos?.notificaciones?.forEach { aviso ->
            AvisoTarjeta(
                aviso = aviso,
                accionando = model.accionando,
                onMarcarLeida = { model.marcarLeida(aviso.idNotificacion ?: return@AvisoTarjeta) },
                onVerDetalle = {
                    when (aviso.tipo) {
                        "NUEVO_MENSAJE" -> aviso.idConversacion?.let(onVerConversacion)
                        "NUEVA_COMPRA" -> onVerVentas()
                        // HU 58 - El aviso de stock bajo lleva a la publicación.
                        "STOCK_BAJO" -> aviso.productoId?.let(onVerPublicacion)
                        else -> aviso.idPedido?.let(onVerPedido)
                    }
                }
            )
        }

        if (datos != null && datos.totalElementos > 0) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = { model.irAnterior() }, enabled = !model.cargando && model.pagina > 0) {
                    Text("Anterior")
                }
                Text("${model.pagina + 1} / ${maxOf(datos.totalPaginas, 1)}", modifier = Modifier.weight(1f),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                TextButton(
                    onClick = { model.irSiguiente() },
                    enabled = !model.cargando && datos.tieneSiguiente
                ) { Text("Siguiente") }
            }
        }
    }
}

@Composable
private fun AvisoTarjeta(
    aviso: NotificacionResponse,
    accionando: Boolean,
    onMarcarLeida: () -> Unit,
    onVerDetalle: () -> Unit
) {
    val pendiente = aviso.estado == "PENDIENTE"
    val (titulo, icono, accion) = when (aviso.tipo) {
        "NUEVO_MENSAJE" -> Triple("Mensaje", Icons.Default.Email, "Ver conversación")
        "NUEVA_COMPRA" -> Triple("Nueva compra", Icons.Default.ShoppingCart, "Ver ventas")
        "STOCK_BAJO" -> Triple("Stock bajo", Icons.Default.Warning, "Ver producto")
        else -> Triple("Estado del pedido", Icons.Default.Info, "Ver pedido")
    }
    Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor =
        if (pendiente) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface)) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(icono, contentDescription = null)
                Text(titulo, modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
                Text(if (pendiente) "● Sin leer" else "Leída", style = MaterialTheme.typography.labelMedium)
            }
            Text(resumenNotificacionVisible(aviso), fontWeight = if (pendiente) FontWeight.SemiBold else FontWeight.Normal)
            Text(fechaHoraPedidoVisible(aviso.fecha), style = MaterialTheme.typography.bodySmall)
            aviso.fechaLectura?.let {
                Text("Leída el ${fechaHoraPedidoVisible(it)}", style = MaterialTheme.typography.labelSmall)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = onVerDetalle) { Text(accion) }
                if (aviso.estado == "PENDIENTE") {
                    TextButton(onClick = onMarcarLeida, enabled = !accionando) {
                        Text(if (accionando) "Marcando…" else "Marcar como leída")
                    }
                }
            }
        }
    }
}
