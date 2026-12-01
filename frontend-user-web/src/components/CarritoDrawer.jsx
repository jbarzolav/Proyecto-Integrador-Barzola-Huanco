import { useEffect, useMemo, useState } from 'react'
import { createPortal } from 'react-dom'
import { Link, useNavigate } from 'react-router-dom'
import ImagenCarrito from './ImagenCarrito.jsx'
import ManijaRedimension from './ManijaRedimension.jsx'
import {
    actualizarCantidadItem,
    eliminarItemCarrito,
    obtenerCarrito,
    obtenerTotalCarrito,
    obtenerResumenCalificacionesVendedor,
    listarPedidos
} from '../api/productos.js'
import { consultarPagoPedido } from '../api/pagos.js'

/**
 * Rediseño UI/UX - Carrito de compras como panel lateral (Drawer).
 * HU 11 / HU 12 (cantidades) / HU 13 (eliminar) / HU 14 (total).
 * Se abre con el icono 🛒 del header sin salir de la página actual.
 */
export default function CarritoDrawer({ abierto, cantidad, onCerrar, onCarritoActualizado }) {
    const [items, setItems] = useState([])
    const [comprasPendientes, setComprasPendientes] = useState([])
    const [cargandoPendientes, setCargandoPendientes] = useState(false)
    const [total, setTotal] = useState(0)
    const [cargando, setCargando] = useState(false)
    const [error, setError] = useState('')
    const [actualizandoId, setActualizandoId] = useState(null)
    const [nombresVendedores, setNombresVendedores] = useState({})
    const [anchoDrawer, setAnchoDrawer] = useState(() => {
        try {
            const guardado = Number(window.localStorage.getItem('pulgatec-ancho-carrito'))
            return guardado >= 320 && guardado <= 620 ? guardado : 380
        } catch {
            return 380
        }
    })
    const navegar = useNavigate()

    function redimensionarDrawer(ancho) {
        const siguiente = Math.min(620, Math.max(320, ancho))
        setAnchoDrawer(siguiente)
        try { window.localStorage.setItem('pulgatec-ancho-carrito', String(siguiente)) } catch { /* Preferencia solo local. */ }
    }

    // Recarga el carrito cada vez que se abre el panel
    useEffect(() => {
        if (abierto) {
            cargarCarrito()
            cargarComprasPendientes()
        }
        return undefined
    }, [abierto])

    useEffect(() => {
        let vigente = true
        const vendedores = [...new Set(items.map(item => item.vendedorId).filter(id => id != null))]
        Promise.all(vendedores.map(async id => {
            try {
                const resumen = await obtenerResumenCalificacionesVendedor(id)
                return [String(id), resumen.nombreComercial?.trim() || resumen.nombre?.trim() || 'Vendedor de PulgaTec']
            } catch {
                return [String(id), 'Vendedor de PulgaTec']
            }
        })).then(pares => { if (vigente) setNombresVendedores(Object.fromEntries(pares)) })
        return () => { vigente = false }
    }, [items])

    // La tecla Escape cierra el panel
    useEffect(() => {
        if (!abierto) return undefined

        function manejarTecla(evento) {
            if (evento.key === 'Escape') {
                onCerrar?.()
            }
        }

        window.addEventListener('keydown', manejarTecla)
        return () => window.removeEventListener('keydown', manejarTecla)
    }, [abierto, onCerrar])

    async function cargarCarrito() {
        try {
            setCargando(true)
            setError('')

            const [lista, resultadoTotal] = await Promise.all([
                obtenerCarrito(),
                obtenerTotalCarrito()
            ])

            setItems(lista)
            setTotal(Number(resultadoTotal.total))
        } catch (err) {
            setError(err?.response?.data?.messages?.[0] || 'No se pudo cargar el carrito.')
        } finally {
            setCargando(false)
        }
    }

    async function cargarComprasPendientes() {
        setCargandoPendientes(true)
        try {
            const pedidos = await listarPedidos({ page: 0, size: 10 })
            const comprobaciones = await Promise.all((Array.isArray(pedidos) ? pedidos : []).map(async pedido => {
                try {
                    const pago = await consultarPagoPedido(pedido.idPedido)
                    return ['PENDIENTE_YAPE', 'PENDIENTE_EFECTIVO', 'RECHAZADO'].includes(pago.estadoPago)
                        ? { ...pedido, pago }
                        : null
                } catch { return null }
            }))
            setComprasPendientes(comprobaciones.filter(Boolean))
        } catch {
            setComprasPendientes([])
        } finally {
            setCargandoPendientes(false)
        }
    }

    async function actualizarTotal() {
        const resultado = await obtenerTotalCarrito()
        setTotal(Number(resultado.total))
    }

    const grupos = useMemo(() => {
        const agrupados = new Map()
        for (const item of items) {
            const vendedorId = item.vendedorId == null ? 'sin-vendedor' : String(item.vendedorId)
            if (!agrupados.has(vendedorId)) agrupados.set(vendedorId, [])
            agrupados.get(vendedorId).push(item)
        }
        return [...agrupados.entries()]
    }, [items])

    // HU 12 - Modificar cantidad
    async function cambiarCantidad(item, delta) {
        const nuevaCantidad = item.cantidad + delta
        if (nuevaCantidad < 1 || actualizandoId !== null) return

        try {
            setError('')
            setActualizandoId(item.id)

            const actualizado = await actualizarCantidadItem(item.id, nuevaCantidad)

            setItems((lista) =>
                lista.map((elemento) =>
                    elemento.id === item.id ? actualizado : elemento
                )
            )

            onCarritoActualizado?.()
            await actualizarTotal()
        } catch (err) {
            setError(err?.response?.data?.messages?.[0] || 'No se pudo actualizar la cantidad.')
        } finally {
            setActualizandoId(null)
        }
    }

    // HU 13 - Eliminar producto
    async function eliminarProducto(item) {
        if (actualizandoId !== null) return

        const confirmado = window.confirm(
            `¿Deseas eliminar "${item.nombreProducto}" del carrito?`
        )
        if (!confirmado) return

        try {
            setError('')
            setActualizandoId(item.id)

            await eliminarItemCarrito(item.id)

            setItems((lista) => lista.filter((elemento) => elemento.id !== item.id))

            onCarritoActualizado?.()
            await actualizarTotal()
        } catch (err) {
            setError(err?.response?.data?.messages?.[0] || 'No se pudo eliminar el producto.')
        } finally {
            setActualizandoId(null)
        }
    }

    if (!abierto) {
        return null
    }

    return createPortal(
        <>
            <div className="drawer-overlay" onClick={onCerrar} />

            <aside className="drawer-panel" aria-label="Carrito de compras" style={{ '--ancho-drawer': `${anchoDrawer}px` }}>
                <ManijaRedimension
                    lado="izquierdo"
                    ancho={anchoDrawer}
                    minimo={320}
                    maximo={620}
                    etiqueta="Cambiar ancho del carrito"
                    onRedimensionar={redimensionarDrawer}
                />
                <div className="drawer-cabecera">
                    <div>
                        <h2>Mi carrito</h2>
                        <p className="drawer-unidades" aria-live="polite">
                            {cantidad} {cantidad === 1 ? 'unidad' : 'unidades'}
                        </p>
                    </div>
                    <button
                        type="button"
                        className="modal-cerrar"
                        onClick={onCerrar}
                        aria-label="Cerrar el carrito"
                    >
                        ✕
                    </button>
                </div>

                <div className="drawer-cuerpo">
                    {cargando && <p>Cargando carrito...</p>}

                    {error && <div className="alerta error">{error}</div>}

                    {(comprasPendientes.length > 0 || cargandoPendientes) && <section className="carrito-compras-pendientes" aria-label="Compras pendientes">
                        <h3>Compras pendientes</h3>
                        {cargandoPendientes && comprasPendientes.length === 0 && <p>Revisando pedidos...</p>}
                        {comprasPendientes.map(pedido => {
                            const lineas = pedido.detalles || []
                            const unidades = lineas.reduce((suma, linea) => suma + Number(linea.cantidad || 0), 0)
                            const estado = pedido.pago?.estadoPago === 'RECHAZADO' ? 'Código observado' : 'Pago por confirmar'
                            return <Link className="carrito-pendiente" key={pedido.idPedido} to={`/pedidos/${pedido.idPedido}`} onClick={onCerrar}>
                                <span className={`carrito-pendiente-collage ${lineas.length === 1 ? 'una-imagen' : ''}`} aria-hidden="true">
                                    {lineas.slice(0, 4).map((linea, indice) => <span className="carrito-pendiente-foto" key={`${linea.idProducto}-${indice}`}>
                                        <ImagenCarrito productoId={linea.idProducto} nombre={linea.nombreProducto} />
                                    </span>)}
                                </span>
                                <span className="carrito-pendiente-info">
                                    <strong>Compra pendiente</strong>
                                    <small>{estado} · {unidades} {unidades === 1 ? 'producto' : 'productos'}</small>
                                    <b>S/ {Number(pedido.total).toFixed(2)}</b>
                                </span>
                                <span className="carrito-pendiente-flecha" aria-hidden="true">›</span>
                            </Link>
                        })}
                    </section>}

                    {!cargando && items.length === 0 && comprasPendientes.length === 0 && !cargandoPendientes && (
                        <p className="carrito-vacio">Tu carrito está vacío.</p>
                    )}

                    {grupos.map(([vendedorId, productos]) => <section className="carrito-grupo-vendedor" key={vendedorId}>
                    <h3><span>{vendedorId === 'sin-vendedor' ? 'Vendedor' : nombresVendedores[vendedorId] || 'Vendedor de PulgaTec'}</span>
                        <small>Subtotal: S/ {productos.reduce((suma, item) => suma + Number(item.subtotal ?? Number(item.cantidad) * Number(item.precioUnitario)), 0).toFixed(2)}</small>
                    </h3>
                    <ul className="carrito-lista">
                        {productos.map((item) => (
                            <li key={item.id} className="carrito-item">
                                <Link className="carrito-producto carrito-producto-enlace" to={`/producto/${item.productoId}`} onClick={onCerrar}>
                                    <ImagenCarrito productoId={item.productoId} nombre={item.nombreProducto} />
                                <div className="carrito-item-datos">
                                    <strong>{item.nombreProducto}</strong>
                                    <span>
                                        S/ {Number(item.precioUnitario).toFixed(2)} c/u
                                    </span>
                                </div>
                                </Link>

                                <div className="drawer-item-pie">
                                    <div className="carrito-controles">
                                        <button
                                            type="button"
                                            className="btn-cantidad"
                                            onClick={() => cambiarCantidad(item, -1)}
                                            disabled={item.cantidad <= 1 || actualizandoId !== null}
                                            aria-label={`Restar una unidad de ${item.nombreProducto}`}
                                        >
                                            &minus;
                                        </button>

                                        <span className="carrito-cantidad">
                                            {item.cantidad}
                                        </span>

                                        <button
                                            type="button"
                                            className="btn-cantidad"
                                            onClick={() => cambiarCantidad(item, 1)}
                                            disabled={actualizandoId !== null}
                                            aria-label={`Sumar una unidad de ${item.nombreProducto}`}
                                        >
                                            +
                                        </button>
                                    </div>

                                    <div className="carrito-subtotal">
                                        Subtotal: <strong>S/ {Number(item.subtotal).toFixed(2)}</strong>
                                    </div>

                                    <button
                                        type="button"
                                        className="btn-secundario"
                                        onClick={() => eliminarProducto(item)}
                                        disabled={actualizandoId !== null}
                                        aria-label={`Eliminar ${item.nombreProducto} del carrito`}
                                    >
                                        Eliminar
                                    </button>
                                </div>
                            </li>
                        ))}
                    </ul>
                    </section>)}
                </div>

                <div className="drawer-pie">
                    <div className="carrito-total">
                        Total: <strong>S/ {total.toFixed(2)}</strong>
                    </div>

                    <button
                        type="button"
                        className="btn-secundario"
                        onClick={onCerrar}
                    >
                        Seguir comprando
                    </button>

                    {/* HU 64 - separar el pago por vendedor */}
                    {items.length > 0 && (
                        <button
                            type="button"
                            className="btn-primario"
                            onClick={() => {
                                onCerrar?.()
                                navegar('/checkout-por-vendedor')
                            }}
                        >
                            Continuar al pago
                        </button>
                    )}
                </div>
            </aside>
        </>,
        document.body
    )
}
