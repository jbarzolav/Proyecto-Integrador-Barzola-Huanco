package com.ejemplo.publicarproducto.model

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.ejemplo.publicarproducto.MainActivity

/** Publica en la bandeja del sistema los avisos nuevos que entrega el backend. */
object NotificacionesSistema {
    private const val CANAL = "pulgatec_avisos"
    private const val PREFERENCIAS = "pulgatec_notificaciones_sistema"

    fun crearCanal(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val canal = NotificationChannel(
            CANAL,
            "Avisos de PulgaTec",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply { description = "Novedades de pedidos, mensajes y publicaciones" }
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(canal)
    }

    /** La primera sincronización establece la línea base y no muestra avisos antiguos. */
    fun publicarNuevas(context: Context, usuarioId: Long, avisos: List<NotificacionResponse>) {
        if (usuarioId <= 0L || avisos.isEmpty()) return
        crearCanal(context)
        val preferencias = context.getSharedPreferences(PREFERENCIAS, Context.MODE_PRIVATE)
        val clave = "ultimo_id_$usuarioId"
        val ultimoId = preferencias.getLong(clave, -1L)
        val ids = avisos.mapNotNull { it.idNotificacion }.filter { it > 0L }
        if (ids.isEmpty()) return
        if (ultimoId < 0L) {
            preferencias.edit().putLong(clave, ids.maxOrNull() ?: 0L).apply()
            return
        }

        val nuevos = avisos.filter { aviso ->
            val id = aviso.idNotificacion ?: return@filter false
            id > ultimoId && aviso.estado.equals("PENDIENTE", ignoreCase = true)
        }.sortedBy { it.idNotificacion }

        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(
                context, Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            preferencias.edit().putLong(clave, maxOf(ultimoId, ids.maxOrNull() ?: ultimoId)).apply()
            return
        }

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra("abrir_notificaciones", true)
        }
        val pendingIntent = PendingIntent.getActivity(
            context, usuarioId.toInt(), intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val manager = NotificationManagerCompat.from(context)
        nuevos.takeLast(5).forEach { aviso ->
            val id = aviso.idNotificacion ?: return@forEach
            val titulo = titulo(aviso.tipo)
            val notificacion = NotificationCompat.Builder(context, CANAL)
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setContentTitle(titulo)
                .setContentText(aviso.resumen?.takeIf(String::isNotBlank) ?: "Tienes una novedad en PulgaTec.")
                .setStyle(NotificationCompat.BigTextStyle().bigText(aviso.resumen ?: titulo))
                .setContentIntent(pendingIntent)
                .setAutoCancel(true)
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .build()
            manager.notify(id.toInt(), notificacion)
        }
        preferencias.edit().putLong(clave, maxOf(ultimoId, ids.maxOrNull() ?: ultimoId)).apply()
    }

    private fun titulo(tipo: String?): String = when (tipo?.uppercase()) {
        "NUEVA_COMPRA" -> "Nueva compra"
        "CAMBIO_ESTADO_PEDIDO" -> "Actualización de pedido"
        "NUEVO_MENSAJE" -> "Nuevo mensaje"
        "STOCK_BAJO" -> "Stock bajo"
        else -> "Aviso de PulgaTec"
    }
}
