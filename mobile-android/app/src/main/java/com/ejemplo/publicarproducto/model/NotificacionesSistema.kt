package com.ejemplo.publicarproducto.model

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.ejemplo.publicarproducto.MainActivity
import com.ejemplo.publicarproducto.R

/** Publica en la bandeja del sistema los avisos nuevos que entrega el backend. */
object NotificacionesSistema {
    // Canal versionado para que Android aplique el nombre y descripción de marca
    // también a quienes ya instalaron una versión anterior.
    private const val CANAL = "pulgatec_actividad_v2"
    private const val PREFERENCIAS = "pulgatec_notificaciones_sistema"
    private const val COLOR_MARCA = 0xFF08B5D2.toInt()

    fun crearCanal(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val canal = NotificationChannel(
            CANAL,
            "Actividad de PulgaTec",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Compras, ventas, pagos, coordinación y stock de tus productos"
        }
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

        val manager = NotificationManagerCompat.from(context)
        // Publica todos los eventos nuevos; limitar a cinco y avanzar el cursor
        // al último ID dejaba compras sin notificar si llegaban varias juntas.
        nuevos.forEach { aviso ->
            val id = aviso.idNotificacion ?: return@forEach
            val texto = textoPara(aviso)
            val intent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                putExtra("abrir_notificaciones", true)
                putExtra("notificacion_id", id)
                putExtra("usuario_aviso", usuarioId)
                putExtra("tipo_aviso", aviso.tipo)
                putExtra("destino_aviso", when (aviso.tipo) {
                    "NUEVO_MENSAJE" -> aviso.idConversacion
                    "STOCK_BAJO" -> aviso.productoId
                    else -> aviso.idPedido
                } ?: 0L)
            }
            val pendingIntent = PendingIntent.getActivity(
                context, id.hashCode(), intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val notificacion = NotificationCompat.Builder(context, CANAL)
                .setSmallIcon(R.drawable.ic_stat_pulgatec)
                .setColor(COLOR_MARCA)
                .setCategory(categoriaPara(aviso.tipo))
                .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
                .setContentTitle(texto.titulo)
                .setContentText(texto.mensaje)
                .setStyle(
                    NotificationCompat.BigTextStyle()
                        .setBigContentTitle(texto.titulo)
                        .bigText(texto.mensaje)
                )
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
        val resumen = aviso.resumen.orEmpty().trim()
        val numeroPedido = aviso.idPedido?.let { "N.º $it" }

        return when (aviso.tipo?.uppercase()) {
            "NUEVA_COMPRA" -> TextoNotificacion(
                titulo = "Nueva venta en PulgaTec",
                mensaje = resumen.ifBlank {
                    numeroPedido?.let { "Recibiste el pedido $it. Entra a Ventas para revisar los productos y coordinar." }
                        ?: "Recibiste una compra nueva. Entra a Ventas para revisar los productos y coordinar."
                }
            )

            "CAMBIO_ESTADO_PEDIDO" -> {
                val estado = Regex("""cambió a\s+(.+?)(?:\.|$)""", RegexOption.IGNORE_CASE)
                    .find(resumen)?.groupValues?.getOrNull(1)?.estadoAmigable()
                val pedido = numeroPedido?.let { "Tu pedido $it" } ?: "Tu pedido"
                when (estado) {
                    "Registrado" -> TextoNotificacion(
                        "¡Compra recibida!", "$pedido fue recibido. El vendedor lo revisará pronto."
                    )
                    "En proceso" -> TextoNotificacion(
                        "¡Tu pedido avanza!", "El vendedor ya está preparando tu pedido. Abre PulgaTec para ver el avance."
                    )
                    "Entregado" -> TextoNotificacion(
                        "Pedido entregado", "$pedido ya fue entregado. ¡Que disfrutes tu compra!"
                    )
                    "Cancelado" -> TextoNotificacion(
                        "Pedido cancelado", "$pedido fue cancelado. Puedes consultar los detalles en Mis pedidos."
                    )
                    else -> TextoNotificacion(
                        "Hay novedades en tu compra", "Tu pedido tiene una actualización. Entra a PulgaTec para conocerla."
                    )
                }
            }

            "NUEVO_MENSAJE" -> if (resumen.contains("vendedor", ignoreCase = true)) {
                TextoNotificacion(
                    "Respuesta del vendedor",
                    "El vendedor respondió tu consulta. Abre PulgaTec para continuar la conversación."
                )
            } else {
                TextoNotificacion(
                    "Nuevo mensaje de un cliente",
                    "Un cliente te escribió por uno de tus productos. Abre PulgaTec para responder."
                )
            }

            "NUEVO_ENCUENTRO" -> TextoNotificacion(
                titulo = "Mensaje para coordinar la entrega",
                mensaje = numeroPedido?.let { "Tienes una novedad sobre la entrega del pedido $it. Abre PulgaTec para responder." }
                    ?: "Tienes una novedad para coordinar una entrega. Abre PulgaTec para responder."
            )

            "STOCK_BAJO" -> {
                val detalle = Regex(
                    """Stock bajo en ["“](.+?)["”]: quedan (\d+) unidades""",
                    RegexOption.IGNORE_CASE
                ).find(resumen)
                val producto = detalle?.groupValues?.getOrNull(1)
                val cantidad = detalle?.groupValues?.getOrNull(2)
                TextoNotificacion(
                    titulo = "Stock bajo: revisa tu publicación",
                    mensaje = if (producto != null && cantidad != null) {
                        "A $producto le quedan $cantidad unidades. Abre PulgaTec para revisar tu inventario."
                    } else {
                        "Uno de tus productos tiene pocas unidades. Abre PulgaTec para revisar tu inventario."
                    }
                )
            }

            else -> TextoNotificacion(
                "Novedad en PulgaTec",
                resumen.ifBlank { "Tienes una actualización sobre tus compras, ventas o productos." }
            )
        }
    }

    private fun categoriaPara(tipo: String?): String = when (tipo?.uppercase()) {
        "NUEVO_MENSAJE", "NUEVO_ENCUENTRO" -> NotificationCompat.CATEGORY_MESSAGE
        "NUEVA_COMPRA" -> NotificationCompat.CATEGORY_SOCIAL
        "CAMBIO_ESTADO_PEDIDO", "STOCK_BAJO" -> NotificationCompat.CATEGORY_STATUS
        else -> NotificationCompat.CATEGORY_EVENT
    }

    private fun String.estadoAmigable(): String = when (trim().uppercase()) {
        "REGISTRADO" -> "Registrado"
        "EN PROCESO", "EN_PROCESO" -> "En proceso"
        "ENTREGADO" -> "Entregado"
        "CANCELADO" -> "Cancelado"
        else -> trim()
    }
}
