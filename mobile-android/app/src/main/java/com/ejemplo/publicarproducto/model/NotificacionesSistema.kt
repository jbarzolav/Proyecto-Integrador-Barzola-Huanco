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
            "Pedidos, ventas y mensajes",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply { description = "Avisos sobre tus compras, ventas, conversaciones y productos" }
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(canal)
    }

    /** La primera sincronización establece la línea base y no muestra avisos antiguos. */
    fun publicarNuevas(context: Context, usuarioId: Long, avisos: List<NotificacionResponse>) {
        if (usuarioId <= 0L) return
        crearCanal(context)
        val preferencias = context.getSharedPreferences(PREFERENCIAS, Context.MODE_PRIVATE)
        val clave = "ultimo_id_$usuarioId"
        val ultimoId = preferencias.getLong(clave, -1L)
        val ids = avisos.mapNotNull { it.idNotificacion }.filter { it > 0L }
        if (ultimoId < 0L) {
            preferencias.edit().putLong(clave, ids.maxOrNull() ?: 0L).apply()
            return
        }
        if (avisos.isEmpty() || ids.isEmpty()) return

        val nuevos = avisos.filter { aviso ->
            val id = aviso.idNotificacion ?: return@filter false
            id > ultimoId && aviso.estado.equals("PENDIENTE", ignoreCase = true)
        }.sortedBy { it.idNotificacion }

        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(
                context, Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            // Conserva el cursor para que los avisos nuevos pendientes puedan
            // entregarse si el usuario concede el permiso más adelante.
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
        // Publica todos los eventos nuevos: limitar a cinco y avanzar el cursor
        // al último ID dejaba compras sin notificar si llegaban varias juntas.
        nuevos.forEach { aviso ->
            val id = aviso.idNotificacion ?: return@forEach
            val texto = textoPara(aviso)
            val notificacion = NotificationCompat.Builder(context, CANAL)
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setContentTitle(texto.titulo)
                .setContentText(texto.mensaje)
                .setStyle(NotificationCompat.BigTextStyle().bigText(texto.mensaje))
                .setContentIntent(pendingIntent)
                .setAutoCancel(true)
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .build()
            manager.notify(id.toInt(), notificacion)
        }
        preferencias.edit().putLong(clave, maxOf(ultimoId, ids.maxOrNull() ?: ultimoId)).apply()
    }

    private data class TextoNotificacion(val titulo: String, val mensaje: String)

    /** Traduce los eventos del backend a mensajes claros para quien los recibe. */
    private fun textoPara(aviso: NotificacionResponse): TextoNotificacion {
        val resumen = aviso.resumen.orEmpty()
        val numeroPedido = aviso.idPedido?.let { "N.º $it" }

        return when (aviso.tipo?.uppercase()) {
            "NUEVA_COMPRA" -> TextoNotificacion(
                titulo = "¡Compra recibida!",
                mensaje = resumen.ifBlank {
                    numeroPedido?.let { "Te llegó el pedido $it. Revisa Ventas para ver los productos." }
                        ?: "Te llegó un pedido nuevo. Revisa Ventas para ver los productos."
                }
            )

            "CAMBIO_ESTADO_PEDIDO" -> {
                val estado = Regex("""cambió a\s+(.+?)(?:\.|$)""", RegexOption.IGNORE_CASE)
                    .find(resumen)?.groupValues?.getOrNull(1)?.estadoAmigable()
                val pedido = numeroPedido ?: "Tu pedido"
                when (estado) {
                    "Registrado" -> TextoNotificacion(
                        "¡Compra recibida!", "$pedido fue recibido. El vendedor lo revisará pronto."
                    )
                    "En proceso" -> TextoNotificacion(
                        "¡Tu pedido avanza!", "El vendedor ya está preparando $pedido."
                    )
                    "Entregado" -> TextoNotificacion(
                        "Pedido entregado", "$pedido figura como entregado. ¡Esperamos que lo disfrutes!"
                    )
                    "Cancelado" -> TextoNotificacion(
                        "Pedido cancelado", "$pedido fue cancelado. Abre PulgaTec para ver los detalles."
                    )
                    else -> TextoNotificacion(
                        "Hay novedades en tu compra", "Tu pedido tiene una actualización. Entra a PulgaTec para conocerla."
                    )
                }
            }

            "NUEVO_MENSAJE" -> if (resumen.contains("vendedor", ignoreCase = true)) {
                TextoNotificacion(
                    "¡Te respondieron una consulta!",
                    "El vendedor ya respondió tu pregunta. Entra al chat para continuar."
                )
            } else {
                TextoNotificacion(
                    "Tienes un mensaje de un cliente",
                    "Un cliente te escribió por uno de tus productos. Entra a Consultas para responder."
                )
            }

            "NUEVO_ENCUENTRO" -> TextoNotificacion(
                titulo = "Nuevo mensaje para coordinar",
                mensaje = numeroPedido?.let { "Tienes un mensaje nuevo sobre la entrega del pedido $it." }
                    ?: "Tienes un mensaje nuevo para coordinar una entrega."
            )

            "STOCK_BAJO" -> {
                val detalle = Regex(
                    """Stock bajo en ["“](.+?)["”]: quedan (\d+) unidades""",
                    RegexOption.IGNORE_CASE
                )
                    .find(resumen)
                val producto = detalle?.groupValues?.getOrNull(1)
                val cantidad = detalle?.groupValues?.getOrNull(2)
                TextoNotificacion(
                    titulo = "Revisa el stock de tu producto",
                    mensaje = if (producto != null && cantidad != null) {
                        "A $producto le quedan $cantidad unidades. Revisa tu publicación y repón cuando puedas."
                    } else {
                        "Uno de tus productos tiene pocas unidades. Revisa tu inventario en PulgaTec."
                    }
                )
            }

            else -> TextoNotificacion(
                "Tienes una novedad en PulgaTec",
                "Abre la app para ver la actualización de tus compras, ventas o productos."
            )
        }
    }

    private fun String.estadoAmigable(): String = when (trim().uppercase()) {
        "REGISTRADO" -> "Registrado"
        "EN PROCESO", "EN_PROCESO" -> "En proceso"
        "ENTREGADO" -> "Entregado"
        "CANCELADO" -> "Cancelado"
        else -> trim()
    }
}
