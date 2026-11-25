package com.ejemplo.publicarproducto.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ejemplo.publicarproducto.model.remote.ResultadoApi
import com.ejemplo.publicarproducto.model.repository.YapeVendedorRepositorio
import kotlinx.coroutines.launch

class YapeVendedorViewModel : ViewModel() {
    private val repositorio = YapeVendedorRepositorio()
    var numero by mutableStateOf("")
        private set
    var ocupado by mutableStateOf(false)
        private set
    var aviso by mutableStateOf<String?>(null)
        private set

    fun cambiarNumero(valor: String) {
        if (valor.length <= 9 && valor.all { it in '0'..'9' }) numero = valor
        aviso = null
    }

    fun cargar() {
        if (ocupado) return
        ocupado = true
        viewModelScope.launch {
            try {
                when (val resultado = repositorio.consultar()) {
                    is ResultadoApi.Exito -> numero = resultado.valor.numero.orEmpty()
                    is ResultadoApi.Error -> aviso = resultado.mensaje
                }
            } finally { ocupado = false }
        }
    }

    fun guardar() {
        if (ocupado) return
        if (numero.length != 9) {
            aviso = "Ingresa exactamente 9 dígitos para tu número Yape."
            return
        }
        ocupado = true
        aviso = null
        viewModelScope.launch {
            try {
                when (val resultado = repositorio.guardar(numero)) {
                    is ResultadoApi.Exito -> {
                        numero = resultado.valor.numero.orEmpty()
                        aviso = "Número Yape guardado. Se mostrará a tus compradores al pagar."
                    }
                    is ResultadoApi.Error -> aviso = resultado.mensaje
                }
            } finally { ocupado = false }
        }
    }
}
