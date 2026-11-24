package com.ejemplo.publicarproducto.model.remote

import retrofit2.http.*
import java.math.BigDecimal

/** Selección del carrito que se pasa al checkout, con el método de cobro elegido (YAPE o EFECTIVO). */
data class SeleccionGrupo(val vendedorId: Long, val itemIds: List<Long>, val metodoPago: String)
data class CodigoOperacionYape(val codigoOperacion: String?)
data class ResultadoReembolso(val resultado: String)
data class MotivoRechazo(val motivo: String?)

/**
 * Vista del checkout y comprobante del cobro. Los campos nuevos son
 * nullable para que Gson los deje en null cuando el backend (o un pedido
 * histórico) no los envía.
 */
data class PagoGrupo(val idPedido: Long, val codigoPedido: String, val vendedorId: Long, val total: BigDecimal,
    val moneda: String, val estadoPago: String, val estadoEntrega: String, val referencia: String,
    val estadoReembolso: String?, val metodoPago: String? = null, val codigoOperacion: String? = null,
    val fechaPago: String? = null, val telefonoYape: String? = null, val mensaje: String? = null)

interface CheckoutApi {
    // Carrito → pedido con reserva temporal (HU 64.1).
    @POST("api/pedidos/checkout") suspend fun crear(@Body seleccion: SeleccionGrupo): PagoGrupo
    @POST("api/pedidos/checkout/{id}/reintentar") suspend fun reintentar(@Path("id") id: Long): PagoGrupo

    // Cobro estilo inDrive: el comprador registra el Yape y el vendedor confirma.
    @GET("api/pedidos/{id}/pago") suspend fun verPago(@Path("id") id: Long): PagoGrupo
    @POST("api/pedidos/{id}/pago/yape") suspend fun pagarYape(@Path("id") id: Long, @Body cuerpo: CodigoOperacionYape): PagoGrupo
    @POST("api/vendedores/me/pedidos/{id}/pago/confirmar") suspend fun confirmarCobro(@Path("id") id: Long): PagoGrupo
    @POST("api/vendedores/me/pedidos/{id}/pago/rechazar") suspend fun rechazarComprobante(@Path("id") id: Long, @Body cuerpo: MotivoRechazo): PagoGrupo

    // Devolución del pedido pagado (HU 65).
    @POST("api/pedidos/{id}/reembolso/solicitar") suspend fun solicitarReembolso(@Path("id") id: Long): PagoGrupo
    @POST("api/vendedores/me/pedidos/{id}/reembolso/resultado") suspend fun resolverReembolso(@Path("id") id: Long, @Body cuerpo: ResultadoReembolso): PagoGrupo

    // Entrega (HU 63): el resumen del pedido sirve a comprador y vendedor.
    @GET("api/conversaciones/entrega/{id}/pedido") suspend fun resumen(@Path("id") id: Long): PagoGrupo
    @GET("api/conversaciones/entrega/{id}/mensajes") suspend fun mensajes(@Path("id") id: Long): List<MensajeEntregaDto>
    @POST("api/conversaciones/entrega/{id}/mensajes") suspend fun enviar(@Path("id") id: Long,@Body mensaje: TextoEntrega): MensajeEntregaDto
}
data class TextoEntrega(val texto:String)
data class MensajeEntregaDto(val id:Long, val autorId:Long, val texto:String, val fecha:String)
