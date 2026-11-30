import { useCallback, useEffect, useState } from 'react'
import { Link, useParams } from 'react-router-dom'
import {
  confirmarCobroPedido,
  consultarPagoPedido,
  obtenerResumenEntregaPedido,
  rechazarCobroPedido,
  resolverReembolsoPedido,
} from '../api/pagos.js'
import { numeroPedidoVisible } from '../utils/formatoPedidos.js'
import { mensajeErrorApi } from '../utils/erroresApi.js'
import { obtenerProducto, urlImagen } from '../api/productos.js'
import ProgresoPedido from './ProgresoPedido.jsx'

const ESTADOS_PAGO = {
  PENDIENTE_YAPE: 'Pendiente de confirmar Yape',
  PENDIENTE_EFECTIVO: 'Pendiente de confirmar efectivo',
  PAGADO: 'Pagado',
  RECHAZADO: 'Comprobante rechazado',
  REEMBOLSADO: 'Reembolsado',
}

export default function DetallePedidoRecibido() {
  const { idPedido } = useParams()
  const [pedido, setPedido] = useState(null)
  const [pago, setPago] = useState(null)
  const [productosPedido, setProductosPedido] = useState([])
  const [cargando, setCargando] = useState(true)
  const [accion, setAccion] = useState('')
  const [motivo, setMotivo] = useState('')
  const [error, setError] = useState('')
  const [mensaje, setMensaje] = useState('')

  const cargar = useCallback(async () => {
    const [resumen, estadoPago] = await Promise.all([
      obtenerResumenEntregaPedido(idPedido), consultarPagoPedido(idPedido),
    ])
    setPedido(resumen)
    setPago(estadoPago)
    const productos = await Promise.all((estadoPago.lineas || []).map(async linea => {
      try {
        const producto = await obtenerProducto(linea.productoId)
        return { ...linea, nombre: producto.nombre, imagen: urlImagen(producto.imagenUrl) }
      } catch {
        return { ...linea, nombre: 'Producto del pedido', imagen: null }
      }
    }))
    setProductosPedido(productos)
  }, [idPedido])

  useEffect(() => {
    let vigente = true
    setCargando(true)
    setError('')
    cargar().catch(err => {
      if (vigente) setError(mensajeErrorApi(err, 'No se pudo cargar el pedido.'))
    }).finally(() => { if (vigente) setCargando(false) })
    return () => { vigente = false }
  }, [cargar])

  async function ejecutar(nombre, funcion) {
    if (accion) return
    setAccion(nombre)
    setError('')
    setMensaje('')
    try {
      const resultado = await funcion()
      await cargar()
      setMensaje(resultado?.mensaje || 'El pedido se actualizó correctamente.')
      setMotivo('')
    } catch (err) {
      setError(mensajeErrorApi(err, 'No se pudo completar la operación.'))
    } finally {
      setAccion('')
    }
  }

  if (cargando) return <section className="tarjeta"><p role="status">Cargando pedido recibido…</p></section>
  if (error && !pago) return <section className="tarjeta">
    <div className="alerta error" role="alert">{error}</div>
    <Link className="btn-secundario" to="/pedidos-recibidos">Volver a pedidos recibidos</Link>
  </section>

  const esperaCobro = ['PENDIENTE_YAPE', 'PENDIENTE_EFECTIVO'].includes(pago?.estadoPago)
  const reembolsoPendiente = pago?.estadoReembolso === 'EN_TRAMITE'

  return <section className="tarjeta detalle-pedido-recibido">
    <header className="mis-compras-cabecera">
      <div><p className="pago-pedido-etiqueta">Gestión del pedido</p>
        <h2>Pedido N.º {numeroPedidoVisible(idPedido)}</h2>
        <p>Código: {pedido?.codigoPedido || pago?.codigoPedido || '—'}</p>
      </div>
      <span className="compra-estado" data-estado={pago?.estadoPago}>{ESTADOS_PAGO[pago?.estadoPago] || pago?.estadoPago || 'Sin checkout'}</span>
    </header>
    {error && <div className="alerta error" role="alert">{error}</div>}
    {mensaje && <div className="alerta exito" role="status">{mensaje}</div>}
    {!pago && <p>Este pedido no tiene un pago por vendedor asociado.</p>}
    {pago && <>
      <ProgresoPedido pago={pago} />
      <div className="pago-pedido-datos">
        <span>Método <strong>{pago.metodoPago === 'EFECTIVO' ? 'Efectivo' : 'Yape'}</strong></span>
        <span>Total <strong>S/ {Number(pago.total).toFixed(2)}</strong></span>
        {pago.metodoPago === 'YAPE' && <span>Código del comprobante Yape <strong>{pago.codigoOperacion || 'Aún no ingresado'}</strong></span>}
        {pago.comentarioPago && <span>Comentario del comprador <strong>{pago.comentarioPago}</strong></span>}
        {pago.estadoReembolso && <span>Devolución <strong>{pago.estadoReembolso.replaceAll('_', ' ')}</strong></span>}
      </div>
      {productosPedido.length > 0 && <ul className="checkout-vendedor-items detalle-pago-lineas">
        {productosPedido.map((linea, indice) => <li key={`${linea.productoId}-${indice}`}>
          <Link className="checkout-vendedor-producto checkout-vendedor-producto-enlace" to={`/producto/${linea.productoId}`}>
            {linea.imagen
              ? <img className="carrito-miniatura" src={linea.imagen} alt={linea.nombre} />
              : <span className="carrito-miniatura carrito-sin-imagen" aria-hidden="true">Sin imagen</span>}
            <span><strong>{linea.nombre}</strong><small>× {linea.cantidad}</small></span>
          </Link>
          <strong>S/ {(Number(linea.precioUnitario) * Number(linea.cantidad)).toFixed(2)}</strong>
        </li>)}
      </ul>}
      {esperaCobro && <div className="pago-acciones-vendedor">
        {pago.metodoPago === 'EFECTIVO' && pago.estadoEntrega !== 'EN_PROCESO' && (
          <p className="pago-pedido-ayuda" role="status">
            Primero acepta la compra desde Pedidos recibidos. Luego podrás confirmar el efectivo al coordinar la entrega.
          </p>
        )}
        {pago.metodoPago === 'YAPE' && <label className="campo">Motivo si rechazas el comprobante
          <input value={motivo} maxLength={200} onChange={evento => setMotivo(evento.target.value)} placeholder="Opcional" />
        </label>}
        <div className="botones">
          <button className="btn-primario" type="button" disabled={!!accion || (pago.metodoPago === 'EFECTIVO' && pago.estadoEntrega !== 'EN_PROCESO') || (pago.metodoPago === 'YAPE' && !/^\d{3}$/.test(pago.codigoOperacion || ''))}
            onClick={() => ejecutar('confirmar', () => confirmarCobroPedido(idPedido))}>
            {accion === 'confirmar' ? 'Confirmando…' : pago.metodoPago === 'EFECTIVO' && pago.estadoEntrega !== 'EN_PROCESO' ? 'Aceptar compra primero' : 'Confirmar cobro'}
          </button>
          {pago.metodoPago === 'YAPE' && <button className="btn-secundario" type="button" disabled={!!accion || !pago.codigoOperacion}
            onClick={() => window.confirm('¿Rechazar este código del comprobante?') && ejecutar('rechazar', () => rechazarCobroPedido(idPedido, motivo.trim()))}>
            {accion === 'rechazar' ? 'Rechazando…' : 'Rechazar comprobante'}
          </button>}
        </div>
      </div>}
      {reembolsoPendiente && <div className="pago-acciones-vendedor">
        <p>El comprador solicitó la devolución de este pedido.</p>
        <div className="botones">
          <button className="btn-primario" type="button" disabled={!!accion}
            onClick={() => window.confirm('¿Aprobar la devolución y reponer el stock?') && ejecutar('aprobar', () => resolverReembolsoPedido(idPedido, 'APROBADO'))}>
            {accion === 'aprobar' ? 'Aprobando…' : 'Aprobar devolución'}
          </button>
          <button className="btn-secundario" type="button" disabled={!!accion}
            onClick={() => window.confirm('¿Rechazar la devolución?') && ejecutar('rechazar-reembolso', () => resolverReembolsoPedido(idPedido, 'FALLIDO'))}>
            {accion === 'rechazar-reembolso' ? 'Rechazando…' : 'Rechazar devolución'}
          </button>
        </div>
      </div>}
      {['EN_PROCESO', 'ENTREGADO'].includes(pago.estadoEntrega) && <Link className="btn-primario pago-chat-enlace" to={`/entrega/${idPedido}`}>Coordinar entrega por chat</Link>}
    </>}
    <div className="botones"><Link className="btn-secundario" to="/pedidos-recibidos">Volver a pedidos recibidos</Link></div>
  </section>
}
