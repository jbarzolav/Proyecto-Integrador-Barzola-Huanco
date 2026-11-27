package com.ejemplo.publicarproducto

import android.app.Application
import com.ejemplo.publicarproducto.model.di.ProveedorDatos
import com.ejemplo.publicarproducto.model.NotificacionesSistema
import com.ejemplo.publicarproducto.model.remote.UserApiClient
import com.ejemplo.publicarproducto.model.sync.ObservadorConectividad

class PulgaTecApplication : Application() {

    override fun onCreate() {
        super.onCreate()
        NotificacionesSistema.crearCanal(this)
        // Retrofit y el repositorio comparten la misma sesión para evitar dos copias del token.
        ProveedorDatos.inicializar(this)
        UserApiClient.configurarSesion(ProveedorDatos.actual.sesion)
        ObservadorConectividad.iniciar(this)
    }

    override fun onTerminate() {
        ObservadorConectividad.detener()
        super.onTerminate()
    }
}
