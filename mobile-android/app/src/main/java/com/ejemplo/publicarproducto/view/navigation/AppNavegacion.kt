package com.ejemplo.publicarproducto.view.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.RepeatMode
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.background
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.compose.ui.platform.LocalContext
import com.ejemplo.publicarproducto.model.UsuarioRolResponse
import com.ejemplo.publicarproducto.R
import com.ejemplo.publicarproducto.model.di.ProveedorDatos
import com.ejemplo.publicarproducto.view.AdministrarRolesScreen
import com.ejemplo.publicarproducto.view.AuditoriaScreen
import com.ejemplo.publicarproducto.view.BandejaNotificacionesScreen
import com.ejemplo.publicarproducto.view.BuscarProductosScreen
import com.ejemplo.publicarproducto.view.CarritoScreen
import com.ejemplo.publicarproducto.view.ChatbotScreen
import com.ejemplo.publicarproducto.view.ConfirmarCompraScreen
import com.ejemplo.publicarproducto.view.CoordinacionesScreen
import com.ejemplo.publicarproducto.view.ConsultasScreen
import com.ejemplo.publicarproducto.view.DetallePedidoScreen
import com.ejemplo.publicarproducto.view.DetalleProductoScreen
import com.ejemplo.publicarproducto.view.EditarProductoScreen
import com.ejemplo.publicarproducto.view.MetricasVentasScreen
import com.ejemplo.publicarproducto.view.MisPedidosScreen
import com.ejemplo.publicarproducto.view.MisProductosScreen
import com.ejemplo.publicarproducto.view.PerfilScreen
import com.ejemplo.publicarproducto.view.PedidosRecibidosScreen
import com.ejemplo.publicarproducto.view.PublicarProductoScreen
import com.ejemplo.publicarproducto.view.UmbralesStockScreen
import com.ejemplo.publicarproducto.viewmodel.AvisosConversacionViewModel
import com.ejemplo.publicarproducto.viewmodel.SesionViewModel
import com.ejemplo.publicarproducto.view.theme.RojoPulgaTec
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive

/**
 * Navegación principal de la aplicación (usuario con sesión iniciada).
 *
 * Concentra la barra superior, la barra inferior, el FAB de publicación y el
 * despacho de pantallas. Solo dibuja y navega: el estado y los datos llegan
 * desde los ViewModels ([SesionViewModel] y [AvisosConversacionViewModel]).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppNavegacion(
    usuario: UsuarioRolResponse,
    sesionViewModel: SesionViewModel,
    avisosConversacionViewModel: AvisosConversacionViewModel,
    onCerrarSesion: () -> Unit = {},
    abrirNotificaciones: Boolean = false,
    avisoSistema: android.content.Intent? = null,
    onNotificacionesAbiertas: () -> Unit = {},
    onOnboardingCompletado: () -> Unit = {}
) {
    val estado = rememberEstadoNavegacion(usuario.id to usuario.rol)
    val estadosPantalla = rememberSaveableStateHolder()
    LaunchedEffect(abrirNotificaciones, avisoSistema) {
        if (abrirNotificaciones) {
            estado.abrirDestino(IndicesNavegacion.NOTIFICACIONES)
            if (avisoSistema?.getLongExtra("usuario_aviso", 0L) == usuario.id) {
                val id = avisoSistema.getLongExtra("destino_aviso", 0L)
                when (avisoSistema.getStringExtra("tipo_aviso")) {
                    "NUEVA_COMPRA" -> estado.abrirDestino(IndicesNavegacion.VENTAS)
                    "NUEVO_ENCUENTRO" -> if (id > 0) {
                        estado.abrirDestino(IndicesNavegacion.COORDINACION)
                        estado.abrirChatVentaPedido(id)
                    }
                    "NUEVO_MENSAJE" -> if (id > 0) {
                        estado.abrirDestino(IndicesNavegacion.CONSULTAS)
                        estado.abrirConversacion(id)
                    }
                    "STOCK_BAJO" -> if (id > 0) estado.abrirProducto(id)
                    else -> if (id > 0) estado.abrirPedido(id)
                }
            }
            onNotificacionesAbiertas()
        }
    }
    BackHandler(enabled = estado.puedeVolver) {
        estado.volverAtras()
    }

    val pestanasPermitidas = remember(usuario.id, usuario.rol) { pestanasPermitidas(usuario) }
    val tecladoAbierto = WindowInsets.ime.getBottom(LocalDensity.current) > 0
    val puedePublicar = usuario.permisos.contains("GESTIONAR_PRODUCTOS")
    // La cuenta VENDEDOR también conserva el permiso COMPRAR. El asistente
    // acompaña ambos usos de la cuenta y queda disponible en todas las pestañas.
    val puedeComprar = usuario.permisos.contains("COMPRAR")
    val puedeUsarAsistente = puedeComprar || puedePublicar
    val avisoMensaje = avisosConversacionViewModel.avisoMensaje
    val contexto = LocalContext.current
    var mostrarAccesos by remember(usuario.id) {
        mutableStateOf(
            !contexto.getSharedPreferences("pulgatec_onboarding", android.content.Context.MODE_PRIVATE)
                .getBoolean("completado_${usuario.id}", false)
        )
    }
    fun cerrarOnboarding() {
        contexto.getSharedPreferences("pulgatec_onboarding", android.content.Context.MODE_PRIVATE)
            .edit().putBoolean("completado_${usuario.id}", true).apply()
        mostrarAccesos = false
        onOnboardingCompletado()
    }

    // HU39 - Avisa en la navegación cuando llega un mensaje de otro participante.
    //
    // R1/R3 - El sondeo de `GET /api/conversaciones` tiene UN solo responsable
    // y solo corre EN PRIMER PLANO:
    // - con la pestaña Consultas activa, sondea el ViewModel de la pantalla
    //   (que además refresca la conversación abierta);
    // - en el resto de pestañas, sondea este ViewModel de avisos;
    // - con la aplicación en segundo plano, no sondea nadie (no hay peticiones
    //   HTTP en background).
    //
    // Aquí solo se decide a quién le toca; el trabajo se cancela al salir de
    // la sesión autenticada.
    //
    // R1/M1 - "Consultas activa" NO es solo "pestaña Consultas": cuando se
    // abre una subpantalla sobre ella (detalle de producto, edición,
    // publicación…), la pantalla de Consultas sale de la composición y su
    // sondeo se detiene. Si el arbitraje no lo tuviera en cuenta, en ese
    // momento no sondearía nadie y el aviso de la barra superior se quedaría
    // congelado hasta volver a la pestaña.
    //
    // La condición vive en `consultasSonResponsable(estado)`, una función pura
    // verificada en la JVM sobre el estado real de navegación.
    val consultasActiva = consultasSonResponsable(estado)

    // R1 - Estado de primer plano de la aplicación.
    //
    // Se observa el ciclo de vida del `Activity` (el `LifecycleOwner` local
    // de Compose). `ON_START` significa "la app es visible"; `ON_STOP`,
    // "la app está en segundo plano". Mientras esté en segundo plano, el
    // sondeo se cancela: así no se hacen peticiones HTTP cada 15 s con la
    // aplicación oculta.
    val ownerCicloVida = LocalLifecycleOwner.current

    // Mantiene los avisos nativos al día mientras PulgaTec está visible.
    // Al pasar a segundo plano se cancela y queda el worker periódico, que
    // respeta las restricciones de batería de Android.
    LaunchedEffect(usuario.id, ownerCicloVida.lifecycle) {
        ownerCicloVida.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (isActive) {
                try {
                    ProveedorDatos.actual.notificaciones.refrescar(
                        usuarioId = usuario.id,
                        tipo = null,
                        estado = null,
                        desde = null,
                        hasta = null,
                        pagina = 0
                    )
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    // No bloquear la navegación si el servidor no responde.
                }
                delay(INTERVALO_AVISOS_PRIMER_PLANO_MS)
            }
        }
    }

    // R1 - El coordinador aplica la regla de arbitraje.
    //
    // El estado de "Consultas visible" y la identidad del usuario se consultan
    // EN EL MOMENTO de decidir (no se guarda una copia): al volver al primer
    // plano se decide con lo que haya en ese instante, sin depender de que
    // Compose llegue a recomponer.
    val coordinador = remember(avisosConversacionViewModel, estado) {
        CoordinadorSondeoAvisos(
            usuarioActivoAhora = { sesionViewModel.usuario?.id },
            consultasActivasAhora = { consultasSonResponsable(estado) },
            alIniciarSondeo = { usuarioId -> avisosConversacionViewModel.iniciar(usuarioId) },
            alPausarSondeo = { avisosConversacionViewModel.pausar() }
        )
    }

    // R1 - El observador notifica el cambio de primer plano DE FORMA
    // SÍNCRONA, dentro del callback del ciclo de vida: Compose no garantiza
    // recomponer después de `ON_STOP`, así que la cancelación del sondeo no
    // puede depender de una recomposición.
    val primerPlano = remember(ownerCicloVida.lifecycle, coordinador) {
        ObservadorPrimerPlano(ownerCicloVida.lifecycle) { enPrimerPlano ->
            coordinador.onCambioPrimerPlano(enPrimerPlano)
        }
    }
    DisposableEffect(primerPlano) {
        primerPlano.iniciar()
        onDispose { primerPlano.detener() }
    }

    // El contexto de navegación (identidad del usuario y pantalla visible) se
    // propaga al coordinador, que vuelve a aplicar la regla de arbitraje.
    LaunchedEffect(usuario.id, consultasActiva, coordinador) {
        coordinador.reevaluar()
    }
    // La limpieza total se hace al SALIR de la sesión autenticada (cierre de
    // sesión o destrucción de la Activity), no al cambiar de usuario: así el
    // cambio de cuenta lo gestiona `iniciar()` (que reinicia la memoria de
    // mensajes vistos) sin depender del orden en que Compose aplique los
    // cambios.
    //
    // R1/M2 - En una recreación de la Activity (rotación) la sesión sigue
    // abierta: ahí solo se pausa el sondeo y se conserva la memoria de los
    // mensajes vistos, para no perder el aviso de la barra superior ni los
    // mensajes que lleguen durante la recreación.
    DisposableEffect(Unit) {
        onDispose {
            when (accionAlSalirDeLaComposicion(usuarioActivo = sesionViewModel.usuario != null)) {
                AccionAlSalir.PAUSAR -> avisosConversacionViewModel.pausar()
                AccionAlSalir.DETENER -> avisosConversacionViewModel.detener()
            }
        }
    }

    Scaffold(
        bottomBar = {
            // en sub-pantallas (detalle, editar, publicar, confirmar) se oculta
            if (estado.enPantallaPrincipal && estado.pestana != IndicesNavegacion.CHATBOT && !tecladoAbierto) {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    contentColor = MaterialTheme.colorScheme.onSurface
                ) {
                    pestanasPermitidas.forEach { item ->
                        val seleccionado = estado.pestana == item.indice ||
                            (estado.pestana == IndicesNavegacion.COORDINACION && item.indice == IndicesNavegacion.PERFIL)
                        val escalaIcono by animateFloatAsState(
                            targetValue = if (seleccionado) 1.12f else 1f,
                            animationSpec = spring(dampingRatio = 0.62f, stiffness = 520f),
                            label = "icono de navegación"
                        )
                        NavigationBarItem(
                            selected = seleccionado,
                            colors = androidx.compose.material3.NavigationBarItemDefaults.colors(
                                selectedIconColor = com.ejemplo.publicarproducto.view.theme.AzulNocheTecsup,
                                selectedTextColor = com.ejemplo.publicarproducto.view.theme.AzulNocheTecsup,
                                indicatorColor = com.ejemplo.publicarproducto.view.theme.FondoTurquesaSuave,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                            onClick = {
                                // HU39 - al entrar a Consultas se consume el
                                // aviso de mensaje nuevo (como antes).
                                if (item.indice == IndicesNavegacion.CONSULTAS) {
                                    estado.limpiarConversacion()
                                    avisosConversacionViewModel.limpiarAviso()
                                }
                                estado.irA(item.indice)
                            },
                            icon = {
                                // HU39 - punto de aviso cuando llegó un mensaje.
                                if (item.indice == IndicesNavegacion.CONSULTAS && avisoMensaje != null) {
                                    BadgedBox(badge = { Badge { Text("!") } }) {
                                        Icon(
                                            imageVector = if (seleccionado) item.iconoActivo else item.icono,
                                            contentDescription = item.etiqueta,
                                            modifier = Modifier.graphicsLayer {
                                                scaleX = escalaIcono
                                                scaleY = escalaIcono
                                            }
                                        )
                                    }
                                } else {
                                    Icon(
                                        imageVector = if (seleccionado) item.iconoActivo else item.icono,
                                        contentDescription = item.etiqueta,
                                        modifier = Modifier.graphicsLayer {
                                            scaleX = escalaIcono
                                            scaleY = escalaIcono
                                        }
                                    )
                                }
                            },
                            label = { Text(item.etiqueta) },
                            alwaysShowLabel = true
                        )
                    }
                }
            }
        },
        floatingActionButton = {
            if (estado.enPantallaPrincipal && !tecladoAbierto && estado.pestana != IndicesNavegacion.CHATBOT) {
                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (puedePublicar && estado.pestana in setOf(IndicesNavegacion.INICIO, IndicesNavegacion.PRODUCTOS)) {
                        ExtendedFloatingActionButton(
                            onClick = { estado.abrirPublicacion() },
                            icon = { Icon(Icons.Default.Add, contentDescription = null) },
                            text = { Text("Publicar") },
                            containerColor = com.ejemplo.publicarproducto.view.theme.TurquesaTecsup,
                            contentColor = com.ejemplo.publicarproducto.view.theme.GrafitoPulgaTec
                        )
                    }
                    val consultaAbierta = estado.pestana == IndicesNavegacion.CONSULTAS &&
                        (estado.conversacionActivaId != null || estado.conversacionPendienteId != null)
                    if (puedeUsarAsistente && !consultaAbierta) {
                        PulgaAsistenteFab(onClick = { estado.abrirDestino(IndicesNavegacion.CHATBOT) })
                    }
                }
            }
        }
    ) { padding ->
        AnimatedContent(
            targetState = estado.destinoActual,
            contentKey = { it.clave },
            modifier = Modifier.fillMaxSize(),
            transitionSpec = {
                (fadeIn(tween(170)) + scaleIn(initialScale = 0.99f, animationSpec = tween(200))) togetherWith
                    (fadeOut(tween(120)) + scaleOut(targetScale = 1.005f, animationSpec = tween(160)))
            },
            label = "cambio suave de pantalla"
        ) { destino ->
        estadosPantalla.SaveableStateProvider(destino.clave) {
        val detalleId = destino.productoId
        val edicionId = destino.edicionId

        when {
            // HU 07 - pantalla dedicada de detalle
            detalleId != null -> {
                DetalleProductoScreen(
                    productoId = detalleId,
                    puedeComprar = puedeComprar,
                    usuarioId = usuario.id,
                    onVolver = { estado.cerrarProducto() },
                    onIrACarrito = {
                        estado.abrirDestino(IndicesNavegacion.CARRITO)
                    },
                    modifier = Modifier.padding(padding)
                )
            }

            // HU 03/04 - edición con el producto ya cargado
            edicionId != null -> {
                EditarProductoScreen(
                    productoId = edicionId,
                    onVolver = { estado.cerrarEdicion() },
                    modifier = Modifier.padding(padding)
                )
            }

            // HU 01/02 - publicar como sub-pantalla
            destino.publicando -> {
                PublicarProductoScreen(
                    onVolver = { estado.cerrarPublicacion() },
                    modifier = Modifier.padding(padding)
                )
            }

            // HU 15 - confirmar la compra como sub-pantalla del carrito
            destino.confirmandoCompra -> {
                ConfirmarCompraScreen(
                    onVolver = { estado.cerrarConfirmacionCompra() },
                    onAbrirCoordinacion = { id -> estado.abrirPedido(id, abrirChat = true) },
                    modifier = Modifier.padding(padding)
                )
            }

            // HU 50 - detalle del pedido propio (productos, precios y total)
            destino.pedidoId != null -> {
                DetallePedidoScreen(
                    idPedido = destino.pedidoId!!,
                    onVolver = { estado.cerrarPedido() },
                    modifier = Modifier.padding(padding),
                    abrirChatCoordinacion = destino.abrirChatCoordinacion,
                    onChatCoordinacionAbierto = estado::consumirAperturaChatCoordinacion
                )
            }

            else -> when (indicePantallaPrincipalSeguro(destino.pestana)) {
                IndicesNavegacion.CONSULTAS -> key(usuario.id, sesionViewModel.token()) {
                    ConsultasScreen(
                        esVendedor = usuario.rol == "VENDEDOR",
                        usuarioId = usuario.id,
                        conversacionInicial = destino.conversacionPendienteId ?: destino.conversacionActivaId,
                        onConversacionActivaCambiada = estado::abrirConversacionActiva,
                        modifier = Modifier.padding(padding),
                        onVerProducto = { estado.abrirProducto(it) }
                    )
                }

                // HU 53/54 - bandeja unificada con filtros y lectura de avisos
                IndicesNavegacion.NOTIFICACIONES -> BandejaNotificacionesScreen(
                    onVerPedido = { id -> estado.abrirPedido(id) },
                    onVerCoordinacion = { id ->
                        estado.abrirDestino(IndicesNavegacion.COORDINACION)
                        estado.abrirChatVentaPedido(id)
                    },
                    onVerVentas = { estado.abrirDestino(IndicesNavegacion.VENTAS) },
                    onVerConversacion = { id ->
                        estado.abrirDestino(IndicesNavegacion.CONSULTAS)
                        estado.abrirConversacion(id)
                    },
                    // HU 58 - El aviso de stock bajo abre la publicación.
                    onVerPublicacion = { id ->
                        estado.abrirProducto(id)
                    },
                    modifier = Modifier.padding(padding)
                )

                // HU 06/07/08/09 - Inicio: catálogo con búsqueda y orden
                IndicesNavegacion.INICIO -> BuscarProductosScreen(
                    modifier = Modifier.padding(padding),
                    usuarioId = usuario.id,
                    puedeGuardarFavoritos = puedeComprar,
                    onSeleccionarProducto = { id -> estado.abrirProducto(id) },
                    onAbrirNotificaciones = { estado.abrirDestino(IndicesNavegacion.NOTIFICACIONES) },
                    onAbrirPerfil = { estado.abrirDestino(IndicesNavegacion.PERFIL) }
                )

                // HU 05 + HU 19 - gestión del vendedor
                IndicesNavegacion.PRODUCTOS -> MisProductosScreen(
                    modifier = Modifier.padding(padding),
                    onEditarProducto = { id ->
                        estado.abrirEdicion(id)
                    },
                    onVerDetalle = { id ->
                        estado.abrirProducto(id)
                    }
                )

                // HU 11/12/13 - carrito -> HU 15 confirmar
                IndicesNavegacion.CARRITO -> CarritoScreen(
                    modifier = Modifier.padding(padding),
                    onConfirmarCompra = { estado.abrirConfirmacionCompra() }
                )

                // HU 16/17 - chatbot -> detalle del producto sugerido
                IndicesNavegacion.CHATBOT -> if (puedeUsarAsistente) {
                    ChatbotScreen(
                        onSeleccionarProducto = { id -> estado.abrirProducto(id) },
                        onVolver = { estado.volverAtras() },
                        modifier = Modifier.padding(padding)
                    )
                } else {
                    BuscarProductosScreen(
                        modifier = Modifier.padding(padding),
                        usuarioId = usuario.id,
                        puedeGuardarFavoritos = puedeComprar,
                        onSeleccionarProducto = { id -> estado.abrirProducto(id) },
                    onAbrirNotificaciones = { estado.abrirDestino(IndicesNavegacion.NOTIFICACIONES) },
                    onAbrirPerfil = { estado.abrirDestino(IndicesNavegacion.PERFIL) }
                    )
                }

                // HU 23 - Pantalla exclusiva de administración.
                IndicesNavegacion.ROLES -> AdministrarRolesScreen(
                    onRolActualizado = { sesionViewModel.actualizar() },
                    modifier = Modifier.padding(padding)
                )

                // HU24 - Historial exclusivo para el rol administrativo.
                IndicesNavegacion.AUDITORIA -> AuditoriaScreen(modifier = Modifier.padding(padding))

                // HU 27 - Mi perfil y accesos de cuenta / zona del vendedor.
                IndicesNavegacion.PERFIL -> PerfilScreen(
                    onNavegarA = { estado.abrirDestino(it) },
                    onCerrarSesion = onCerrarSesion,
                    onAbrirGuia = { mostrarAccesos = true },
                    onPublicar = { estado.abrirPublicacion() },
                    onVendedorActivado = sesionViewModel::recargarYValidar,
                    modifier = Modifier.padding(padding)
                )

                // HU 46 - pedidos propios y detalle con edición de reseñas.
                IndicesNavegacion.PEDIDOS -> MisPedidosScreen(
                    onVolver = { if (!estado.volverAtras()) estado.irA(IndicesNavegacion.INICIO) },
                    onVerDetalle = { id -> estado.abrirPedido(id) },
                    onAbrirNotificaciones = { estado.abrirDestino(IndicesNavegacion.NOTIFICACIONES) },
                    modifier = Modifier.padding(padding)
                )

                // HU 48 - pedidos recibidos con solo los productos del vendedor.
                IndicesNavegacion.VENTAS -> PedidosRecibidosScreen(
                    modifier = Modifier.padding(padding),
                    pedidoAChat = estado.pedidoVentaChatPendienteId,
                    onChatAbierto = estado::consumirChatVentaPedido
                )

                // Coordinación es una bandeja propia, separada del historial y de ventas.
                IndicesNavegacion.COORDINACION -> CoordinacionesScreen(
                    pedidoInicial = estado.pedidoVentaChatPendienteId,
                    consumirPedidoInicial = estado::consumirChatVentaPedido,
                    usuarioId = usuario.id,
                    modifier = Modifier.padding(padding)
                )

                // HU 57 - métricas de ventas del vendedor.
                IndicesNavegacion.METRICAS -> MetricasVentasScreen(modifier = Modifier.padding(padding))

                // HU 58 - umbrales de stock y avisos de stock bajo.
                IndicesNavegacion.UMBRALES -> UmbralesStockScreen(
                    modifier = Modifier.padding(padding),
                    onEditarPublicacion = { id -> estado.abrirEdicion(id) },
                    onVerPublicacion = { id -> estado.abrirProducto(id) }
                )

                // R10 - Fallback seguro: un índice desconocido vuelve a Inicio
                // en vez de mostrar una pantalla incorrecta.
                else -> BuscarProductosScreen(
                    modifier = Modifier.padding(padding),
                    usuarioId = usuario.id,
                    puedeGuardarFavoritos = puedeComprar,
                    onSeleccionarProducto = { id -> estado.abrirProducto(id) },
                    onAbrirNotificaciones = { estado.abrirDestino(IndicesNavegacion.NOTIFICACIONES) },
                    onAbrirPerfil = { estado.abrirDestino(IndicesNavegacion.PERFIL) }
                )
            }
        }
        }
        }
    }
    if (mostrarAccesos) {
        ModalBottomSheet(onDismissRequest = { cerrarOnboarding() }) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp)) {
                Text("Explora PulgaTec", style = MaterialTheme.typography.headlineSmall)
                Text("Desliza las tarjetas para conocer las secciones y acceder a ellas.",
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(top = 6.dp, bottom = 14.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(pestanasPermitidas) { item ->
                        Card(
                            onClick = {
                                estado.abrirDestino(item.indice)
                                cerrarOnboarding()
                            },
                            modifier = Modifier.width(190.dp).height(132.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondary)
                        ) {
                            Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.SpaceBetween) {
                                Icon(item.icono, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
                                Text(item.etiqueta, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSecondary)
                            }
                        }
                    }
                }
                Text("Guía rápida", style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(top = 20.dp, bottom = 8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(listOf(
                        "Compra" to "Explora productos, guarda favoritos y confirma tu carrito.",
                        "Vende" to "Publica artículos y gestiona pedidos desde tus secciones.",
                        "Conversa" to "Coordina consultas y entregas desde mensajes."
                    )) { (titulo, detalle) ->
                        Card(
                            modifier = Modifier.width(250.dp).height(108.dp),
                            shape = MaterialTheme.shapes.medium,
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
                        ) {
                            Column(Modifier.padding(16.dp)) {
                                Text(titulo, style = MaterialTheme.typography.titleSmall)
                                Text(detalle, style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.padding(top = 6.dp))
                            }
                        }
                    }
                }
                OutlinedButton(onClick = { cerrarOnboarding() }, modifier = Modifier.fillMaxWidth().padding(top = 16.dp, bottom = 20.dp)) {
                    Text("Listo")
                }
            }
        }
    }
}

private const val INTERVALO_AVISOS_PRIMER_PLANO_MS = 60_000L

@Composable
private fun PulgaAsistenteFab(onClick: () -> Unit) {
    val movimiento = rememberInfiniteTransition(label = "salto-pulga")
    val fase by movimiento.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1700),
            repeatMode = RepeatMode.Restart
        ),
        label = "rebote-pulga"
    )
    val salto = when {
        fase < 0.12f -> -(fase / 0.12f) * 5f
        fase < 0.27f -> -5f * (1f - (fase - 0.12f) / 0.15f)
        else -> 0f
    }

    FloatingActionButton(
        onClick = onClick,
        containerColor = com.ejemplo.publicarproducto.view.theme.TurquesaTecsup,
        contentColor = com.ejemplo.publicarproducto.view.theme.GrafitoPulgaTec
    ) {
        Image(
            painter = painterResource(R.drawable.ic_asistente_pulga),
            contentDescription = "Pulga, asistente de PulgaTec",
            modifier = Modifier.size(38.dp).graphicsLayer {
                translationY = salto.dp.toPx()
                rotationZ = salto * 0.3f
                val escala = 1f + (-salto / 5f).coerceIn(0f, 1f) * 0.025f
                scaleX = escala
                scaleY = 1f - (escala - 1f) * 0.45f
            }
        )
    }
}
