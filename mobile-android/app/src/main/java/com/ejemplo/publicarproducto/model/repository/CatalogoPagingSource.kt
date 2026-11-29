package com.ejemplo.publicarproducto.model.repository

import androidx.paging.PagingSource
import androidx.paging.PagingState
import com.ejemplo.publicarproducto.model.ProductoResponse
import com.ejemplo.publicarproducto.model.remote.ResultadoApi
import kotlinx.coroutines.CancellationException
import java.io.IOException
import java.math.BigDecimal

data class FiltrosCatalogo(
    val sort: String? = null,
    val categoria: String? = null,
    val precioMin: BigDecimal? = null,
    val precioMax: BigDecimal? = null,
    val vendedorId: Long? = null
)

class CatalogoPagingSource(
    private val repositorio: ProductosRepositorio,
    private val filtros: FiltrosCatalogo
) : PagingSource<Int, ProductoResponse>() {
    override suspend fun load(params: LoadParams<Int>): LoadResult<Int, ProductoResponse> {
        val page = params.key ?: 0
        return try {
            when (val respuesta = repositorio.listarCatalogoPagina(
                page = page,
                size = params.loadSize.coerceIn(1, 20),
                sort = filtros.sort,
                categoria = filtros.categoria,
                precioMin = filtros.precioMin,
                precioMax = filtros.precioMax,
                vendedorId = filtros.vendedorId
            )) {
                is ResultadoApi.Exito -> {
                    val pagina = respuesta.valor
                    LoadResult.Page(
                        data = pagina.content,
                        prevKey = if (pagina.first) null else page - 1,
                        nextKey = if (pagina.last || pagina.content.isEmpty()) null else page + 1
                    )
                }
                is ResultadoApi.Error -> LoadResult.Error(IOException(respuesta.mensaje))
            }
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            LoadResult.Error(error)
        }
    }

    override fun getRefreshKey(state: PagingState<Int, ProductoResponse>): Int? =
        state.anchorPosition?.let { position ->
            state.closestPageToPosition(position)?.prevKey?.plus(1)
                ?: state.closestPageToPosition(position)?.nextKey?.minus(1)
        }
}
