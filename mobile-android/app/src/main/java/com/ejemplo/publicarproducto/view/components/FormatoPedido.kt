package com.ejemplo.publicarproducto.view.components

import com.ejemplo.publicarproducto.model.NotificacionResponse
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

internal fun estadoPedidoVisible(estado: String?): String = when (
    com.ejemplo.publicarproducto.domain.claveEstadoPedido(estado)
) {
    "REGISTRADO" -> "Registrado"
    "EN_PROCESO" -> "En proceso"
    "ENTREGADO" -> "Entregado"
    "CANCELADO" -> "Cancelado"
    else -> estado?.replace('_', ' ')?.lowercase(Locale("es", "PE"))
        ?.replaceFirstChar { it.titlecase(Locale("es", "PE")) }
        ?: "Registrado"
}

internal fun fechaHoraPedidoVisible(valor: String?): String {
    if (valor.isNullOrBlank()) return "-"
    return runCatching {
        LocalDateTime.parse(valor).format(
            DateTimeFormatter.ofPattern("d MMM yyyy, HH:mm", Locale("es", "PE"))
        )
    }.getOrDefault(valor)
}

internal fun resumenNotificacionVisible(aviso: NotificacionResponse): String {
    if (aviso.tipo == "NUEVA_COMPRA") {
        return aviso.resumen?.takeIf(String::isNotBlank)
            ?: "¡Compra recibida! Revisa Ventas para ver los productos."
    }
    // HU 53 - El aviso de mensaje ya llega redactado por el backend.
    if (aviso.tipo == "NUEVO_MENSAJE") {
        return aviso.resumen ?: "Nuevo mensaje en una consulta."
    }
    if (aviso.tipo == "NUEVO_ENCUENTRO") {
        return aviso.resumen ?: "Nuevo mensaje para coordinar la entrega."
    }
    // HU 58 - El aviso de stock bajo identifica la publicación del vendedor.
    if (aviso.tipo == "STOCK_BAJO") {
        return aviso.resumen
            ?: "Queda poco stock en una de tus publicaciones."
    }

    val estado = Regex("cambió a\\s+(.+?)[.]?$", RegexOption.IGNORE_CASE)
        .find(aviso.resumen.orEmpty())?.groupValues?.get(1)?.removeSuffix(".")
    return if (estado != null) {
        "El estado de tu compra cambió a ${estadoPedidoVisible(estado)}."
    } else {
        "El estado de tu compra fue actualizado."
    }
}
