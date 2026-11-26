package com.ejemplo.publicarproducto.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ejemplo.publicarproducto.model.remote.HiloEntregaDto
import com.ejemplo.publicarproducto.model.remote.MensajeEntregaDto
import com.ejemplo.publicarproducto.model.remote.PagoGrupo
import com.ejemplo.publicarproducto.model.repository.PagoGrupoRepositorio
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import retrofit2.HttpException
import java.time.LocalDate
import java.time.LocalTime

/** Cobro y conversación de entrega del pedido; el backend valida a ambos participantes. */
class EntregaViewModel : ViewModel() {
    private val repo = PagoGrupoRepositorio()
    var resumen by mutableStateOf<PagoGrupo?>(null); private set
    var hilo by mutableStateOf<HiloEntregaDto?>(null); private set
    var mensajes by mutableStateOf(emptyList<MensajeEntregaDto>()); private set
    var borrador by mutableStateOf("")
    var lugar by mutableStateOf("")
    var fecha by mutableStateOf("")
    var hora by mutableStateOf("")
    var ocupado by mutableStateOf(false); private set
    var chatOcupado by mutableStateOf(false); private set
    var error by mutableStateOf<String?>(null); private set
    var errorChat by mutableStateOf<String?>(null); private set

    private val sondeo = SondeoPeriodico(viewModelScope, { 10_000L }) {
        val id = hilo?.idPedido
        if (!chatOcupado && id != null) {
            val recientes = repo.mensajes(id)
            if (!chatOcupado && hilo?.idPedido == id) mensajes = recientes
        }
    }

    private fun operar(accion: suspend () -> Unit) {
        if (ocupado) return
        ocupado = true; error = null
        viewModelScope.launch {
            try { accion() }
            catch (e: CancellationException) { throw e }
            catch (e: HttpException) { error = mensajeDelBackend(e) ?: "No se pudo completar la operación. Actualiza el pedido." }
            catch (e: Exception) { error = "No se pudo completar la operación. Comprueba tu conexión." }
            finally { ocupado = false }
        }
    }

    private fun operarChat(accion: suspend () -> Unit) {
        if (chatOcupado) return
        chatOcupado = true; errorChat = null
        viewModelScope.launch {
            try { accion() }
            catch (e: CancellationException) { throw e }
            catch (e: HttpException) { errorChat = mensajeDelBackend(e) ?: "No se pudo actualizar el chat de entrega." }
            catch (e: Exception) { errorChat = "No se pudo conectar al chat de entrega." }
            finally { chatOcupado = false }
        }
    }

    fun cargar(id: Long) = operar {
        try { resumen = repo.resumen(id) }
        catch (e: HttpException) { if (e.code() != 404) throw e; resumen = null }
    }

    fun abrirChat(id: Long) {
        detenerSondeo()
        hilo = null; mensajes = emptyList()
        operarChat {
            hilo = repo.abrirEntrega(id)
            mensajes = repo.mensajes(id)
        }
    }

    fun leer(id: Long) = operarChat { mensajes = repo.mensajes(id) }
    fun iniciarSondeo() { if (hilo != null) sondeo.iniciar() }
    fun detenerSondeo() = sondeo.detener()

    fun enviar(id: Long) {
        val texto = borrador.trim()
        if (texto.isEmpty() || texto.length > 2000) {
            errorChat = "Escribe un mensaje de 1 a 2000 caracteres."
            return
        }
        operarChat {
            val nuevo = repo.enviar(id, texto)
            mensajes = (mensajes + nuevo).distinctBy { it.id }.sortedBy { it.id }
            borrador = ""
        }
    }

    fun proponerEncuentro(id: Long) {
        val destino = lugar.trim()
        val dia = runCatching { LocalDate.parse(fecha.trim()) }.getOrNull()
        val momento = runCatching { LocalTime.parse(hora.trim()) }.getOrNull()
        if (destino.isBlank() || dia == null || momento == null) {
            errorChat = "Indica lugar, fecha (AAAA-MM-DD) y hora (HH:mm) válidos."
            return
        }
        val texto = "Punto de encuentro propuesto: $destino\nFecha: $dia · Hora: $momento"
        if (texto.length > 2000) {
            errorChat = "La propuesta no puede superar 2000 caracteres."
            return
        }
        operarChat {
            val nuevo = repo.enviar(id, texto)
            mensajes = (mensajes + nuevo).distinctBy { it.id }.sortedBy { it.id }
            lugar = ""; fecha = ""; hora = ""
        }
    }

    fun confirmarCobro(p: PagoGrupo) = operar { resumen = repo.confirmarCobro(p.idPedido) }
    fun rechazarComprobante(p: PagoGrupo, motivo: String) = operar {
        resumen = repo.rechazarComprobante(p.idPedido, motivo.trim().ifBlank { null })
    }
    fun solicitar(p: PagoGrupo) = operar { resumen = repo.solicitar(p.idPedido) }
    fun devolver(p: PagoGrupo, aprobado: Boolean) = operar { resumen = repo.devolver(p.idPedido, aprobado) }
}
