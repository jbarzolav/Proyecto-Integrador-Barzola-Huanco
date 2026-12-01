import { useEffect, useState } from 'react'
import { Link, useNavigate, useParams, useSearchParams } from 'react-router-dom'
import { obtenerDisponibilidadProducto, obtenerProducto, obtenerResumenCalificacionesVendedor, urlImagen } from '../api/productos.js'
import { iniciarCheckoutDirecto } from '../api/pagos.js'
import { mensajeErrorApi } from '../utils/erroresApi.js'
import PagoPedido from './PagoPedido.jsx'

export default function CheckoutDirecto({ onCarritoActualizado }) {
  const { idProducto } = useParams()
  const [busqueda] = useSearchParams()
  const cantidad = Math.max(1, Math.floor(Number(busqueda.get('cantidad')) || 1))
  const navegar = useNavigate()
  const [producto, setProducto] = useState(null)
  const [vendedor, setVendedor] = useState('Vendedor de PulgaTec')
  const [metodoPago, setMetodoPago] = useState('YAPE')
  const [pedido, setPedido] = useState(null)
  const [cargando, setCargando] = useState(true)
  const [reservando, setReservando] = useState(false)
  const [error, setError] = useState('')

  useEffect(() => {
    let vigente = true
    setCargando(true)
    setError('')
    Promise.all([obtenerProducto(idProducto), obtenerDisponibilidadProducto(idProducto)])
      .then(async ([datos, disponibilidad]) => {
        if (!vigente) return
        if (datos.vendedorId != null) {
          try {
            const resumen = await obtenerResumenCalificacionesVendedor(datos.vendedorId)
            if (vigente) setVendedor(resumen.nombreComercial?.trim() || resumen.nombre?.trim() || 'Vendedor de PulgaTec')
          } catch { /* Se conserva el nombre genérico del vendedor. */ }
        }
        if (!vigente) return
        setProducto(datos)
        if (!disponibilidad?.disponible || cantidad > Number(disponibilidad.stock ?? datos.stock))
          setError('El producto ya no tiene stock suficiente para la cantidad seleccionada.')
      })
      .catch(err => { if (vigente) setError(mensajeErrorApi(err, 'No se pudo cargar el producto.')) })
      .finally(() => { if (vigente) setCargando(false) })
    return () => { vigente = false }
  }, [idProducto, cantidad])

  async function reservar() {
    if (!producto || reservando || error) return
    setReservando(true)
    setError('')
    try {
      const creado = await iniciarCheckoutDirecto(producto.id, cantidad, metodoPago)
      setPedido(creado)
      onCarritoActualizado?.()
    } catch (err) {
      setError(mensajeErrorApi(err, 'No se pudo reservar el producto.'))
    } finally {
      setReservando(false)
    }
  }

  if (cargando) return <section className="tarjeta"><p role="status">Preparando tu compra…</p></section>

  return <section className="tarjeta checkout-directo">
    <header className="checkout-vendedor-cabecera">
      <div><h2>{pedido ? 'Compra reservada' : 'Finalizar compra'}</h2>
        <p>Compra directa, sin agregar otros productos del carrito.</p>
      </div>
      <Link className="btn-secundario" to={`/producto/${idProducto}`}>Volver al producto</Link>
    </header>
    {error && <div className="alerta error" role="alert">{error}</div>}
    {producto && <article className="checkout-directo-producto">
      <img src={urlImagen(producto.imagenUrl) || ''} alt={producto.nombre} />
      <div><strong>{producto.nombre}</strong><span>Vendido por {vendedor}</span><span>Cantidad: {cantidad}</span></div>
      <b>S/ {(Number(producto.precio) * cantidad).toFixed(2)}</b>
    </article>}
    {!pedido ? <div className="checkout-directo-pago">
      <label className="campo">Método de pago
        <select value={metodoPago} onChange={evento => setMetodoPago(evento.target.value)}>
          <option value="YAPE">Yape</option>
          <option value="EFECTIVO">Efectivo al entregar</option>
        </select>
      </label>
      <button className="btn-primario" type="button" onClick={reservar} disabled={reservando || !producto || Boolean(error)}>
        {reservando ? 'Reservando producto…' : 'Reservar y continuar al pago'}
      </button>
    </div> : <>
      <div className="alerta exito" role="status">Pedido reservado. Completa el pago y sigue su estado en Mis compras.</div>
      <PagoPedido idPedido={pedido.idPedido} onPagoActualizado={onCarritoActualizado} />
      <div className="botones">
        <Link className="btn-secundario" to={`/pedidos/${pedido.idPedido}`}>Abrir detalle del pedido</Link>
        <Link className="btn-secundario" to="/pedidos">Ir a mis compras</Link>
      </div>
    </>}
  </section>
}
