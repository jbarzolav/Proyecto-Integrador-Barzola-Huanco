import { useCallback, useEffect, useMemo, useRef, useState } from 'react'
import { Link } from 'react-router-dom'
import { listarChatsEntrega } from '../api/pagos.js'
import { leerSesion } from '../api/sesion.js'
import { estadoPedidoVisible, numeroPedidoVisible } from '../utils/formatoPedidos.js'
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
  const [estadoFiltro, setEstadoFiltro] = useState('')
  const [periodo, setPeriodo] = useState('')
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
    const diasPeriodo = Number(periodo)
    const fechaLimite = diasPeriodo ? new Date(Date.now() - diasPeriodo * 24 * 60 * 60 * 1000) : null
    return chats.filter(chat => {
      const coincideBusqueda = !termino || [chat.nombreContacto, numeroPedidoVisible(chat.idPedido), ...(chat.productos || [])]
        .some(valor => String(valor || '').toLocaleLowerCase('es').includes(termino))
      const fechaPedido = chat.fechaPedido ? new Date(chat.fechaPedido) : null
      const coincideEstado = !estadoFiltro || chat.estadoPago === estadoFiltro
      const coincidePeriodo = !fechaLimite || (fechaPedido && !Number.isNaN(fechaPedido.getTime()) && fechaPedido >= fechaLimite)
      return coincideBusqueda && coincideEstado && coincidePeriodo
    })
  }, [busqueda, chats, estadoFiltro, periodo])

  function limpiarFiltros() {
    setBusqueda('')
    setEstadoFiltro('')
    setPeriodo('')
  }

  const filtrosActivos = [busqueda, estadoFiltro, periodo].filter(Boolean).length
  const hayFiltrosActivos = filtrosActivos > 0
  const esVendedor = sesion?.rol === 'VENDEDOR'
  return <section className="tarjeta coordinaciones">
    <header className="coordinaciones-cabecera">
      <div>
        <p className="checkout-vendedor-etiqueta">Pedidos y encuentros</p>
        <h2>Coordinación</h2>
        <p>Encuentra aquí el chat de cada pedido listo para coordinar. Abre una conversación para acordar el lugar y la hora de entrega.</p>
      </div>
      <button className="btn-secundario coordinaciones-actualizar" type="button" onClick={() => cargar(true)} disabled={actualizando || cargando}>
        {actualizando ? 'Actualizando…' : 'Actualizar chats'}
      </button>
    </header>

    {chats.length > 0 && <details className="coordinaciones-filtros-control">
      <summary className="coordinaciones-filtros-toggle">
        <svg viewBox="0 0 24 24" aria-hidden="true"><path d="M4 6h16M7 12h10m-7 6h4" /><circle cx="8" cy="6" r="2" /><circle cx="15" cy="12" r="2" /><circle cx="12" cy="18" r="2" /></svg>
        <span>Filtros</span>
        {hayFiltrosActivos && <span className="coordinaciones-filtros-cuenta">{filtrosActivos}</span>}
        <svg className="coordinaciones-filtros-flecha" viewBox="0 0 24 24" aria-hidden="true"><path d="m6 9 6 6 6-6" /></svg>
      </summary>
      <div className="coordinaciones-filtros">
        <label className="campo coordinaciones-busqueda">Buscar pedido, persona o producto
          <input type="search" value={busqueda} placeholder="Número, persona o producto" onChange={evento => setBusqueda(evento.target.value)} />
        </label>
        <label className="campo">Estado del pago
          <select value={estadoFiltro} onChange={evento => setEstadoFiltro(evento.target.value)}>
            <option value="">Todos</option>
            <option value="PAGADO">Pago confirmado</option>
            <option value="PENDIENTE_EFECTIVO">Efectivo al entregar</option>
          </select>
        </label>
        <label className="campo">Período
          <select value={periodo} onChange={evento => setPeriodo(evento.target.value)}>
            <option value="">Todo el tiempo</option>
            <option value="7">Última semana</option>
            <option value="30">Último mes</option>
            <option value="365">Último año</option>
          </select>
        </label>
        {hayFiltrosActivos && <button className="btn-secundario coordinaciones-limpiar" type="button"
          onClick={limpiarFiltros}>Limpiar filtros</button>}
      </div>
    </details>}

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
    {!cargando && !error && chats.length > 0 && visibles.length === 0 && <div className="coordinaciones-vacio">
      <h3>No hay chats que coincidan con los filtros</h3>
      <p>Prueba con otro pedido, persona, producto, estado o rango de fechas.</p>
      <button className="btn-secundario" type="button" onClick={limpiarFiltros}>Limpiar filtros</button>
    </div>}

    {!cargando && !error && visibles.length > 0 && <div className="coordinaciones-lista">
      {visibles.map(chat => <article className="coordinacion-card" key={chat.idPedido}>
        <div className="coordinacion-avatar" aria-hidden="true">{(chat.nombreContacto || '?').trim().charAt(0).toUpperCase()}</div>
        <div className="coordinacion-info">
          <div className="coordinacion-titulo">
            <div className="coordinacion-contacto"><h3>{chat.nombreContacto || (esVendedor ? 'Comprador' : 'Vendedor')}</h3>
              <span className="coordinacion-rol">{esVendedor ? 'Cliente' : 'Vendedor'}</span>
              <span>Pedido N.º {numeroPedidoVisible(chat.idPedido)}</span></div>
            <span className="coordinacion-estado" data-estado={chat.estadoPago}>{pagoVisible(chat.estadoPago)}</span>
          </div>
          <p className="coordinacion-productos">{(chat.productos || []).join(' · ') || 'Productos del pedido'} · S/ {Number(chat.total || 0).toFixed(2)}</p>
          <p className="coordinacion-preview">{chat.ultimoMensaje
            ? <><strong>{chat.mensajePropio ? 'Tú: ' : ''}</strong>{chat.ultimoMensaje}</>
            : 'Aún no hay mensajes. Inicia la coordinación del encuentro.'}</p>
          <small>{chat.fechaUltimoMensaje ? fechaChat(chat.fechaUltimoMensaje) : 'Chat disponible'}</small>
        </div>
        <Link className="btn-primario coordinacion-abrir" to={`/entrega/${chat.idPedido}`}>Ver conversación</Link>
      </article>)}
    </div>}
  </section>
}
