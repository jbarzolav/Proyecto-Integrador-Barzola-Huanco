import { useEffect, useMemo, useState } from 'react'
import { Link } from 'react-router-dom'
import { iniciarCheckout } from '../api/pagos.js'
import { obtenerCarrito, obtenerResumenCalificacionesVendedor } from '../api/productos.js'
import { leerSesion } from '../api/sesion.js'
import PagoPedido from './PagoPedido.jsx'
import ImagenCarrito from './ImagenCarrito.jsx'
import { mensajeErrorApi } from '../utils/erroresApi.js'

const CLAVE_CHECKOUT = 'pulgatec_checkout_por_vendedor'

function leerCheckouts(clienteId) {
  try {
    const estado = JSON.parse(sessionStorage.getItem(`${CLAVE_CHECKOUT}_${clienteId || 'sesion'}`) || '{}')
    return estado && typeof estado === 'object' ? estado : {}
  } catch { return {} }
}

function guardarCheckouts(checkouts, clienteId) {
  try { sessionStorage.setItem(`${CLAVE_CHECKOUT}_${clienteId || 'sesion'}`, JSON.stringify(checkouts)) } catch { /* El estado sigue disponible en esta sesión de página. */ }
}

function totalGrupo(items) {
  return items.reduce((total, item) => total + Number(item.subtotal ?? Number(item.cantidad) * Number(item.precioUnitario)), 0)
}

export default function CheckoutPorVendedor({ onCarritoActualizado }) {
  const clienteId = leerSesion()?.id
  const [items, setItems] = useState([])
  const [cargando, setCargando] = useState(true)
  const [error, setError] = useState('')
  const [metodos, setMetodos] = useState({})
  const [enviandoId, setEnviandoId] = useState(null)
  const [checkouts, setCheckouts] = useState(() => leerCheckouts(clienteId))
  const [erroresPorVendedor, setErroresPorVendedor] = useState({})
  const [nombresVendedores, setNombresVendedores] = useState({})

  useEffect(() => {
    let vigente = true
    obtenerCarrito().then(lista => {
      const carrito = Array.isArray(lista) ? lista : []
      if (vigente) setItems(carrito)
      const vendedores = [...new Set(carrito.map(item => item.vendedorId).filter(id => id != null))]
      Promise.all(vendedores.map(async id => {
        try {
          const resumen = await obtenerResumenCalificacionesVendedor(id)
          return [String(id), resumen.nombreComercial?.trim() || resumen.nombre?.trim() || '']
        } catch { return [String(id), ''] }
      })).then(pares => { if (vigente) setNombresVendedores(Object.fromEntries(pares)) })
    })
      .catch(err => { if (vigente) setError(mensajeErrorApi(err, 'No se pudo cargar el carrito.')) })
      .finally(() => { if (vigente) setCargando(false) })
    return () => { vigente = false }
  }, [])

  const grupos = useMemo(() => {
    const mapa = new Map()
    for (const item of items) {
      const key = item.vendedorId == null ? 'sin-vendedor' : String(item.vendedorId)
      if (!mapa.has(key)) mapa.set(key, [])
      mapa.get(key).push(item)
    }
    return [...mapa.entries()].map(([vendedorId, lista]) => ({
      vendedorId,
      items: lista,
      key: `${vendedorId}:${lista.map(item => `${item.id}-${item.cantidad}`).sort().join(',')}`,
    }))
  }, [items])

  function actualizarCheckouts(siguiente) {
    setCheckouts(siguiente)
    guardarCheckouts(siguiente, clienteId)
  }

  async function crearPedido(grupo) {
    const vendedorId = grupo.vendedorId
    if (enviandoId || checkouts[grupo.key] || vendedorId === 'sin-vendedor') return
    setEnviandoId(vendedorId)
    setError('')
    setErroresPorVendedor(actual => ({ ...actual, [grupo.key]: '' }))
    try {
      const checkout = await iniciarCheckout(Number(vendedorId), grupo.items.map(item => item.id), metodos[vendedorId] || 'YAPE')
      const siguiente = { ...checkouts, [grupo.key]: { estado: 'creado', idPedido: checkout.idPedido, checkout } }
      actualizarCheckouts(siguiente)
      onCarritoActualizado?.()
    } catch (err) {
      const mensajeApi = mensajeErrorApi(err, 'No se pudo iniciar el pedido.')
      const mensaje = /yape/i.test(mensajeApi) && /n[uú]mero|configur/i.test(mensajeApi)
        ? `${mensajeApi} El vendedor debe registrar su número de Yape en Mi perfil, o puedes elegir efectivo al entregar.`
        : err?.response?.status === 409 && (metodos[vendedorId] || 'YAPE') === 'YAPE'
          ? 'No se pudo reservar este pedido. Verifica que el vendedor tenga registrado su número Yape y que el producto siga disponible. También puedes elegir efectivo al entregar.'
        : mensajeApi
      const incierto = !err?.response || err.response.status >= 500
      const siguiente = { ...checkouts }
      if (incierto) siguiente[grupo.key] = { estado: 'incierto', mensaje }
      actualizarCheckouts(siguiente)
      setErroresPorVendedor(actual => ({ ...actual, [grupo.key]: incierto
        ? `No se pudo confirmar la respuesta. El pedido podría haberse creado; revisa Mis compras antes de reintentar. ${mensaje}`
        : mensaje }))
    } finally {
      setEnviandoId(null)
    }
  }

  if (cargando) return <section className="tarjeta"><p role="status">Preparando los pedidos por vendedor…</p></section>

  return <section className="tarjeta checkout-vendedor">
    <header className="checkout-vendedor-cabecera">
      <div><h2>Finalizar compra</h2>
        <p>Tu carrito está separado por vendedor. Cada pedido se paga por separado.</p>
      </div>
      <Link className="btn-secundario" to="/">Volver al catálogo</Link>
    </header>
    {error && <div className="alerta error" role="alert">{error}</div>}
    {items.length === 0 ? <div className="checkout-vacio"><p>Tu carrito está vacío.</p><Link to="/" className="btn-primario">Ir al catálogo</Link></div> : <>
      <p className="checkout-vendedor-ayuda">Yape: registra el código de operación. Efectivo: se confirma al entregar.</p>
      <div className="checkout-vendedor-grupos">
        {grupos.map(grupo => {
          const vendor = grupo.vendedorId
          const estado = checkouts[grupo.key]
          const incierto = estado?.estado === 'incierto'
          return <article className="checkout-vendedor-grupo" key={vendor}>
            <header><div><span className="checkout-vendedor-etiqueta">Pedido independiente</span>
              <h3>{vendor === 'sin-vendedor' ? 'Vendedor' : nombresVendedores[vendor] || 'Vendedor'}</h3>
            </div>
              <strong className="checkout-vendedor-total">S/ {totalGrupo(grupo.items).toFixed(2)}</strong>
            </header>
            <ul className="checkout-vendedor-items">{grupo.items.map(item => <li key={item.id}>
              <Link className="checkout-vendedor-producto checkout-vendedor-producto-enlace" to={`/producto/${item.productoId}`}>
                <ImagenCarrito productoId={item.productoId} nombre={item.nombreProducto} />
                <span><strong>{item.nombreProducto}</strong><small>× {item.cantidad}</small></span>
              </Link>
              <strong>S/ {Number(item.subtotal ?? Number(item.cantidad) * Number(item.precioUnitario)).toFixed(2)}</strong>
            </li>)}</ul>
            {estado?.estado === 'creado' ? <>
              <div className="alerta exito" role="status">Pedido reservado. Completa el pago y sigue su estado en Mis compras.</div>
              <PagoPedido idPedido={estado.idPedido} onPagoActualizado={onCarritoActualizado} />
              <div className="botones"><Link className="btn-secundario" to={`/pedidos/${estado.idPedido}`}>Abrir detalle del pedido</Link></div>
            </> : incierto ? <div className="checkout-incierto">
              <div className="alerta error" role="alert">{erroresPorVendedor[grupo.key] || estado.mensaje}</div>
              <Link className="btn-secundario" to="/pedidos">Revisar Mis compras</Link>
            </div> : <>
              {vendor === 'sin-vendedor' ? <div className="alerta error">No se puede iniciar el pedido porque falta el vendedor del producto.</div> : <>
                <label className="campo checkout-metodo">Método de pago
                  <select value={metodos[vendor] || 'YAPE'} onChange={evento => setMetodos(actual => ({ ...actual, [vendor]: evento.target.value }))}>
                    <option value="YAPE">Yape</option><option value="EFECTIVO">Efectivo al entregar</option>
                  </select>
                </label>
                {erroresPorVendedor[grupo.key] && <div className="alerta error" role="alert">{erroresPorVendedor[grupo.key]}</div>}
                <button className="btn-primario" type="button" disabled={enviandoId !== null}
                  onClick={() => crearPedido(grupo)}>
                  {enviandoId === vendor ? 'Reservando productos…' : 'Reservar pedido y continuar al pago'}
                </button>
              </>}
            </>}
          </article>
        })}
      </div>
    </>}
  </section>
}
