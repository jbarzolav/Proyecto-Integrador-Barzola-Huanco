import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import {
  consultarPagoPedido,
  registrarCodigoYape,
  reintentarCheckout,
  solicitarReembolsoPedido,
} from '../api/pagos.js'
import { mensajeErrorApi } from '../utils/erroresApi.js'
import ProgresoPedido from './ProgresoPedido.jsx'

function fechaReservaVisible(valor) {
  if (!valor) return ''
  const fecha = new Date(valor)
  return Number.isNaN(fecha.getTime()) ? '' : new Intl.DateTimeFormat('es-PE', {
    dateStyle: 'medium', timeStyle: 'short',
  }).format(fecha)
}

const PAGOS = {
  PENDIENTE_YAPE: 'Pendiente de confirmación Yape',
  PENDIENTE_EFECTIVO: 'Pendiente de pago en efectivo',
  PAGADO: 'Pago confirmado',
  RECHAZADO: 'Comprobante rechazado',
  REEMBOLSADO: 'Reembolsado',
  CANCELADO: 'Pedido cancelado',
  PENDIENTE: 'Pendiente',
}

export default function PagoPedido({ idPedido, onPagoActualizado }) {
  const [pago, setPago] = useState(null)
  const [codigo, setCodigo] = useState('')
  const [comentario, setComentario] = useState('')
  const [cargando, setCargando] = useState(true)
  const [guardando, setGuardando] = useState(false)
  const [mensaje, setMensaje] = useState('')
  const [error, setError] = useState('')
  const [disponible, setDisponible] = useState(false)
  const [editandoCodigo, setEditandoCodigo] = useState(false)

  async function cargar(silencioso = false) {
    try {
      const data = await consultarPagoPedido(idPedido)
      setPago(data)
      setDisponible(true)
      setEditandoCodigo(false)
      const codigoGuardado = String(data.codigoOperacion || '')
      setCodigo(/^\d{3}$/.test(codigoGuardado) ? codigoGuardado : '')
      setError('')
      return data
    } catch (err) {
      const status = err?.response?.status
      if (status !== 404 && status !== 409) setError(mensajeErrorApi(err, 'No se pudo consultar el pago.'))
    } finally {
      if (!silencioso) setCargando(false)
    }
  }

  useEffect(() => { setComentario(''); cargar() }, [idPedido])

  useEffect(() => {
    if (!['PENDIENTE_YAPE', 'PENDIENTE_EFECTIVO'].includes(pago?.estadoPago) || editandoCodigo) return undefined
    const intervalo = window.setInterval(async () => {
      const data = await cargar(true)
      if (data?.estadoPago === 'PAGADO') onPagoActualizado?.()
    }, 15000)
    return () => window.clearInterval(intervalo)
  }, [idPedido, pago?.estadoPago, editandoCodigo, onPagoActualizado])

  async function actualizar(accion) {
    setGuardando(true)
    setMensaje('')
    setError('')
    try {
      const data = await accion()
      await cargar()
      if (data?.estadoPago === 'PAGADO') onPagoActualizado?.()
      setMensaje(data?.mensaje || 'El estado del pedido se actualizó.')
    } catch (err) {
      setError(mensajeErrorApi(err, 'No se pudo actualizar el pedido.'))
    } finally {
      setGuardando(false)
    }
  }

  function enviarCodigo(evento) {
    evento.preventDefault()
    if (!/^\d{3}$/.test(codigo)) {
      setError('El código del comprobante Yape debe tener exactamente 3 dígitos.')
      return
    }
    actualizar(() => registrarCodigoYape(idPedido, codigo, comentario.trim() || null))
  }

  if (cargando) return <div className="pago-pedido"><p role="status">Consultando información de pago…</p></div>
  if (!disponible) return error ? <div className="pago-pedido"><div className="alerta error" role="alert">{error}</div></div> : null

  const vence = pago.reservaHasta ? new Date(pago.reservaHasta).getTime() <= Date.now() : false
  const puedeReembolso = pago.estadoPago === 'PAGADO' && pago.estadoEntrega !== 'ENTREGADO'
  const mensajePago = pago.metodoPago === 'YAPE' && pago.estadoPago === 'PENDIENTE_YAPE'
    ? 'El vendedor revisará el pago en Yape y contrastará el código del comprobante.'
    : pago.metodoPago === 'YAPE' && pago.estadoPago === 'RECHAZADO'
      ? 'El vendedor no pudo validar el código del comprobante. Revisa tu operación Yape e ingrésalo nuevamente.'
      : pago.mensaje

  return <section className="pago-pedido" aria-labelledby="pago-pedido-titulo">
    <div className="pago-pedido-cabecera">
      <div><p className="pago-pedido-etiqueta">Pago y coordinación</p><h3 id="pago-pedido-titulo">Estado del pago</h3></div>
      <span className="compra-estado" data-estado={pago.estadoPago}>{PAGOS[pago.estadoPago] || pago.estadoPago}</span>
    </div>
    <p>{mensajePago}</p>
    <ProgresoPedido pago={pago} />
    <div className="pago-pedido-datos">
      <span>Método <strong>{pago.metodoPago === 'EFECTIVO' ? 'Efectivo al entregar' : 'Yape'}</strong></span>
      <span>Total <strong>S/ {Number(pago.total).toFixed(2)}</strong></span>
      {pago.estadoReembolso && <span>Devolución <strong>{pago.estadoReembolso.replaceAll('_', ' ')}</strong></span>}
    </div>
    {pago.metodoPago === 'YAPE' && pago.estadoPago === 'PENDIENTE_YAPE' && pago.codigoOperacion && !editandoCodigo && <div className="pago-comprobante-enviado" role="status">
      <p>Comprobante enviado, el vendedor debe confirmar el pago.</p>
      <span>{pago.edicionesCodigoRestantes} {pago.edicionesCodigoRestantes === 1 ? 'edición disponible' : 'ediciones disponibles'}</span>
      {pago.edicionesCodigoRestantes > 0 && <button className="btn-secundario" type="button" onClick={() => setEditandoCodigo(true)}>Editar código</button>}
    </div>}
    {pago.metodoPago === 'YAPE' && ['PENDIENTE_YAPE', 'RECHAZADO'].includes(pago.estadoPago)
      && (!pago.codigoOperacion || editandoCodigo) && pago.edicionesCodigoRestantes > 0 && <div className="pago-instrucciones">
      <h4>Instrucciones para pagar</h4>
      <p>Envía <strong>S/ {Number(pago.total).toFixed(2)}</strong> por Yape al número del vendedor <strong>{pago.telefonoYape || 'aún no configurado'}</strong>. Ingresa los 3 dígitos del comprobante para que el vendedor los contraste. Nunca ingreses el PIN de seguridad de tu cuenta Yape.</p>
      <form onSubmit={enviarCodigo} className="pago-codigo-form">
        <label className="campo">Código del comprobante (3 dígitos)
          <input value={codigo} onChange={evento => setCodigo(evento.target.value.replace(/\D/g, '').slice(0, 3))}
            type="text" inputMode="numeric" pattern="[0-9]{3}" maxLength={3} minLength={3}
            autoComplete="one-time-code" aria-describedby="codigo-yape-ayuda" required />
          <small id="codigo-yape-ayuda">No ingreses tu PIN real de Yape.</small>
        </label>
        <label className="campo">Comentario para el vendedor (opcional)
          <textarea value={comentario} onChange={evento => setComentario(evento.target.value)} maxLength={200} rows={2} />
        </label>
        <button className="btn-primario" type="submit" disabled={guardando || !pago.telefonoYape}>{guardando ? 'Enviando…' : pago.codigoOperacion ? 'Guardar código editado' : pago.estadoPago === 'RECHAZADO' ? 'Enviar otro código' : 'Enviar comprobante'}</button>
        {pago.codigoOperacion && <button className="btn-secundario" type="button" disabled={guardando} onClick={() => {
          setCodigo(String(pago.codigoOperacion))
          setComentario(pago.comentarioPago || '')
          setEditandoCodigo(false)
        }}>Cancelar edición</button>}
      </form>
    </div>}
    {pago.metodoPago === 'YAPE' && pago.estadoPago === 'RECHAZADO' && pago.edicionesCodigoRestantes <= 0 && <p className="pago-nota">Ya no quedan ediciones del código. Contacta al vendedor para coordinar este pago.</p>}
    {pago.metodoPago === 'EFECTIVO' && pago.estadoPago === 'PENDIENTE_EFECTIVO' && <p className="pago-nota">Paga en efectivo cuando recibas el pedido. El vendedor confirmará el cobro.</p>}
    {pago.reservaHasta && <p className="pago-reserva">Reserva de stock hasta: {fechaReservaVisible(pago.reservaHasta)}</p>}
    {vence && !(pago.metodoPago === 'EFECTIVO' && pago.estadoEntrega === 'EN_PROCESO') && ['PENDIENTE_YAPE', 'PENDIENTE_EFECTIVO', 'RECHAZADO'].includes(pago.estadoPago) && <button className="btn-secundario" type="button" disabled={guardando}
      onClick={() => actualizar(() => reintentarCheckout(idPedido))}>{guardando ? 'Renovando reserva…' : 'Reintentar reserva de stock'}</button>}
    {['EN_PROCESO', 'ENTREGADO'].includes(pago.estadoEntrega) && <Link className="btn-primario pago-chat-enlace" to={`/entrega/${idPedido}`}>Coordinar entrega por chat</Link>}
    {puedeReembolso && <button className="btn-secundario" type="button" disabled={guardando || pago.estadoReembolso === 'EN_TRAMITE'}
      onClick={() => window.confirm('¿Solicitar la devolución de este pedido?') && actualizar(() => solicitarReembolsoPedido(idPedido))}>
      {pago.estadoReembolso === 'EN_TRAMITE' ? 'Devolución en trámite' : 'Solicitar devolución'}
    </button>}
    {error && <div className="alerta error" role="alert">{error}</div>}
    {mensaje && <div className="alerta exito" role="status">{mensaje}</div>}
  </section>
}
