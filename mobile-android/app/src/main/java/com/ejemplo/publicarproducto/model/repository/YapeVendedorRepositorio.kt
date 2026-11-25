package com.ejemplo.publicarproducto.model.repository

import com.ejemplo.publicarproducto.model.remote.MENSAJE_MANTENIMIENTO
import com.ejemplo.publicarproducto.model.remote.NumeroYape
import com.ejemplo.publicarproducto.model.remote.UserApiClient
import com.ejemplo.publicarproducto.model.remote.YapeVendedorApi
import com.ejemplo.publicarproducto.model.remote.ejecutarPeticion

class YapeVendedorRepositorio(private val api: YapeVendedorApi = UserApiClient.yapeVendedorApi) {
    suspend fun consultar() = ejecutarPeticion(
        sinRed = MENSAJE_MANTENIMIENTO,
        fallo = "No se pudo consultar el número Yape.",
        porCodigo = { "No se pudo consultar el número Yape." },
        leerMensajes = { true }
    ) { api.consultar() }

    suspend fun guardar(numero: String) = ejecutarPeticion(
        sinRed = MENSAJE_MANTENIMIENTO,
        fallo = "No se pudo guardar el número Yape.",
        porCodigo = { "No se pudo guardar el número Yape." },
        leerMensajes = { true }
    ) { api.guardar(NumeroYape(numero)) }
}
