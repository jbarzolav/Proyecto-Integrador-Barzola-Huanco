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
    val vendedorId: Long? = null,
    /** Oculta en el catálogo las publicaciones de la sesión actual. */
    val excluirVendedorId: Long? = null
)

class CatalogoPagingSource(
    private val repositorio: ProductosRepositorio,
    private val filtros: FiltrosCatalogo
) : PagingSource<Int, ProductoResponse>() {
    override suspend fun load(params: LoadParams<Int>): LoadResult<Int, ProductoResponse> {
        val page = params.key ?: 0
        return try {
            var paginaSolicitada = page
            var respuesta: ResultadoApi<com.ejemplo.publicarproducto.model.PaginaCatalogoResponse>
            var contenidoVisible: List<ProductoResponse>
            var ultimaPagina: Boolean
            do {
                respuesta = repositorio.listarCatalogoPagina(
                    page = paginaSolicitada,
                    size = params.loadSize.coerceIn(1, 20),
                    sort = filtros.sort,
                    categoria = filtros.categoria,
                    precioMin = filtros.precioMin,
                    precioMax = filtros.precioMax,
                    vendedorId = filtros.vendedorId
                )
                if (respuesta is ResultadoApi.Error) return LoadResult.Error(IOException(respuesta.mensaje))
                val paginaRespuesta = (respuesta as ResultadoApi.Exito).valor
                contenidoVisible = paginaRespuesta.content.filterNot { producto ->
                    filtros.excluirVendedorId != null && producto.vendedorId == filtros.excluirVendedorId
                }
                ultimaPagina = paginaRespuesta.last
                paginaSolicitada++
            } while (contenidoVisible.isEmpty() && !ultimaPagina)

            LoadResult.Page(
                data = contenidoVisible,
                prevKey = if (page == 0) null else page - 1,
                nextKey = if (ultimaPagina) null else paginaSolicitada
            )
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
