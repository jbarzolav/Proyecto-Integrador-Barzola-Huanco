import { useEffect, useState } from 'react'
import { Link, useParams } from 'react-router-dom'
import ExperienciaCompra from './ExperienciaCompra.jsx'
import {
  cancelarPedido,
  obtenerDetallePedido,
  obtenerExperienciaPedido,
  obtenerProducto,
  obtenerResumenCalificacionesVendedor,
  urlImagen,
} from '../api/productos.js'
import { estadoPedidoVisible, fechaHoraPedidoVisible, numeroPedidoVisible } from '../utils/formatoPedidos.js'
import PagoPedido from './PagoPedido.jsx'

/**
 * HU 50 - Detalle de un pedido propio.
 * Muestra cabecera (fecha, estado), productos, cantidades, precios unitarios,
 * subtotales y total; permite volver al historial de compras.
 */
export default function DetallePedido() {
  const { idPedido } = useParams()
  const [pedido, setPedido] = useState(null)
  const [datosProductos, setDatosProductos] = useState({})
  const [cargando, setCargando] = useState(true)
  const [error, setError] = useState('')
  const [errorCancelacion, setErrorCancelacion] = useState('')
  const [cancelando, setCancelando] = useState(false)
  const [mensaje, setMensaje] = useState('')

  useEffect(() => {
    let vigente = true
    setCargando(true)
    setError('')
    obtenerDetallePedido(idPedido)
      .then(async data => {
        if (!vigente) return
        setPedido(data)
        const cacheProductos = new Map()
        const complementos = await Promise.all((data.detalles || []).map(async detalle => {
          if (detalle.idProducto == null) return [null, null]
          if (!cacheProductos.has(detalle.idProducto)) {
            cacheProductos.set(detalle.idProducto, (async () => {
              try {
                const producto = await obtenerProducto(detalle.idProducto)
                let vendedorNombre = ''
                if (producto.vendedorId != null) {
                  try {
                    const vendedor = await obtenerResumenCalificacionesVendedor(producto.vendedorId)
                    vendedorNombre = vendedor.nombreComercial?.trim() || vendedor.nombre?.trim() || ''
                  } catch { /* La foto y el nombre del producto siguen disponibles si falla el resumen. */ }
                }
                return { imagen: urlImagen(producto.imagenUrl), vendedorNombre }
              } catch {
                return { imagen: null, vendedorNombre: '' }
              }
            })())
          }
          return [detalle.idProducto, await cacheProductos.get(detalle.idProducto)]
        }))
        if (vigente) setDatosProductos(Object.fromEntries(complementos.filter(([id]) => id != null)))
      })
      .catch(e => { if (vigente) setError(e?.response?.data?.messages?.[0] || 'No se pudo cargar el detalle del pedido.') })
      .finally(() => { if (vigente) setCargando(false) })
    return () => { vigente = false }
  }, [idPedido])

  async function cancelarCompra() {
    if (!pedido || pedido.estado !== 'REGISTRADO' || cancelando) return
    if (!window.confirm('¿Cancelar el pedido N.º ' + numeroPedidoVisible(pedido.idPedido) + '?')) return
    setCancelando(true)
    setErrorCancelacion('')
    setMensaje('')
    try {
      const respuesta = await cancelarPedido(pedido.idPedido)
      setPedido(actual => ({
        ...actual,
        estado: respuesta.estado,
        fechaActualizacion: respuesta.fechaActualizacion,
      }))
      setMensaje('Pedido cancelado correctamente.')
    } catch (e) {
      setErrorCancelacion(e?.response?.data?.messages?.[0] || 'No se pudo cancelar el pedido. Se conserva el estado actual.')
    } finally {
      setCancelando(false)
    }
  }

  if (cargando) return <section className="tarjeta"><p>Cargando detalle del pedido...</p></section>

  return <section className="tarjeta">
    {error ? <>
      <div className="alerta error" role="alert">{error}</div>
      <Link className="btn-secundario" to="/pedidos">Volver a mis compras</Link>
    </> : <>
      <header className="mis-compras-cabecera">
        <div>
          <h2>N.º de pedido: {numeroPedidoVisible(pedido.idPedido)}</h2>
          <p>Fecha de compra: {fechaHoraPedidoVisible(pedido.fecha)}</p>
          <p>Última actualización: {fechaHoraPedidoVisible(pedido.fechaActualizacion)}</p>
        </div>
        <span className="compra-estado" data-estado={pedido.estado}>
          {estadoPedidoVisible(pedido.estado)}
        </span>
      </header>
      <table className="tabla">
        <thead>
          <tr>
            <th>Producto</th>
            <th>Cantidad</th>
            <th>Precio unitario</th>
            <th>Subtotal</th>
          </tr>
        </thead>
        <tbody>
          {pedido.detalles.map((detalle, indice) => <tr key={`${detalle.idProducto}-${indice}`}>
            <td>
              <div className="pedido-producto-resumen">
                {detalle.idProducto != null && <Link className="pedido-producto-miniatura"
                  to={`/producto/${detalle.idProducto}`} aria-label={`Ver ${detalle.nombreProducto}`}>
                  {datosProductos[detalle.idProducto]?.imagen
                    ? <img src={datosProductos[detalle.idProducto].imagen} alt={detalle.nombreProducto} loading="lazy" />
                    : <span aria-hidden="true">Sin foto</span>}
                </Link>}
                <div className="pedido-producto-datos">
                  {detalle.idProducto != null ? (
                    <Link className="pedido-enlace-producto" to={`/producto/${detalle.idProducto}`}>
                      {detalle.nombreProducto} <span aria-hidden="true">→</span>
                    </Link>
                  ) : detalle.nombreProducto}
                  {datosProductos[detalle.idProducto]?.vendedorNombre &&
                    <span className="pedido-producto-vendedor">Vendido por {datosProductos[detalle.idProducto].vendedorNombre}</span>}
                </div>
              </div>
            </td>
            <td>{detalle.cantidad}</td>
            <td>S/ {Number(detalle.precioUnitario).toFixed(2)}</td>
            <td>S/ {Number(detalle.subtotal).toFixed(2)}</td>
          </tr>)}
        </tbody>
        <tfoot>
          <tr>
            <th colSpan="3">Total</th>
            <th>S/ {Number(pedido.total).toFixed(2)}</th>
          </tr>
        </tfoot>
      </table>
      <PagoPedido idPedido={pedido.idPedido} />
      {errorCancelacion && <div className="alerta error" role="alert">{errorCancelacion}</div>}
      {mensaje && <div className="alerta exito" role="status">{mensaje}</div>}
      {pedido.estado === 'REGISTRADO' && <button className="btn-secundario" type="button"
        onClick={cancelarCompra} disabled={cancelando}>
        {cancelando ? 'Cancelando pedido...' : 'Cancelar pedido'}
      </button>}
      {pedido.estado === 'ENTREGADO' && <CalificacionPedido key={pedido.idPedido} idPedido={pedido.idPedido} />}
      <Link className="btn-secundario" to="/pedidos">Volver a mis compras</Link>
    </>}
  </section>
}

function CalificacionPedido({ idPedido }) {
  const [pedido, setPedido] = useState(null)
  const [cargando, setCargando] = useState(false)
  const [error, setError] = useState('')

  async function cargar() {
    if (cargando || pedido) return
    setCargando(true)
    setError('')
    try {
      const resultado = await obtenerExperienciaPedido(idPedido)
      if (resultado?.estado === 'ENTREGADO') setPedido(resultado)
      else setError('La calificación no está disponible para este pedido.')
    } catch {
      setError('No se pudo cargar la calificación del pedido.')
    } finally {
      setCargando(false)
    }
  }

  return <details className="compra-experiencia" onToggle={evento => {
    if (evento.currentTarget.open) cargar()
  }}>
    <summary>Calificar mi compra</summary>
    {cargando && <p role="status">Cargando calificación…</p>}
    {error && <p role="alert">{error} <button type="button" onClick={cargar}>Reintentar</button></p>}
    {pedido && <ExperienciaCompra pedido={pedido} onActualizado={setPedido} mostrarTitulo={false} />}
  </details>
}
