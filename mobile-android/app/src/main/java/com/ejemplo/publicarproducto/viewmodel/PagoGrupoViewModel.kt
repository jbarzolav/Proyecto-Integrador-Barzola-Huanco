package com.ejemplo.publicarproducto.viewmodel

import androidx.compose.runtime.*
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ejemplo.publicarproducto.model.ErrorResponse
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
    private fun ejecutar(accion: suspend () -> PagoGrupo) {
        if (ocupado) return
        ocupado=true; error=null
        viewModelScope.launch {
            try { pago=accion() }
            catch (e: CancellationException) { throw e }
            catch (e: HttpException) { error = mensajeCheckout(e) }
            catch (e: Exception) { error="No se pudo conectar. Comprueba la conexión y actualiza el pedido." }
            finally { ocupado=false }
        }
    }
    fun crear(vendedor:Long, ids:List<Long>, metodoPago:String) = ejecutar { repo.crear(vendedor,ids,metodoPago) }
    fun refrescar(id: Long) = ejecutar { repo.resumen(id) }
    fun pagarYape(p: PagoGrupo, codigo: String, comentario: String?) =
        ejecutar { repo.pagarYape(p.idPedido,codigo,comentario) }
    fun reintentar(id: Long) = ejecutar { repo.reintentar(id) }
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
