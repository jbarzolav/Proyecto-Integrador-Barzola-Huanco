import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { cancelarPedido, consultarEstadoPedido, listarPedidos } from '../api/productos.js'
import { consultarPagoPedido } from '../api/pagos.js'
import ImagenCarrito from './ImagenCarrito.jsx'
import ExperienciaCompra from './ExperienciaCompra.jsx'
import { estadoPedidoVisible, fechaHoraPedidoVisible, numeroPedidoVisible } from '../utils/formatoPedidos.js'

const COMPRAS_POR_PAGINA = 12
const TAMANO_LOTE = 100
const FILTROS_INICIALES = { estado: '', periodo: '', montoMin: '', montoMax: '' }
const ESTADOS_PAGO = {
  PENDIENTE_YAPE: 'Pago por confirmar', PENDIENTE_EFECTIVO: 'Pago pendiente',
  PAGADO: 'Pago confirmado', RECHAZADO: 'Comprobante rechazado',
  REEMBOLSADO: 'Reembolsado', CANCELADO: 'Pago cancelado',
}

function inicioDelPeriodo(periodo) {
  if (!periodo) return ''
  const fecha = new Date()
  fecha.setDate(fecha.getDate() - Number(periodo) + 1)

  const mes = String(fecha.getMonth() + 1).padStart(2, '0')
  const dia = String(fecha.getDate()).padStart(2, '0')
  return `${fecha.getFullYear()}-${mes}-${dia}`
}

export default function Pedidos() {
  const [pedidos, setPedidos] = useState([])
  const [cargando, setCargando] = useState(true)
  const [error, setError] = useState('')
  const [actualizandoId, setActualizandoId] = useState(null)
  const [cancelandoId, setCancelandoId] = useState(null)
  const [mensaje, setMensaje] = useState('')
  const [criterios, setCriterios] = useState(FILTROS_INICIALES)
  const [aplicados, setAplicados] = useState({})
  const [numero, setNumero] = useState('')
  const [pagina, setPagina] = useState(0)
  useEffect(() => {
    let vigente = true
    setCargando(true)
    setError('')

    async function cargar() {
      try {
        const lista = []
        let lote
        let page = 0
        do {
          lote = await listarPedidos({ ...aplicados, page, size: TAMANO_LOTE })
          if (!vigente) return
          lista.push(...lote)
          page += 1
        } while (lote.length === TAMANO_LOTE)
        setPedidos(lista)
      } catch (e) {
        if (vigente) setError(e?.response?.data?.messages?.[0] || 'No se pudo cargar tu historial.')
      } finally {
        if (vigente) setCargando(false)
      }
    }

    cargar()
    return () => { vigente = false }
  }, [aplicados])

  const termino = numero.trim()
  const resultados = pedidos.filter(pedido => numeroPedidoVisible(pedido.idPedido).includes(termino))
  const filtrosActivos = [termino, criterios.estado, criterios.periodo, criterios.montoMin, criterios.montoMax].filter(Boolean).length
  const totalPaginas = Math.ceil(resultados.length / COMPRAS_POR_PAGINA)
  const inicio = pagina * COMPRAS_POR_PAGINA
  const comprasVisibles = resultados.slice(inicio, inicio + COMPRAS_POR_PAGINA)
  const [pagos, setPagos] = useState({})
  const claveComprasVisibles = comprasVisibles.map(pedido => pedido.idPedido).join(',')

  useEffect(() => {
    let vigente = true
    async function cargarPagos() {
      const pares = await Promise.all(comprasVisibles.map(async pedido => {
        try { return [pedido.idPedido, await consultarPagoPedido(pedido.idPedido)] }
        catch { return [pedido.idPedido, null] }
      }))
      if (vigente) setPagos(actuales => ({ ...actuales, ...Object.fromEntries(pares) }))
    }
    cargarPagos()
    const intervalo = window.setInterval(cargarPagos, 15000)
    return () => { vigente = false; window.clearInterval(intervalo) }
  }, [claveComprasVisibles])

  function aplicarFiltros(evento) {
    evento.preventDefault()
    if ((criterios.montoMin && Number(criterios.montoMin) < 0) || (criterios.montoMax && Number(criterios.montoMax) < 0)
      || (criterios.montoMin && criterios.montoMax && Number(criterios.montoMin) > Number(criterios.montoMax))) {
      setError('Revisa el rango de montos ingresado.')
      return
    }
    setError('')
    const { periodo, ...filtros } = criterios
    if (periodo) filtros.desde = inicioDelPeriodo(periodo)
    setAplicados(filtros)
    setPagina(0)
  }

  function limpiarFiltros() {
    setCriterios(FILTROS_INICIALES)
    setNumero('')
    setAplicados({})
    setPagina(0)
    setError('')
  }

  async function actualizarEstado(idPedido) {
    if (actualizandoId !== null || cancelandoId !== null) return
    try {
      setActualizandoId(idPedido)
      setError('')
      const estado = await consultarEstadoPedido(idPedido)
      setPedidos((lista) => lista.map((pedido) => pedido.idPedido === idPedido
        ? { ...pedido, estado: estado.estado, fechaActualizacion: estado.fechaActualizacion }
        : pedido))
    } catch (e) {
      setError(e?.response?.data?.messages?.[0] || 'No se pudo actualizar el estado del pedido.')
    } finally {
      setActualizandoId(null)
    }
  }

  async function cancelarCompra(pedido) {
    if (pedido.estado !== 'REGISTRADO' || cancelandoId !== null || actualizandoId !== null) return
    if (!window.confirm('¿Cancelar el pedido N.º ' + numeroPedidoVisible(pedido.idPedido) + '?')) return
    setCancelandoId(pedido.idPedido)
    setError('')
    setMensaje('')
    try {
      const respuesta = await cancelarPedido(pedido.idPedido)
      setPedidos((lista) => lista.map((item) => item.idPedido === pedido.idPedido
        ? { ...item, estado: respuesta.estado, fechaActualizacion: respuesta.fechaActualizacion }
        : item))
      setMensaje('Pedido N.º ' + numeroPedidoVisible(pedido.idPedido) + ' cancelado.')
    } catch (e) {
      setError(e?.response?.data?.messages?.[0] || 'No se pudo cancelar el pedido. El estado no se modificó.')
    } finally {
      setCancelandoId(null)
    }
  }

  return <section className="mis-compras">
    <header className="mis-compras-cabecera">
      <h2>Mis compras</h2>
      <Link className="btn-secundario" to="/notificaciones">Ver notificaciones</Link>
    </header>
    <form className="filtros-pedidos mis-compras-filtros" aria-label="Filtrar compras" onSubmit={aplicarFiltros}>
      <details className="pedidos-filtros-control">
        <summary className="pedidos-filtros-toggle">
          <svg viewBox="0 0 24 24" aria-hidden="true"><path d="M4 6h16M7 12h10m-7 6h4" /><circle cx="8" cy="6" r="2" /><circle cx="15" cy="12" r="2" /><circle cx="12" cy="18" r="2" /></svg><span>Filtros</span>
          {filtrosActivos > 0 && <span className="pedidos-filtros-cuenta">{filtrosActivos}</span>}
          <span className="pedidos-filtros-flecha" aria-hidden="true">⌄</span>
        </summary>
        <div className="pedidos-filtros-panel">
          <label className="campo">N.º de pedido
            <input type="search" inputMode="numeric" placeholder="Ej. 000006" value={numero}
              onChange={(e) => { setNumero(e.target.value); setPagina(0) }} />
          </label>
          <label className="campo">Estado
            <select value={criterios.estado} onChange={(e) => setCriterios({ ...criterios, estado: e.target.value })}>
              <option value="">Todos</option><option value="REGISTRADO">Registrado</option>
              <option value="EN_PROCESO">En proceso</option><option value="ENTREGADO">Entregado</option>
              <option value="CANCELADO">Cancelado</option>
            </select>
          </label>
          <label className="campo">Período
            <select value={criterios.periodo} onChange={(e) => setCriterios({ ...criterios, periodo: e.target.value })}>
              <option value="">Todo el tiempo</option>
              <option value="7">Última semana</option>
              <option value="30">Último mes</option>
              <option value="365">Último año</option>
            </select>
          </label>
          <label className="campo">Monto mínimo (S/)
            <input type="number" min="0" step="0.01" value={criterios.montoMin}
              onChange={(e) => setCriterios({ ...criterios, montoMin: e.target.value })} />
          </label>
          <label className="campo">Monto máximo (S/)
            <input type="number" min="0" step="0.01" value={criterios.montoMax}
              onChange={(e) => setCriterios({ ...criterios, montoMax: e.target.value })} />
          </label>
          <div className="pedidos-filtros-acciones">
            <button className="btn-secundario" type="button" onClick={limpiarFiltros}>Limpiar filtros</button>
            <button className="btn-primario" type="submit">Aplicar filtros</button>
          </div>
        </div>
      </details>
    </form>
    {cargando && <p role="status">Cargando historial de compras...</p>}
    {error && <div className="alerta error" role="alert">{error}</div>}
    {mensaje && <div className="alerta exito" role="status">{mensaje}</div>}
    {!cargando && !error && !resultados.length && <p>{termino || Object.values(aplicados).some(Boolean)
      ? 'No hay compras que coincidan con los filtros.'
      : 'Aún no tienes compras registradas.'}</p>}
    {!cargando && !error && comprasVisibles.map((pedido) => <article className="tarjeta pedido-historial" key={pedido.idPedido}>
      <header className="mis-compras-cabecera">
        <div>
          <h3>N.º de pedido: {numeroPedidoVisible(pedido.idPedido)}</h3>
          <p>{fechaHoraPedidoVisible(pedido.fecha)}</p>
        </div>
        <span className="compra-estado" data-estado={pedido.estado}>
          {estadoPedidoVisible(pedido.estado)}
        </span>
        {pagos[pedido.idPedido]?.estadoPago && <span className="compra-estado" data-estado={pagos[pedido.idPedido].estadoPago}>
          {ESTADOS_PAGO[pagos[pedido.idPedido].estadoPago] || pagos[pedido.idPedido].estadoPago}
        </span>}
      </header>
      {pedido.detalles?.length > 0 && <ul className="pedido-recibido-productos" aria-label="Productos comprados">
        {pedido.detalles.map((producto, indice) => <li key={indice}>
          <span className="pedido-producto">
            {producto.idProducto != null && <ImagenCarrito productoId={producto.idProducto} nombre="" />}
            <span><strong>{producto.nombreProducto}</strong> <small>× {producto.cantidad}</small></span>
          </span>
        </li>)}
      </ul>}
      <p className="compra-total">Total <strong>S/ {Number(pedido.total).toFixed(2)}</strong></p>
      {pedido.fechaActualizacion && <p>Última actualización: {fechaHoraPedidoVisible(pedido.fechaActualizacion)}</p>}
      <div className="compra-acciones">
        <Link className="btn-primario" to={`/pedidos/${pedido.idPedido}`}>Ver detalle</Link>
        <button className="btn-secundario" type="button" disabled={actualizandoId !== null || cancelandoId !== null}
          onClick={() => actualizarEstado(pedido.idPedido)}>
          {actualizandoId === pedido.idPedido ? 'Actualizando...' : 'Actualizar estado'}
        </button>
        {pedido.estado === 'REGISTRADO' && <button className="btn-secundario" type="button"
          disabled={cancelandoId !== null || actualizandoId !== null}
          onClick={() => cancelarCompra(pedido)}>
          {cancelandoId === pedido.idPedido ? 'Cancelando...' : 'Cancelar pedido'}
        </button>}
      </div>
      {pedido.estado === 'ENTREGADO' && <details className="compra-experiencia">
        <summary>Calificar mi compra</summary>
        <ExperienciaCompra mostrarTitulo={false} pedido={pedido} onActualizado={(actualizado) => setPedidos((lista) => lista.map((item) => item.idPedido === actualizado.idPedido ? actualizado : item))} />
      </details>}
    </article>)}
    {!cargando && !error && totalPaginas > 1 && <nav className="paginacion-pedidos" aria-label="Páginas de compras">
      <button className="btn-secundario" type="button" disabled={pagina === 0 || cargando} onClick={() => setPagina((actual) => actual - 1)}>Anterior</button>
      <span aria-live="polite">Página {pagina + 1} de {totalPaginas}</span>
      <button className="btn-secundario" type="button" disabled={pagina >= totalPaginas - 1 || cargando} onClick={() => setPagina((actual) => actual + 1)}>Siguiente</button>
    </nav>}
  </section>
}
