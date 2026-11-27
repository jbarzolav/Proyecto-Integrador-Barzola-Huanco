package com.ejemplo.publicarproducto.model.sync

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.ejemplo.publicarproducto.model.di.ProveedorDatos
import com.ejemplo.publicarproducto.model.remote.ResultadoApi
import kotlinx.coroutines.CancellationException

/** Consulta la bandeja del backend y deja que el repositorio publique lo nuevo en Android. */
class NotificacionesWorker(context: Context, parametros: WorkerParameters) :
    CoroutineWorker(context, parametros) {

    override suspend fun doWork(): Result {
        val usuarioId = inputData.getLong(ProgramadorSincronizacion.CLAVE_USUARIO_ID, 0L)
        if (usuarioId <= 0L) return Result.failure()
        return try {
            val contenedor = ProveedorDatos.inicializar(applicationContext)
            if (contenedor.sesion.obtenerUsuarioId() != usuarioId || !contenedor.sesion.haySesion()) {
                return Result.success()
            }
            when (val respuesta = contenedor.notificaciones.refrescar(usuarioId, null, null, null, null, 0)) {
                is ResultadoApi.Exito -> Result.success()
                is ResultadoApi.Error -> if (respuesta.temporal) Result.retry() else Result.success()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            Result.retry()
        }
    }
}
