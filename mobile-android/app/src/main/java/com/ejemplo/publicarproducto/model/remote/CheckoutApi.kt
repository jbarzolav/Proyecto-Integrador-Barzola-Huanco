package com.ejemplo.publicarproducto.model.remote

import retrofit2.http.*
import java.math.BigDecimal

data class SeleccionGrupo(val vendedorId: Long, val itemIds: List<Long>, val metodoPago: String)
data class SeleccionCarritoCompleto(val itemIds: List<Long>, val metodoPago: String, val claveCheckout: String)
data class CodigoOperacionYape(val codigoOperacion: String, val comentario: String?)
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
    val fechaPago: String? = null, val telefonoYape: String? = null, val comentarioPago: String? = null,
    val mensaje: String? = null) {

    val puedeCoordinar: Boolean
        get() = estadoEntrega == "EN_PROCESO" || estadoEntrega == "ENTREGADO"
}

interface CheckoutApi {
    @POST("api/pedidos/checkout") suspend fun crear(@Body seleccion: SeleccionGrupo): PagoGrupo
    @POST("api/pedidos/checkout/grupos") suspend fun crearGrupo(@Body seleccion: SeleccionCarritoCompleto): List<PagoGrupo>
    @POST("api/pedidos/checkout/{id}/reintentar") suspend fun reintentar(@Path("id") id: Long): PagoGrupo

    @GET("api/pedidos/{id}/pago") suspend fun verPago(@Path("id") id: Long): PagoGrupo
    @POST("api/pedidos/{id}/pago/yape") suspend fun pagarYape(@Path("id") id: Long, @Body cuerpo: CodigoOperacionYape): PagoGrupo
    @POST("api/vendedores/me/pedidos/{id}/pago/confirmar") suspend fun confirmarCobro(@Path("id") id: Long): PagoGrupo
    @POST("api/vendedores/me/pedidos/{id}/pago/rechazar") suspend fun rechazarComprobante(@Path("id") id: Long, @Body cuerpo: MotivoRechazo): PagoGrupo

    @POST("api/pedidos/{id}/reembolso/solicitar") suspend fun solicitarReembolso(@Path("id") id: Long): PagoGrupo
    @POST("api/vendedores/me/pedidos/{id}/reembolso/resultado") suspend fun resolverReembolso(@Path("id") id: Long, @Body cuerpo: ResultadoReembolso): PagoGrupo

    @GET("api/conversaciones/entrega/{id}/pedido") suspend fun resumen(@Path("id") id: Long): PagoGrupo
    @GET("api/conversaciones/entrega") suspend fun listarChatsEntrega(): List<ResumenChatEntregaDto>
    @GET("api/conversaciones/entrega/{id}") suspend fun abrirEntrega(@Path("id") id: Long): HiloEntregaDto
    @GET("api/conversaciones/entrega/{id}/mensajes") suspend fun mensajes(@Path("id") id: Long): List<MensajeEntregaDto>
    @POST("api/conversaciones/entrega/{id}/mensajes") suspend fun enviar(@Path("id") id: Long,@Body mensaje: TextoEntrega): MensajeEntregaDto
}
data class TextoEntrega(val texto:String)
data class HiloEntregaDto(val idPedido:Long, val compradorId:Long, val vendedorId:Long?,
    val nombreComprador:String?, val nombreVendedor:String?)
data class MensajeEntregaDto(val id:Long, val autorId:Long, val texto:String, val fecha:String)
data class ResumenChatEntregaDto(
    val idPedido: Long,
    val codigoPedido: String,
    val nombreContacto: String?,
    val estadoPago: String,
    val metodoPago: String,
    val total: BigDecimal,
    val productos: List<String> = emptyList(),
    val ultimoMensaje: String?,
    val fechaUltimoMensaje: String?,
    val mensajePropio: Boolean = false,
    // Disponible en el backend para los filtros por período de la coordinación.
    val fechaPedido: String? = null
)
