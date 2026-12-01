package com.ejemplo.publicarproducto.view.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home as HomeFilled
import androidx.compose.material.icons.filled.ShoppingCart as CartFilled
import androidx.compose.material.icons.filled.Forum as ForumFilled
import androidx.compose.material.icons.filled.History as HistoryFilled
import androidx.compose.material.icons.filled.GridView as GridFilled
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.ui.graphics.vector.ImageVector
import com.ejemplo.publicarproducto.model.UsuarioRolResponse

/**
 * Índices de navegación de la aplicación.
 *
 * La numeración es estable y forma parte del contrato de navegación: las
 * subpantallas (detalle, edición, publicar, confirmar compra y detalle de
 * pedido) se controlan aparte, en [EstadoNavegacion].
 */
object IndicesNavegacion {
    const val INICIO = 0
    const val PRODUCTOS = 1
    const val CARRITO = 2
    const val CHATBOT = 3
    // 4–6 quedan reservados para que estados guardados de versiones
    // anteriores no alteren los índices públicos de navegación.
    const val PERFIL = 7
    const val CONSULTAS = 8
    const val PEDIDOS = 9
    const val VENTAS = 10
    const val NOTIFICACIONES = 11
    const val METRICAS = 12
    const val UMBRALES = 13
    const val COORDINACION = 14

    /**
     * R10 - Todos los destinos válidos de la aplicación.
     *
     * Incluye las pestañas de la barra inferior y las pantallas que se
     * abren desde la barra superior (Consultas y Notificaciones).
     */
    val TODOS: Set<Int> = setOf(
        INICIO, PRODUCTOS, CARRITO, CHATBOT, PERFIL,
        CONSULTAS, PEDIDOS, VENTAS, NOTIFICACIONES, METRICAS, UMBRALES, COORDINACION
    )
}

/**
 * R10 - Índice seguro de la pantalla principal. Un índice desconocido,
 * incluido el antiguo acceso retirado de planes, vuelve a Inicio.
 */
fun indicePantallaPrincipalSeguro(indice: Int): Int =
    if (indice in IndicesNavegacion.TODOS) indice else IndicesNavegacion.INICIO

/** Pestañas de la barra inferior: ícono Material y etiqueta corta. */
data class Pestana(
    val indice: Int,
    val etiqueta: String,
    val icono: ImageVector,
    val iconoActivo: ImageVector = icono
)

/**
 * Catálogo de pestañas; la visibilidad se decide según permisos y rol.
 *
 * Rediseño de navegación: la barra inferior queda con pocas entradas para
 * que ninguna etiqueta se parta a mitad de palabra. El chatbot es un FAB
 * flotante; Ventas, Métricas y Umbrales se abren desde "Mi perfil".
 */
val PESTANAS = listOf(
    Pestana(IndicesNavegacion.INICIO, "Inicio", Icons.Outlined.Home, Icons.Filled.HomeFilled),
    Pestana(IndicesNavegacion.CARRITO, "Carrito", Icons.Outlined.ShoppingCart, Icons.Filled.CartFilled),
    Pestana(IndicesNavegacion.CONSULTAS, "Consultas", Icons.Outlined.ChatBubbleOutline, Icons.Filled.ForumFilled),
    Pestana(IndicesNavegacion.PEDIDOS, "Pedidos", Icons.Outlined.History, Icons.Filled.HistoryFilled),
    Pestana(IndicesNavegacion.PERFIL, "Más", Icons.Outlined.GridView, Icons.Filled.GridFilled)
)

/**
 * HU 23 - Pestañas visibles para el usuario indicado.
 *
 * Regla de negocio de presentación, sin acceso a datos: la decide el rol y
 * los permisos que entrega el backend en la sesión validada.
 */
fun pestanasPermitidas(usuario: UsuarioRolResponse?): List<Pestana> {
    if (usuario?.rol == "ADMINISTRADOR" || usuario?.rol == "ADMIN") {
        return PESTANAS.filter { it.indice == IndicesNavegacion.INICIO }
    }
    val puedeComprar = usuario?.permisos?.contains("COMPRAR") == true
    return PESTANAS.filter { pestana ->
        when (pestana.indice) {
            IndicesNavegacion.CARRITO -> puedeComprar
            IndicesNavegacion.CONSULTAS -> usuario?.rol == "CLIENTE" || usuario?.rol == "VENDEDOR"
            IndicesNavegacion.PERFIL -> usuario != null
            IndicesNavegacion.PEDIDOS -> puedeComprar
            else -> true
        }
    }
}
