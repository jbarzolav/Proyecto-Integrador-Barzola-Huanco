package com.ejemplo.publicarproducto.model.repository

import com.ejemplo.publicarproducto.model.remote.*

class PagoGrupoRepositorio(private val api: CheckoutApi = UserApiClient.checkoutApi) {
    // Checkout por vendedor con el método de cobro elegido (Yape o efectivo).
    suspend fun crear(vendedor: Long, items: List<Long>, metodoPago: String) =
        api.crear(SeleccionGrupo(vendedor, items, metodoPago))
    suspend fun resumen(id: Long) = api.resumen(id)
    suspend fun reintentar(id: Long) = api.reintentar(id)

    // Cobro: el comprador registra el código Yape; el vendedor confirma o rechaza.
    suspend fun verPago(id: Long) = api.verPago(id)
    suspend fun pagarYape(id: Long, codigo: String?) = api.pagarYape(id, CodigoOperacionYape(codigo))
    suspend fun confirmarCobro(id: Long) = api.confirmarCobro(id)
    suspend fun rechazarComprobante(id: Long, motivo: String?) = api.rechazarComprobante(id, MotivoRechazo(motivo))

    // Devolución (HU 65): la pide el comprador y la resuelve el vendedor.
    suspend fun solicitar(id: Long) = api.solicitarReembolso(id)
    suspend fun devolver(id: Long, aprobado: Boolean) =
        api.resolverReembolso(id, ResultadoReembolso(if (aprobado) "APROBADO" else "FALLIDO"))

    // Chat de entrega (HU 63).
    suspend fun mensajes(id: Long) = api.mensajes(id)
    suspend fun enviar(id: Long, texto: String) = api.enviar(id, TextoEntrega(texto))
}
