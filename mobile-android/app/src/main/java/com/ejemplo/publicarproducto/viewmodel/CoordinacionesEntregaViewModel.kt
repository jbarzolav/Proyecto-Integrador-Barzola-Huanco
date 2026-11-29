package com.ejemplo.publicarproducto.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ejemplo.publicarproducto.model.remote.ResumenChatEntregaDto
import com.ejemplo.publicarproducto.model.repository.PagoGrupoRepositorio
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import retrofit2.HttpException

/** Bandeja compartida de chats de entrega; el servidor filtra por participante. */
class CoordinacionesEntregaViewModel : ViewModel() {
    private val repositorio = PagoGrupoRepositorio()

    var chats by mutableStateOf<List<ResumenChatEntregaDto>>(emptyList())
        private set
    var cargando by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
        private set

    fun cargar() {
        if (cargando) return
        cargando = true
        viewModelScope.launch {
            try {
                chats = repositorio.listarChatsEntrega()
                error = null
            } catch (e: CancellationException) {
                throw e
            } catch (e: HttpException) {
                error = mensajeDelBackend(e) ?: "No se pudieron cargar tus coordinaciones."
            } catch (_: Exception) {
                error = "No se pudieron cargar tus coordinaciones. Comprueba tu conexión."
            } finally {
                cargando = false
            }
        }
    }
}
