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

/** HU 64 - Cobro del pedido por vendedor con Yape o efectivo (estilo inDrive). */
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
            catch (e: HttpException) { error = mensajeDelBackend(e) ?: "No se pudo completar la operación (${e.code()}). Actualiza el pedido antes de reintentar." }
            catch (e: Exception) { error="No se pudo conectar. Comprueba la conexión y actualiza el pedido." }
            finally { ocupado=false }
        }
    }
    fun crear(vendedor:Long, ids:List<Long>, metodoPago:String) = ejecutar { repo.crear(vendedor,ids,metodoPago) }
    fun refrescar(id: Long) = ejecutar { repo.resumen(id) }
    fun pagarYape(p: PagoGrupo, codigo: String?) = ejecutar { repo.pagarYape(p.idPedido,codigo) }
    fun reintentar(id: Long) = ejecutar { repo.reintentar(id) }
    fun limpiar() { if (!ocupado) { pago=null; error=null } }
}

/** Lee {status,error,messages} para mostrar el motivo real del backend. */
internal fun mensajeDelBackend(e: HttpException): String? = try {
    Gson().fromJson(e.response()?.errorBody()?.string(), ErrorResponse::class.java)
        ?.messages?.firstOrNull()
} catch (_: Exception) { null }
