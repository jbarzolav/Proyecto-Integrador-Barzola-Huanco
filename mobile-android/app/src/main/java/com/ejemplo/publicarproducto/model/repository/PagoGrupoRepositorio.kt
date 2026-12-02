package com.ejemplo.publicarproducto.model.repository

import com.ejemplo.publicarproducto.model.remote.*

class PagoGrupoRepositorio(private val api: CheckoutApi = UserApiClient.checkoutApi) {
    suspend fun crear(vendedor: Long, items: List<Long>, metodoPago: String) =
        api.crear(SeleccionGrupo(vendedor, items, metodoPago))
    suspend fun crearGrupo(items: List<Long>, metodoPago: String, claveCheckout: String) =
        api.crearGrupo(SeleccionCarritoCompleto(items, metodoPago, claveCheckout))
    suspend fun resumen(id: Long) = api.resumen(id)
    suspend fun listarChatsEntrega() = api.listarChatsEntrega()
    suspend fun reintentar(id: Long) = api.reintentar(id)

    suspend fun verPago(id: Long) = api.verPago(id)
    suspend fun pagarYape(id: Long, codigo: String, comentario: String?) =
        api.pagarYape(id, CodigoOperacionYape(codigo, comentario))
    suspend fun confirmarCobro(id: Long) = api.confirmarCobro(id)
    suspend fun rechazarComprobante(id: Long, motivo: String?) = api.rechazarComprobante(id, MotivoRechazo(motivo))

    suspend fun solicitar(id: Long) = api.solicitarReembolso(id)
    suspend fun devolver(id: Long, aprobado: Boolean) =
        api.resolverReembolso(id, ResultadoReembolso(if (aprobado) "APROBADO" else "FALLIDO"))

    suspend fun abrirEntrega(id: Long) = api.abrirEntrega(id)
    suspend fun mensajes(id: Long) = api.mensajes(id)
    suspend fun enviar(id: Long, texto: String) = api.enviar(id, TextoEntrega(texto))
}
