package com.ejemplo.publicarproducto.view.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable

/** Snapshot mínimo para volver exactamente al destino anterior. */
data class DestinoNavegacion(
    val pestana: Int,
    val productoId: Long? = null,
    val edicionId: Long? = null,
    val publicando: Boolean = false,
    val confirmandoCompra: Boolean = false,
    val pedidoId: Long? = null,
    val conversacionPendienteId: Long? = null,
    val conversacionActivaId: Long? = null,
    val abrirChatCoordinacion: Boolean = false
) {
    fun serializar(): List<Long> = listOf(
        pestana.toLong(), productoId ?: -1L, edicionId ?: -1L,
        if (publicando) 1L else 0L, if (confirmandoCompra) 1L else 0L,
        pedidoId ?: -1L, conversacionPendienteId ?: -1L, conversacionActivaId ?: -1L,
        if (abrirChatCoordinacion) 1L else 0L
    )

    val clave: String get() = when {
        conversacionActivaId != null -> "conversacion:$conversacionActivaId"
        conversacionPendienteId != null -> "conversacion-pendiente:$conversacionPendienteId"
        productoId != null -> "producto:$productoId"
        edicionId != null -> "edicion:$edicionId"
        publicando -> "publicar:$pestana"
        confirmandoCompra -> "confirmar:$pestana"
        pedidoId != null -> "pedido:$pedidoId"
        else -> "pestana:$pestana"
    }

    companion object {
        fun restaurar(valores: List<Long>, inicio: Int, tamano: Int = 9): DestinoNavegacion? {
            if (inicio + tamano > valores.size) return null
            fun id(indice: Int) = valores[inicio + indice].takeIf { it >= 0L }
            return DestinoNavegacion(
                pestana = valores[inicio].toInt(),
                productoId = id(1),
                edicionId = id(2),
                publicando = valores[inicio + 3] == 1L,
                confirmandoCompra = valores[inicio + 4] == 1L,
                pedidoId = id(5),
                conversacionPendienteId = id(6),
                conversacionActivaId = id(7),
                abrirChatCoordinacion = tamano >= 9 && valores[inicio + 8] == 1L
            )
        }
    }
}

/**
 * Estado de navegación de la aplicación.
 * Conserva una pila corta de destinos para que Atrás regrese a la pantalla
 * que abrió la actual, además de conservar los destinos al recrear la Activity.
 */
@Stable
class EstadoNavegacion {
    var pestana by mutableStateOf(IndicesNavegacion.INICIO)
        private set
    var productoDetalleId by mutableStateOf<Long?>(null)
        private set
    var productoEnEdicionId by mutableStateOf<Long?>(null)
        private set
    var publicando by mutableStateOf(false)
        private set
    var confirmandoCompra by mutableStateOf(false)
        private set
    var pedidoDetalleId by mutableStateOf<Long?>(null)
        private set
    var conversacionPendienteId by mutableStateOf<Long?>(null)
        private set
    var conversacionActivaId by mutableStateOf<Long?>(null)
        private set
    var abrirChatCoordinacion by mutableStateOf(false)
        private set
    var pedidoVentaChatPendienteId by mutableStateOf<Long?>(null)
        private set

    private val anteriores = mutableStateListOf<DestinoNavegacion>()
    val hayDestinoAnterior: Boolean get() = anteriores.isNotEmpty()

    val enPantallaPrincipal: Boolean
        get() = productoDetalleId == null && productoEnEdicionId == null && !publicando &&
            !confirmandoCompra && pedidoDetalleId == null && conversacionActivaId == null

    val puedeVolver: Boolean
        get() = hayDestinoAnterior || productoDetalleId != null || productoEnEdicionId != null ||
            publicando || confirmandoCompra || pedidoDetalleId != null || conversacionActivaId != null ||
            conversacionPendienteId != null || pestana != IndicesNavegacion.INICIO

    /** Snapshot estable: la pantalla saliente conserva sus datos durante la transición. */
    val destinoActual: DestinoNavegacion get() = actual()
    fun claveDestino(): String = destinoActual.clave

    /** Selección directa de la barra inferior: cambia de pestaña y limpia rutas contextuales. */
    fun irA(indice: Int) {
        anteriores.clear()
        limpiarSubpantallas()
        pestana = indice
    }

    /** Navegación desde una acción contextual, que sí debe volver a su origen. */
    fun abrirDestino(indice: Int) {
        if (indice == pestana && productoDetalleId == null && productoEnEdicionId == null &&
            !publicando && !confirmandoCompra && pedidoDetalleId == null
        ) return
        guardarActual()
        limpiarSubpantallas()
        pestana = indice
    }

    fun abrirProducto(id: Long) {
        if (productoDetalleId == id) return
        guardarActual()
        limpiarSubpantallas()
        productoDetalleId = id
    }

    fun cerrarProducto() { if (!volverAtras()) productoDetalleId = null }

    fun abrirEdicion(id: Long) {
        guardarActual()
        limpiarSubpantallas()
        productoEnEdicionId = id
    }

    fun cerrarEdicion() { if (!volverAtras()) productoEnEdicionId = null }

    fun abrirPublicacion() {
        guardarActual()
        limpiarSubpantallas()
        publicando = true
    }

    fun cerrarPublicacion() { if (!volverAtras()) publicando = false }

    fun abrirConfirmacionCompra() {
        guardarActual()
        limpiarSubpantallas()
        confirmandoCompra = true
    }

    fun cerrarConfirmacionCompra() { if (!volverAtras()) confirmandoCompra = false }

    fun abrirPedido(id: Long, abrirChat: Boolean = false) {
        guardarActual()
        limpiarSubpantallas()
        pedidoDetalleId = id
        abrirChatCoordinacion = abrirChat
    }

    fun consumirAperturaChatCoordinacion() { abrirChatCoordinacion = false }
    fun abrirChatVentaPedido(id: Long) { pedidoVentaChatPendienteId = id }
    fun consumirChatVentaPedido() { pedidoVentaChatPendienteId = null }

    fun cerrarPedido() { if (!volverAtras()) pedidoDetalleId = null }

    fun abrirConversacion(id: Long) {
        conversacionPendienteId = id
    }

    fun abrirConversacionActiva(id: Long?) {
        conversacionActivaId = id
        if (id != null && conversacionPendienteId == id) conversacionPendienteId = null
    }

    fun limpiarConversacion() { conversacionPendienteId = null }

    /** Devuelve al origen o, si no hay pila, aplica el retroceso estándar de Android. */
    fun volverAtras(): Boolean {
        if (anteriores.isNotEmpty()) {
            aplicar(anteriores.removeAt(anteriores.lastIndex))
            return true
        }
        when {
            productoDetalleId != null -> productoDetalleId = null
            productoEnEdicionId != null -> productoEnEdicionId = null
            publicando -> publicando = false
            confirmandoCompra -> confirmandoCompra = false
            pedidoDetalleId != null -> pedidoDetalleId = null
            conversacionActivaId != null -> conversacionActivaId = null
            conversacionPendienteId != null -> conversacionPendienteId = null
            pestana != IndicesNavegacion.INICIO -> pestana = IndicesNavegacion.INICIO
            else -> return false
        }
        return true
    }

    private fun guardarActual() { anteriores.add(actual()) }

    private fun actual() = DestinoNavegacion(
        pestana, productoDetalleId, productoEnEdicionId, publicando, confirmandoCompra,
        pedidoDetalleId, conversacionPendienteId, conversacionActivaId, abrirChatCoordinacion
    )

    private fun aplicar(destino: DestinoNavegacion) {
        pestana = destino.pestana
        productoDetalleId = destino.productoId
        productoEnEdicionId = destino.edicionId
        publicando = destino.publicando
        confirmandoCompra = destino.confirmandoCompra
        pedidoDetalleId = destino.pedidoId
        conversacionPendienteId = destino.conversacionPendienteId
        conversacionActivaId = destino.conversacionActivaId
        abrirChatCoordinacion = destino.abrirChatCoordinacion
    }

    private fun limpiarSubpantallas() {
        productoDetalleId = null
        productoEnEdicionId = null
        publicando = false
        confirmandoCompra = false
        pedidoDetalleId = null
        conversacionPendienteId = null
        conversacionActivaId = null
        abrirChatCoordinacion = false
        pedidoVentaChatPendienteId = null
    }

    private fun serializar(): List<Long> = buildList {
        add(anteriores.size.toLong())
        addAll(actual().serializar())
        anteriores.forEach { addAll(it.serializar()) }
    }

    companion object {
        val Saver = listSaver<EstadoNavegacion, Long>(
            save = { it.serializar() },
            restore = { valores ->
                val estado = EstadoNavegacion()
                if (valores.size >= 9) {
                    val cantidad = valores[0].toInt().coerceAtLeast(0)
                    val tamanoDestino = if (valores.size >= 1 + (cantidad + 1) * 9) 9 else 8
                    DestinoNavegacion.restaurar(valores, 1, tamanoDestino)?.let(estado::aplicar)
                    var inicio = 1 + tamanoDestino
                    repeat(cantidad) {
                        DestinoNavegacion.restaurar(valores, inicio, tamanoDestino)?.let(estado.anteriores::add)
                        inicio += tamanoDestino
                    }
                }
                estado
            }
        )
    }
}

@Composable
fun rememberEstadoNavegacion(clave: Any?): EstadoNavegacion =
    rememberSaveable(clave, saver = EstadoNavegacion.Saver) { EstadoNavegacion() }
