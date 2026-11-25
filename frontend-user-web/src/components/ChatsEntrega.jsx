import { useCallback, useEffect, useMemo, useRef, useState } from 'react'
import { Link } from 'react-router-dom'
import { listarChatsEntrega } from '../api/pagos.js'
import { leerSesion } from '../api/sesion.js'
import { estadoPedidoVisible, fechaHoraPedidoVisible, numeroPedidoVisible } from '../utils/formatoPedidos.js'
import { mensajeErrorApi } from '../utils/erroresApi.js'

function fechaChat(valor) {
  if (!valor) return ''
  const fecha = new Date(valor)
  return Number.isNaN(fecha.getTime()) ? '' : new Intl.DateTimeFormat('es-PE', { dateStyle: 'medium', timeStyle: 'short' }).format(fecha)
}

function pagoVisible(estado) {
  return ({ PAGADO: 'Pago confirmado', PENDIENTE_EFECTIVO: 'Efectivo al entregar' })[estado] || estadoPedidoVisible(estado)
}

export default function ChatsEntrega() {
  const sesion = leerSesion()
  const [chats, setChats] = useState([])
  const [busqueda, setBusqueda] = useState('')
  const [cargando, setCargando] = useState(true)
  const [actualizando, setActualizando] = useState(false)
  const [error, setError] = useState('')
  const solicitudEnCurso = useRef(false)

  const cargar = useCallback(async (silencioso = false) => {
    if (solicitudEnCurso.current) return
    solicitudEnCurso.current = true
    if (silencioso) setActualizando(true)
    else { setCargando(true); setError('') }
    try {
      const resultado = await listarChatsEntrega()
      setChats(Array.isArray(resultado) ? resultado : [])
      setError('')
    } catch (err) {
      setError(mensajeErrorApi(err, 'No se pudieron cargar tus coordinaciones.'))
    } finally {
      solicitudEnCurso.current = false
      setCargando(false)
      setActualizando(false)
    }
  }, [])

  useEffect(() => { cargar() }, [cargar])
  useEffect(() => {
    const timer = window.setInterval(() => cargar(true), 5000)
    return () => window.clearInterval(timer)
  }, [cargar])

  const visibles = useMemo(() => {
    const termino = busqueda.trim().toLocaleLowerCase('es')
    if (!termino) return chats
    return chats.filter(chat => [chat.nombreContacto, numeroPedidoVisible(chat.idPedido), ...(chat.productos || [])]
      .some(valor => String(valor || '').toLocaleLowerCase('es').includes(termino)))
  }, [busqueda, chats])

  const esVendedor = sesion?.rol === 'VENDEDOR'
  return <section className="tarjeta coordinaciones">
    <header className="coordinaciones-cabecera">
      <div>
        <p className="checkout-vendedor-etiqueta">Pedidos y encuentros</p>
        <h2>Coordinación</h2>
        <p>Encuentra aquí el chat de cada pedido listo para coordinar. Abre una conversación para acordar el lugar y la hora de entrega.</p>
      </div>
      <button className="btn-secundario" type="button" onClick={() => cargar(true)} disabled={actualizando || cargando}>
        {actualizando ? 'Actualizando…' : 'Actualizar chats'}
      </button>
    </header>

    <label className="campo coordinaciones-busqueda">Buscar por pedido, persona o producto
      <input type="search" value={busqueda} onChange={evento => setBusqueda(evento.target.value)} placeholder="Ej. 000012, Veliz, cargador" />
    </label>

    {error && <div className="alerta error" role="alert">{error}<button className="btn-secundario" type="button" onClick={() => cargar()}>Reintentar</button></div>}
    {cargando && <p role="status">Cargando chats de coordinación…</p>}
    {!cargando && !error && chats.length === 0 && <div className="coordinaciones-vacio">
      <span className="coordinaciones-vacio-icono" aria-hidden="true">↔</span>
      <h3>Aún no tienes chats de entrega</h3>
      <p>{esVendedor
        ? 'Los pedidos aparecerán aquí cuando el comprador pague por Yape o elija efectivo al entregar.'
        : 'Tus pedidos aparecerán aquí cuando el vendedor confirme el pago por Yape. Si elegiste efectivo, podrás coordinar desde ahora.'}</p>
      <Link className="btn-secundario" to={esVendedor ? '/pedidos-recibidos' : '/pedidos'}>{esVendedor ? 'Ver pedidos recibidos' : 'Ver mis compras'}</Link>
    </div>}
    {!cargando && !error && chats.length > 0 && visibles.length === 0 && <p>No hay chats que coincidan con “{busqueda}”.</p>}

    {!cargando && !error && visibles.length > 0 && <div className="coordinaciones-lista">
      {visibles.map(chat => <article className="coordinacion-card" key={chat.idPedido}>
        <div className="coordinacion-avatar" aria-hidden="true">{(chat.nombreContacto || '?').trim().charAt(0).toUpperCase()}</div>
        <div className="coordinacion-info">
          <div className="coordinacion-titulo">
            <div><h3>{chat.nombreContacto || (esVendedor ? 'Comprador' : 'Vendedor')}</h3>
              <span>Pedido N.º {numeroPedidoVisible(chat.idPedido)}</span></div>
            <span className="coordinacion-estado" data-estado={chat.estadoPago}>{pagoVisible(chat.estadoPago)}</span>
          </div>
          <p className="coordinacion-productos">{(chat.productos || []).join(' · ') || 'Productos del pedido'} · S/ {Number(chat.total || 0).toFixed(2)}</p>
          <p className="coordinacion-preview">{chat.ultimoMensaje
            ? <><strong>{chat.mensajePropio ? 'Tú: ' : ''}</strong>{chat.ultimoMensaje}</>
            : 'Aún no hay mensajes. Inicia la coordinación del encuentro.'}</p>
          <small>{chat.fechaUltimoMensaje ? fechaChat(chat.fechaUltimoMensaje) : 'Chat disponible'}</small>
        </div>
        <Link className="btn-primario coordinacion-abrir" to={`/entrega/${chat.idPedido}`}>Abrir chat</Link>
      </article>)}
    </div>}
  </section>
}
