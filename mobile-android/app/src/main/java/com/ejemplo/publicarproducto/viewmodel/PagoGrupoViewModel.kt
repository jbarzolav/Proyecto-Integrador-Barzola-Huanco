package com.ejemplo.publicarproducto.viewmodel

import androidx.compose.runtime.*
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ejemplo.publicarproducto.model.ErrorResponse
import com.ejemplo.publicarproducto.model.di.ProveedorDatos
import com.ejemplo.publicarproducto.model.remote.*
import com.google.gson.Gson
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import retrofit2.HttpException

class PagoGrupoViewModel : ViewModel() {
    private val repo = com.ejemplo.publicarproducto.model.repository.PagoGrupoRepositorio()
    var pago by mutableStateOf<PagoGrupo?>(null); private set
    var ocupado by mutableStateOf(false); private set
    var error by mutableStateOf<String?>(null); private set
    private var idsPendientesDeRetirar by mutableStateOf<List<Long>>(emptyList())
    val requiereRetiroCarrito: Boolean get() = idsPendientesDeRetirar.isNotEmpty()

    private fun ejecutar(
        accion: suspend () -> PagoGrupo,
        despuesDeCrear: (suspend (PagoGrupo) -> Unit)? = null
    ) {
        if (ocupado) return
        ocupado=true; error=null
        viewModelScope.launch {
            try {
                val resultado = accion()
                pago = resultado
                despuesDeCrear?.invoke(resultado)
            }
            catch (e: CancellationException) { throw e }
            catch (e: HttpException) { error = mensajeCheckout(e) }
            catch (e: Exception) { error="No se pudo conectar. Comprueba la conexión y actualiza el pedido." }
            finally { ocupado=false }
        }
    }

    fun crear(vendedor:Long, ids:List<Long>, metodoPago:String) {
        val compradorId = ProveedorDatos.actual.sesion.obtenerUsuarioId()
        if (compradorId > 0 && compradorId == vendedor) {
            error = "No puedes comprar una publicación de tu propia cuenta."
            return
        }
        ejecutar(
            accion = { repo.crear(vendedor,ids,metodoPago) },
            despuesDeCrear = {
            // El checkout ya reservó el pedido en el backend. Retiramos del
            // carrito solo las líneas seleccionadas; el pedido conserva sus
            // detalles para continuar con el pago y la entrega.
            idsPendientesDeRetirar = ids.distinct()
            retirarDelCarrito()
            }
        )
    }

    fun reintentarRetiroDelCarrito() {
        if (ocupado || idsPendientesDeRetirar.isEmpty()) return
        ocupado = true
        error = null
        viewModelScope.launch {
            try { retirarDelCarrito() }
            finally { ocupado = false }
        }
    }

    private suspend fun retirarDelCarrito() {
        val carrito = ProveedorDatos.actual.carrito
        val lectura = carrito.obtenerCarrito()
        if (lectura !is ResultadoApi.Exito) {
            error = "El pedido se creó, pero no se pudo actualizar el carrito. Reintenta retirar los productos."
            return
        }

        // Reconsultar hace idempotente el reintento si el DELETE anterior sí
        // llegó al servidor, pero se perdió su respuesta.
        val presentes = lectura.valor.mapNotNull { it.id }.toSet()
        val porRetirar = idsPendientesDeRetirar.filter { it in presentes }
        if (porRetirar.isEmpty()) {
            idsPendientesDeRetirar = emptyList()
            return
        }
        porRetirar.forEach { id -> carrito.eliminarItem(id) }

        val verificacion = carrito.obtenerCarrito()
        if (verificacion is ResultadoApi.Exito) {
            val aunPresentes = verificacion.valor.mapNotNull { it.id }.toSet()
            idsPendientesDeRetirar = porRetirar.filter { it in aunPresentes }
        }
        if (verificacion !is ResultadoApi.Exito || idsPendientesDeRetirar.isNotEmpty()) {
            error = "El pedido se creó, pero algunos productos siguen en el carrito. Reintenta retirarlos."
        } else {
            error = null
        }
    }

    fun refrescar(id: Long) = ejecutar(accion = { repo.resumen(id) })
    fun pagarYape(p: PagoGrupo, codigo: String, comentario: String?) =
        ejecutar(accion = { repo.pagarYape(p.idPedido,codigo,comentario) })
    fun reintentar(id: Long) = ejecutar(accion = { repo.reintentar(id) })
    fun limpiar() { if (!ocupado) { pago=null; error=null } }
}

private fun mensajeCheckout(e: HttpException): String {
    val detalle = mensajeDelBackend(e)
    if (e.code() == 409 && detalle?.contains("stock no disponible", ignoreCase = true) == true) {
        val producto = detalle.substringAfter("Stock no disponible para", "")
            .trim()
            .trim('"', '\'')
            .takeIf(String::isNotBlank)
        return if (producto != null) {
            "Compra no disponible: $producto está sin stock. Actualiza el carrito o elige otro producto."
        } else {
            "Compra no disponible: este producto está sin stock. Actualiza el carrito o elige otro producto."
        }
    }
    return detalle ?: "No se pudo completar la operación (${e.code()}). Actualiza el pedido antes de reintentar."
}

internal fun mensajeDelBackend(e: HttpException): String? = try {
    Gson().fromJson(e.response()?.errorBody()?.string(), ErrorResponse::class.java)
        ?.let { respuesta ->
            respuesta.messages?.firstOrNull()
                ?: respuesta.detail
                ?: respuesta.message
        }
} catch (_: Exception) { null }
