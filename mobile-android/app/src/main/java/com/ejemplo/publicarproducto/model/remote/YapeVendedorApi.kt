package com.ejemplo.publicarproducto.model.remote

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.PUT

data class NumeroYape(val numero: String?)

interface YapeVendedorApi {
    @GET("api/vendedores/me/yape")
    suspend fun consultar(): Response<NumeroYape>

    @PUT("api/vendedores/me/yape")
    suspend fun guardar(@Body numero: NumeroYape): Response<NumeroYape>
}
