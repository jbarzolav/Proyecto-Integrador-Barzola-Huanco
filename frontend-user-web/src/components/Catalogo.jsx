import { useEffect, useRef, useState } from 'react'
import { Link } from 'react-router-dom'
import {
    agregarFavorito,
    buscarProductosPorNombre,
    obtenerFavoritos,
    obtenerCatalogo,
    obtenerRecomendaciones,
    quitarFavorito,
    obtenerResumenCalificacionesVendedor,
    urlImagen
} from '../api/productos.js'
import { tienePermiso, useSesion } from '../api/sesion.js'

const CLASES_ESTADO = {
    DISPONIBLE: 'badge-disponible',
    AGOTADO: 'badge-agotado',
    INACTIVO: 'badge-inactivo',
    RETIRADO: 'badge-retirado',
}
const PRODUCTOS_POR_PAGINA = 12

// HU 07 + HU 08 + HU 20 - Tarjeta única del catálogo: la usan tanto los
// resultados de búsqueda como las recomendaciones (mismos estilos y la
// misma navegación hacia /producto/:id, sin duplicar componentes).
export function tarjetaProducto(producto, { puedeGuardar, esFavorito, guardando, alGuardar, alQuitar }) {
    const imagen = urlImagen(producto.imagenUrl)
    const agotado = producto.stock === 0

    return (
        <article key={producto.id} className="catalogo-tarjeta">
            <Link to={`/producto/${producto.id}`} className="catalogo-tarjeta-enlace">
                {imagen ? (
                    <div className="catalogo-imagen-marco">
                        <img className="catalogo-imagen" src={imagen} alt={producto.nombre} />
                    </div>
                ) : (
                    <div className="catalogo-imagen-vacia">Sin imagen</div>
                )}
                <div className="catalogo-datos">
                    <div className="catalogo-insignias">
                        {agotado && producto.estado === 'DISPONIBLE' ? (
                            <span className="badge badge-agotado">Agotado</span>
                        ) : (
                            <span className={`badge ${CLASES_ESTADO[producto.estado] || ''}`}>
                                {producto.estado}
                            </span>
                        )}
                    </div>
                    <h3>{producto.nombre}</h3>
                    <p className="catalogo-precio">S/ {Number(producto.precio).toFixed(2)}</p>
                    <p className="catalogo-vendedor">Vendido por {producto.vendedorNombre || 'un vendedor de PulgaTec'}</p>
                </div>
            </Link>
            {puedeGuardar && (
                <button
                    type="button"
                    className="catalogo-favorito"
                    onClick={() => (esFavorito ? alQuitar : alGuardar)(producto)}
                    disabled={guardando}
                    aria-pressed={esFavorito}
                    aria-label={esFavorito
                        ? `Quitar ${producto.nombre} de favoritos`
                        : `Guardar ${producto.nombre} en favoritos`}
                    title={esFavorito ? 'Quitar de favoritos' : 'Guardar en favoritos'}
                >
                    <svg viewBox="0 0 24 24" aria-hidden="true" focusable="false">
                        <path d="M20.84 4.61a5.5 5.5 0 0 0-7.78 0L12 5.67l-1.06-1.06a5.5 5.5 0 0 0-7.78 7.78l1.06 1.06L12 21.23l7.78-7.78 1.06-1.06a5.5 5.5 0 0 0 0-7.78Z"
                            fill={esFavorito ? 'currentColor' : 'none'}
                            stroke="currentColor"
                            strokeWidth="1.8"
                            strokeLinecap="round"
                            strokeLinejoin="round" />
                    </svg>
                </button>
            )}
            {!puedeGuardar && alQuitar && (
                <button
                    type="button"
                    className="catalogo-favorito"
                    onClick={() => alQuitar(producto)}
                    disabled={guardando}
                    aria-pressed="true"
                    aria-label={`Quitar ${producto.nombre} de favoritos`}
                    title={guardando ? 'Quitando de favoritos…' : 'Quitar de favoritos'}
                >
                    <svg viewBox="0 0 24 24" aria-hidden="true" focusable="false">
                        <path d="M20.84 4.61a5.5 5.5 0 0 0-7.78 0L12 5.67l-1.06-1.06a5.5 5.5 0 0 0-7.78 7.78l1.06 1.06L12 21.23l7.78-7.78 1.06-1.06a5.5 5.5 0 0 0 0-7.78Z"
                            fill="currentColor"
                            stroke="currentColor"
                            strokeWidth="1.8"
                            strokeLinecap="round"
                            strokeLinejoin="round" />
                    </svg>
                </button>
            )}
        </article>
    )
}

// HU 07 + HU 08 - Catálogo público con tarjetas clickeables hacia el detalle.
function categoriaProducto(producto) {
    return producto.categoria?.trim() || ''
}

// Rediseño UI/UX: recibe la búsqueda (HU 06) y el orden (HU 09) desde Inicio
// y muestra el estado real de disponibilidad.
export default function Catalogo({ nombre = '', sort = '', actualizar, categoria = '', vendedor = '', alCargarCategorias, alCargarVendedores }) {
    const sesion = useSesion()
    const puedeGuardar = tienePermiso(sesion, 'COMPRAR')
    const [productos, setProductos] = useState([])
    const [cargando, setCargando] = useState(true)
    const [error, setError] = useState('')
    const [mensaje, setMensaje] = useState('')
    const [pagina, setPagina] = useState(0)

    // HU 20 - recomendaciones asociadas a la búsqueda, preservadas al paginar.
    const [recomendaciones, setRecomendaciones] = useState([])
    const [cargandoRecomendaciones, setCargandoRecomendaciones] = useState(false)
    const [errorRecomendaciones, setErrorRecomendaciones] = useState('')

    // HU 31 - la lista guardada se carga para conservar el estado del favorito al volver.
    const [favoritos, setFavoritos] = useState([])
    const [cargandoFavoritos, setCargandoFavoritos] = useState(false)
    const [errorFavoritos, setErrorFavoritos] = useState('')
    const [idGuardandoFavorito, setIdGuardandoFavorito] = useState(null)
    const [avisoFavorito, setAvisoFavorito] = useState('')
    const [mostrarFavoritos, setMostrarFavoritos] = useState(false)
    const ultimoTermino = useRef('')
    const solicitudCatalogo = useRef(0)
    const nombresVendedorCache = useRef(new Map())

    async function incluirNombresVendedor(lista) {
        const ids = [...new Set(lista
            .filter(producto => sesion?.id == null || String(producto.vendedorId) !== String(sesion.id))
            .map(producto => producto.vendedorId)
            .filter(id => id != null))]
        const faltantes = ids.filter(id => !nombresVendedorCache.current.has(String(id)))
        const nuevosNombres = await Promise.all(faltantes.map(async id => {
            try {
                const resumen = await obtenerResumenCalificacionesVendedor(id)
                return [String(id), resumen.nombreComercial?.trim() || resumen.nombre?.trim() || 'Vendedor de PulgaTec']
            } catch {
                return [String(id), 'Vendedor de PulgaTec']
            }
        }))
        for (const [id, nombre] of nuevosNombres) nombresVendedorCache.current.set(id, nombre)
        const vendedores = ids.map(id => ({ id, nombre: nombresVendedorCache.current.get(String(id)) }))
            .sort((a, b) => a.nombre.localeCompare(b.nombre, 'es'))
        alCargarVendedores?.(vendedores)
        return lista.map(producto => ({ ...producto, vendedorNombre: nombresVendedorCache.current.get(String(producto.vendedorId)) || 'Vendedor de PulgaTec' }))
    }

    useEffect(() => {
        if (!puedeGuardar) {
            setFavoritos([])
            setMostrarFavoritos(false)
            return
        }
        async function cargarFavoritos() {
            setCargandoFavoritos(true)
            setErrorFavoritos('')
            try {
                setFavoritos(await obtenerFavoritos())
            } catch {
                setErrorFavoritos('No se pudieron cargar tus favoritos.')
            } finally {
                setCargandoFavoritos(false)
            }
        }
        cargarFavoritos()
    }, [puedeGuardar, sesion?.token])

    async function cambiarFavorito(producto, quitar) {
        if (!producto?.id || idGuardandoFavorito != null) return
        setIdGuardandoFavorito(producto.id)
        setAvisoFavorito('')
        try {
            if (quitar) {
                await quitarFavorito(producto.id)
                setFavoritos((actuales) => actuales.filter((item) => item.id !== producto.id))
                setAvisoFavorito(`${producto.nombre} se quitó de tus favoritos.`)
            } else {
                await agregarFavorito(producto.id)
                setFavoritos((actuales) => actuales.some((item) => item.id === producto.id)
                    ? actuales
                    : [producto, ...actuales])
                setAvisoFavorito(`${producto.nombre} se guardó en tus favoritos.`)
            }
        } catch (err) {
            setAvisoFavorito(err?.response?.data?.messages?.[0]
                || (quitar ? 'No se pudo quitar el favorito.' : 'No se pudo guardar el favorito.'))
        } finally {
            setIdGuardandoFavorito(null)
        }
    }

    const idsFavoritos = new Set(favoritos.map((producto) => producto.id))
    function renderTarjeta(producto) {
        return tarjetaProducto(producto, {
            puedeGuardar,
            esFavorito: idsFavoritos.has(producto.id),
            guardando: cargandoFavoritos || idGuardandoFavorito != null,
            alGuardar: (item) => cambiarFavorito(item, false),
            alQuitar: puedeGuardar ? (item) => cambiarFavorito(item, true) : undefined,
        })
    }

    // Recarga con debounce al escribir, al cambiar el orden o al modificar productos
    useEffect(() => {
        let vigente = true
        const timer = setTimeout(() => cargarCatalogo(() => vigente), 300)
        return () => {
            vigente = false
            clearTimeout(timer)
        }
    }, [nombre, sort, actualizar, sesion?.id])

    async function cargarCatalogo(esVigente = () => true) {
        const solicitud = ++solicitudCatalogo.current
        const sigueVigente = () => esVigente() && solicitud === solicitudCatalogo.current
        try {
            setCargando(true)
            setError('')
            setMensaje('')

            const criterio = nombre.trim()
            let data

            if (criterio) {
                cargarRecomendaciones(criterio)

                // HU 06 + HU 09 - búsqueda por nombre con orden del backend
                data = ordenarLocal(await buscarProductosPorNombre(criterio, sort), sort)

                if (data.length === 0) {
                    setMensaje('No se encontraron productos disponibles.')
                }
            } else {
                limpiarRecomendaciones()

                // Sin texto: catálogo completo + orden local
                const catalogo = await obtenerCatalogo()
                if (!sigueVigente()) return
                const publicacionesAjena = catalogo.filter(producto => sesion?.id == null
                    || String(producto.vendedorId) !== String(sesion.id))
                alCargarCategorias?.([...new Set(publicacionesAjena.map(categoriaProducto).filter(Boolean))]
                    .sort((a, b) => a.localeCompare(b, 'es')))
                data = ordenarLocal(catalogo, sort)
            }

            if (!sigueVigente()) return
            data = await incluirNombresVendedor(data)
            if (!sigueVigente()) return
            setProductos(data)
        } catch {
            if (sigueVigente()) setError('No se pudo cargar el catálogo.')
        } finally {
            if (sigueVigente()) setCargando(false)
        }
    }

    // HU 20 - recomendaciones; una respuesta vieja no debe reemplazar la búsqueda actual.
    async function cargarRecomendaciones(criterio) {
        ultimoTermino.current = criterio
        setCargandoRecomendaciones(true)
        setErrorRecomendaciones('')

        try {
            const datos = await obtenerRecomendaciones(criterio)
            if (ultimoTermino.current !== criterio) return
            setRecomendaciones(datos)
        } catch {
            if (ultimoTermino.current !== criterio) return
            setRecomendaciones([])
            setErrorRecomendaciones('No se pudieron cargar las recomendaciones.')
        } finally {
            if (ultimoTermino.current === criterio) setCargandoRecomendaciones(false)
        }
    }

    function limpiarRecomendaciones() {
        ultimoTermino.current = ''
        setRecomendaciones([])
        setCargandoRecomendaciones(false)
        setErrorRecomendaciones('')
    }

    // HU 09 - criterios de ordenamiento aplicados al catálogo completo
    function ordenarLocal(lista, criterio) {
        const copia = [...lista]

        switch (criterio) {
            case 'precio_asc':
                return copia.sort((a, b) => Number(a.precio) - Number(b.precio))
            case 'precio_desc':
                return copia.sort((a, b) => Number(b.precio) - Number(a.precio))
            case 'nombre_asc':
                return copia.sort((a, b) => a.nombre.localeCompare(b.nombre))
            case 'nombre_desc':
                return copia.sort((a, b) => b.nombre.localeCompare(a.nombre))
            default:
                return copia.sort((a, b) => {
                    const stockA = a.estado === 'DISPONIBLE' && Number(a.stock) > 0
                    const stockB = b.estado === 'DISPONIBLE' && Number(b.stock) > 0
                    return Number(stockB) - Number(stockA) || Number(b.id) - Number(a.id)
                })
        }
    }

    const termino = nombre.trim()
    const coincideCategoria = (producto) => !categoria || categoriaProducto(producto) === categoria
    const coincideVendedor = (producto) => !vendedor || String(producto.vendedorId) === String(vendedor)
    const esPublicacionPropia = (producto) => sesion?.id != null && String(producto.vendedorId) === String(sesion.id)
    const productosVisibles = productos.filter(producto => !esPublicacionPropia(producto)
        && coincideCategoria(producto) && coincideVendedor(producto))
    const idsEnResultados = new Set(productosVisibles.map(producto => producto.id))
    const recomendacionesVisibles = recomendaciones.filter(producto =>
        !esPublicacionPropia(producto) && coincideCategoria(producto)
            && coincideVendedor(producto) && !idsEnResultados.has(producto.id)
    )
    const recomendacionesPendientes = cargandoRecomendaciones || ultimoTermino.current !== termino
    const totalPaginas = Math.ceil(productosVisibles.length / PRODUCTOS_POR_PAGINA)
    const paginaActual = Math.min(pagina, Math.max(0, totalPaginas - 1))
    const indiceInicio = paginaActual * PRODUCTOS_POR_PAGINA
    const productosPagina = productosVisibles.slice(indiceInicio, indiceInicio + PRODUCTOS_POR_PAGINA)

    useEffect(() => {
        setPagina(0)
    }, [nombre, sort, categoria, vendedor, mostrarFavoritos])

    return (
        <section className="tarjeta catalogo">
            <div className="catalogo-seccion-cabecera">
                <div>
                    <span className="catalogo-seccion-kicker">Descubre productos de la comunidad</span>
                    <h2>Explora productos</h2>
                </div>
            </div>
            <p className="catalogo-ayuda">
                Selecciona un producto para ver su detalle.
            </p>

            {!mostrarFavoritos && !cargando && !error && !mensaje && termino && (
                <p className="catalogo-resultados-resumen" role="status">
                    <strong>{productosVisibles.length}</strong>{' '}
                    {productosVisibles.length === 1 ? 'producto coincide' : 'productos coinciden'} con “{termino}”.{' '}
                    {productosVisibles.length === 1 && 'Borra la búsqueda para volver a ver todas las publicaciones.'}
                </p>
            )}

            {puedeGuardar && (
                <div className="catalogo-favoritos-barra">
                    <button type="button" className="btn-secundario" onClick={() => setMostrarFavoritos((mostrar) => !mostrar)}>
                        {mostrarFavoritos ? 'Volver al catálogo' : `Mis favoritos (${favoritos.length})`}
                    </button>
                    {avisoFavorito && <span role="status">{avisoFavorito}</span>}
                </div>
            )}

            {mostrarFavoritos ? (
                <>
                    {cargandoFavoritos && <p>Cargando favoritos...</p>}
                    {errorFavoritos && <div className="alerta error">{errorFavoritos}</div>}
                    {!cargandoFavoritos && !errorFavoritos && favoritos.length === 0 && (
                        <p>Aún no has guardado productos como favoritos.</p>
                    )}
                    <div className="catalogo-grilla">{favoritos.map(renderTarjeta)}</div>
                </>
            ) : <>
            {cargando && <p>Cargando catálogo...</p>}

            {error && <div className="alerta error">{error}</div>}

            {mensaje && <p className="catalogo-mensaje">{mensaje}</p>}

            {!cargando && !error && !mensaje && productosVisibles.length === 0 && (
                <p>{categoria
                    ? 'No hay productos que coincidan con esta categoría y búsqueda.'
                    : sesion?.rol === 'VENDEDOR'
                        ? 'No hay publicaciones de otros vendedores para mostrar. Tus productos están en Mis productos.'
                        : 'No hay productos disponibles por ahora.'}</p>
            )}

            <div className="catalogo-grilla">
                {productosPagina.map(renderTarjeta)}
            </div>

            {!mostrarFavoritos && !cargando && !error && totalPaginas > 1 && (
                <nav className="catalogo-paginacion" aria-label="Páginas del catálogo">
                    <button type="button" className="btn-secundario" disabled={paginaActual === 0}
                        onClick={() => setPagina((actual) => Math.max(0, actual - 1))}>
                        Anterior
                    </button>
                    <span aria-live="polite">
                        Página {paginaActual + 1} de {totalPaginas} · Mostrando {indiceInicio + 1}–{Math.min(indiceInicio + PRODUCTOS_POR_PAGINA, productosVisibles.length)} de {productosVisibles.length} productos
                    </span>
                    <button type="button" className="btn-secundario" disabled={paginaActual + 1 >= totalPaginas}
                        onClick={() => setPagina((actual) => Math.min(totalPaginas - 1, actual + 1))}>
                        Siguiente
                    </button>
                </nav>
            )}

            {termino && !cargando && !error && (
                <section className="recomendaciones" aria-live="polite">
                    <h3 className="recomendaciones-titulo">Recomendaciones para “{termino}”</h3>
                    {recomendacionesPendientes && <p className="catalogo-mensaje">Buscando recomendaciones...</p>}
                    {!recomendacionesPendientes && errorRecomendaciones && (
                        <div className="alerta error" role="status">{errorRecomendaciones}</div>
                    )}
                    {!recomendacionesPendientes && !errorRecomendaciones && recomendacionesVisibles.length === 0 && (
                        <p className="catalogo-mensaje">No hay recomendaciones relacionadas con esta búsqueda.</p>
                    )}
                    {!recomendacionesPendientes && !errorRecomendaciones && recomendacionesVisibles.length > 0 && (
                        <div className="catalogo-grilla">
                            {recomendacionesVisibles.map(renderTarjeta)}
                        </div>
                    )}
                </section>
            )}

            </>}
        </section>
    )
}
