package com.ejemplo.publicarproducto.viewmodel

import com.ejemplo.publicarproducto.domain.*
import android.app.Application
import android.net.Uri
import android.provider.OpenableColumns
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.ejemplo.publicarproducto.model.di.ProveedorDatos
import com.ejemplo.publicarproducto.model.repository.ProductosRepositorio
import com.ejemplo.publicarproducto.model.ProductoRequest
import com.ejemplo.publicarproducto.model.remote.ResultadoApi
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed interface PublicarUiState {
    data object Idle : PublicarUiState
    data object Loading : PublicarUiState
    data class Success(val mensaje: String) : PublicarUiState
    data class Error(val mensaje: String) : PublicarUiState
}

/**
 * HU 01 - Publicar producto.
 * HU 02 - Asociar la imagen real del producto (multipart).
 *
 * El ViewModel no habla con Retrofit: delega en [ProductosRepositorio], que
 * arma el `multipart/form-data`. Las reglas del formulario están en
 * [ValidadorPublicacion].
 */
class PublicarProductoViewModel(application: Application) :
    AndroidViewModel(application) {

    companion object {
        const val MAX_IMAGENES = 10
    }

    /** Repositorio de productos (se resuelve en cada llamada). */
    private val repositorio: ProductosRepositorio
        get() = ProveedorDatos.actual.productos

    var nombre by mutableStateOf("")
    var descripcion by mutableStateOf("")
    var precio by mutableStateOf("")
    var stock by mutableStateOf("")
    var categoria by mutableStateOf("")
    var estado by mutableStateOf("DISPONIBLE")

    /** Fotos elegidas para la galería del producto; la primera será la portada. */
    var imagenesUri by mutableStateOf<List<String>>(emptyList())
        private set

    var imagenesSubidas by mutableStateOf<Set<String>>(emptySet())
        private set

    var progresoSubida by mutableStateOf(0)
        private set

    private var idProductoPendiente by mutableStateOf<Long?>(null)
    val publicacionPendiente: Boolean get() = idProductoPendiente != null

    var erroresCampo by mutableStateOf<Map<String, String>>(emptyMap())
        private set

    var uiState by mutableStateOf<PublicarUiState>(PublicarUiState.Idle)
        private set

    fun onNombreChange(v: String) {
        nombre = v
        limpiarError("nombre")
    }

    fun onDescripcionChange(v: String) {
        descripcion = v
        limpiarError("descripcion")
    }

    fun onPrecioChange(v: String) {
        precio = v
        limpiarError("precio")
    }

    fun onStockChange(v: String) {
        stock = v
        limpiarError("stock")
    }

    fun onCategoriaChange(v: String) {
        categoria = v
        limpiarError("categoria")
    }

    fun onEstadoChange(v: String) {
        estado = v
    }

    /** Añade fotos distintas hasta el máximo que admite el catálogo. */
    fun agregarImagenes(uris: List<Uri>) {
        var formatoInvalido = false
        var excedioLimite = false
        val seleccion = imagenesUri.toMutableList()
        uris.forEach { uri ->
            val valor = uri.toString()
            if (valor in seleccion) return@forEach
            if (!formatoPermitido(uri)) {
                formatoInvalido = true
                return@forEach
            }
            if (seleccion.size >= MAX_IMAGENES) {
                excedioLimite = true
                return@forEach
            }
            seleccion += valor
        }
        imagenesUri = seleccion
        erroresCampo = when {
            formatoInvalido -> erroresCampo + ("imagen" to "Usa fotos JPG, JPEG o PNG.")
            excedioLimite -> erroresCampo + ("imagen" to "Puedes agregar hasta 10 fotos por producto.")
            else -> erroresCampo - "imagen"
        }
        if (imagenesUri.isNotEmpty()) uiState = PublicarUiState.Idle
    }

    fun quitarImagen(uri: String) {
        if (uri in imagenesSubidas) return
        imagenesUri = imagenesUri - uri
        erroresCampo = erroresCampo - "imagen"
        uiState = PublicarUiState.Idle
    }

    fun imagenPuedeQuitarse(uri: String): Boolean = uri !in imagenesSubidas

    fun cantidadFotosSubidas(): Int = imagenesSubidas.size

    fun hayEspacioParaImagenes(): Boolean = imagenesUri.size < MAX_IMAGENES

    private fun limpiarError(campo: String) {
        if (erroresCampo.containsKey(campo)) {
            erroresCampo = erroresCampo - campo
        }
        uiState = PublicarUiState.Idle
    }

    // ------------------------------------------------------------------
    // Utilidades de imagen
    // ------------------------------------------------------------------

    private fun resolver() = getApplication<Application>().contentResolver

    private fun nombreArchivo(uri: Uri): String? {
        return try {
            resolver().query(uri, null, null, null, null)?.use { cursor ->
                val indice = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (indice >= 0 && cursor.moveToFirst()) cursor.getString(indice) else null
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun formatoPermitido(uri: Uri): Boolean {
        val mime = resolver().getType(uri)?.lowercase().orEmpty()
        val nombre = nombreArchivo(uri)?.lowercase()

        // Si el proveedor no informa el nombre, se confía en el MIME
        val extensionOk = nombre == null || ValidadorPublicacion.extensionPermitida(nombre)
        val mimeOk = ValidadorPublicacion.mimePermitido(mime)

        return extensionOk && mimeOk
    }

    // ------------------------------------------------------------------
    // Validación
    // ------------------------------------------------------------------

    private fun validar(): Boolean {
        erroresCampo = ValidadorPublicacion.validar(
            nombre = nombre,
            descripcion = descripcion,
            precio = precio,
            stock = stock,
            categoria = categoria,
            requiereImagen = true,
            imagenPresente = imagenesUri.isNotEmpty()
        )
        return erroresCampo.isEmpty()
    }

    // ------------------------------------------------------------------
    // Publicar (HU01 + HU02)
    // ------------------------------------------------------------------

    fun publicar() {
        if (!validar()) {
            uiState = PublicarUiState.Error(
                "Corrige los campos marcados antes de publicar."
            )
            return
        }

        uiState = PublicarUiState.Loading

        viewModelScope.launch {
            val idProducto = idProductoPendiente ?: run {
                val request = ProductoRequest(
                    nombre = nombre.trim(),
                    descripcion = descripcion.trim(),
                    precio = precio.toDouble(),
                    stock = stock.toInt(),
                    categoria = categoria.trim(),
                    estado = estado,
                    imagenUrl = "",
                    vendedorId = 0L
                )
                when (val resultado = repositorio.crearProducto(request)) {
                    is ResultadoApi.Exito -> resultado.valor.id
                    is ResultadoApi.Error -> {
                        uiState = PublicarUiState.Error(resultado.mensaje)
                        return@launch
                    }
                }?.also { idProductoPendiente = it } ?: run {
                    uiState = PublicarUiState.Error("No se pudo crear la publicación. Inténtalo de nuevo.")
                    return@launch
                }
            }

            val pendientes = imagenesUri.filterNot(imagenesSubidas::contains)
            for (valorUri in pendientes) {
                progresoSubida = imagenesSubidas.size + 1
                val uri = Uri.parse(valorUri)
                val mime = resolver().getType(uri).orEmpty()
                val nombreArchivo = nombreArchivo(uri)
                val bytes = try {
                    withContext(Dispatchers.IO) {
                        resolver().openInputStream(uri)?.use { entrada -> entrada.readBytes() }
                    }
                } catch (_: IOException) {
                    null
                } catch (_: SecurityException) {
                    null
                }

                if (bytes == null) {
                    uiState = PublicarUiState.Error("No se pudo leer una de las fotos. Revisa la selección e inténtalo de nuevo.")
                    return@launch
                }

                when (val resultadoImagen = repositorio.subirImagen(idProducto, bytes, nombreArchivo, mime)) {
                    is ResultadoApi.Exito -> imagenesSubidas = imagenesSubidas + valorUri
                    is ResultadoApi.Error -> {
                        uiState = PublicarUiState.Error(
                            "Se guardaron ${imagenesSubidas.size} de ${imagenesUri.size} fotos. Puedes reintentar para completar la galería. ${resultadoImagen.mensaje}"
                        )
                        return@launch
                    }
                }
            }

            val cantidadFotos = imagenesSubidas.size
            limpiarFormulario()
            uiState = PublicarUiState.Success("Publicación lista con $cantidadFotos ${if (cantidadFotos == 1) "foto" else "fotos"}.")
        }
    }

    fun cancelar() {
        limpiarFormulario()
        erroresCampo = emptyMap()
        uiState = PublicarUiState.Idle
    }

    private fun limpiarFormulario() {
        nombre = ""
        descripcion = ""
        precio = ""
        stock = ""
        categoria = ""
        estado = "DISPONIBLE"
        imagenesUri = emptyList()
        imagenesSubidas = emptySet()
        progresoSubida = 0
        idProductoPendiente = null
    }
}
