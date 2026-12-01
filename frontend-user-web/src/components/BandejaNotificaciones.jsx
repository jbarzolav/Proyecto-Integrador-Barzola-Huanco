import { useEffect, useRef, useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { eliminarNotificacion, listarBandeja, marcarNotificacionLeida, marcarTodasComoLeidas } from '../api/notificaciones.js'
import { listarConversaciones } from '../api/conversaciones.js'
import { listarAvisosStockBajo } from '../api/umbralesStock.js'
import { useSesion } from '../api/sesion.js'
import {
  obtenerDetallePedido,
  obtenerProducto,
  obtenerResumenCalificacionesVendedor,
  urlImagen,
} from '../api/productos.js'
import { obtenerResumenEntregaPedido } from '../api/pagos.js'
import { fechaHoraPedidoVisible, resumenNotificacionVisible } from '../utils/formatoPedidos.js'

/** HU 53 - Bandeja unificada de avisos con filtros combinables y paginación. */
const OPCIONES_TIPO = [
  { valor: '', etiqueta: 'Todas las categorías' },
  { valor: 'COMPRA', etiqueta: 'Compras' },
  { valor: 'CONSULTA', etiqueta: 'Consultas' },
  { valor: 'ENCUENTRO', etiqueta: 'Coordinación' },
  { valor: 'STOCK', etiqueta: 'Stock' },
]

const ACCIONES_POR_TIPO = {
  NUEVO_MENSAJE: 'Abrir conversación',
  NUEVO_ENCUENTRO: 'Ver coordinación',
  CAMBIO_ESTADO_PEDIDO: 'Ver compra',
  NUEVA_COMPRA: 'Ver compra',
  STOCK_BAJO: 'Ver producto',
}

const OPCIONES_ESTADO = [
  { valor: '', etiqueta: 'Todas' },
  { valor: 'PENDIENTE', etiqueta: 'Sin leer' },
  { valor: 'LEIDA', etiqueta: 'Leídas' },
]

const OPCIONES_FECHA = [
  { valor: '', etiqueta: 'Todas las fechas' },
  { valor: 'hoy', etiqueta: 'Hoy' },
  { valor: '7', etiqueta: 'Últimos 7 días' },
  { valor: '30', etiqueta: 'Últimos 30 días' },
]

/** Convierte el preset en un rango desde/hasta en formato AAAA-MM-DD. */
function rangoFechas(preset) {
  if (!preset) return {}
  const hoy = new Date()
  const inicio = preset === 'hoy'
    ? hoy
    : new Date(hoy.getTime() - (Number(preset) - 1) * 86400000)
  const formato = (fecha) => `${fecha.getFullYear()}-${String(fecha.getMonth() + 1).padStart(2, '0')}-${String(fecha.getDate()).padStart(2, '0')}`
  return { desde: formato(inicio), hasta: formato(hoy) }
}

export default function BandejaNotificaciones() {
  const navegar = useNavigate()
  const sesion = useSesion()
  const [tipo, setTipo] = useState('')
  const [estado, setEstado] = useState('')
  const [fecha, setFecha] = useState('')
  const [pagina, setPagina] = useState(0)
  const [version, setVersion] = useState(0)
  const [productosAvisos, setProductosAvisos] = useState({})
  const [bandeja, setBandeja] = useState({
    notificaciones: [], pagina: 0, tamano: 20, totalElementos: 0,
    totalPaginas: 0, tieneSiguiente: false, pendientes: 0,
  })
  const [cargando, setCargando] = useState(true)
  const [error, setError] = useState('')
  const [accionando, setAccionando] = useState(null)
  const refrescoAutomatico = useRef(false)

  useEffect(() => {
    const intervalo = window.setInterval(() => {
      refrescoAutomatico.current = true
      setVersion(valor => valor + 1)
    }, 15000)
    return () => window.clearInterval(intervalo)
  }, [])

  useEffect(() => {
    let vigente = true
    const silencioso = refrescoAutomatico.current
    refrescoAutomatico.current = false
    if (!silencioso) setCargando(true)
    setError('')
    const sincronizarAvisosStock = sesion?.rol === 'VENDEDOR'
      ? listarAvisosStockBajo().catch(() => [])
      : Promise.resolve()
    sincronizarAvisosStock
      .then(() => listarBandeja({ tipo, estado, ...rangoFechas(fecha), page: pagina }))
      .then(async (data) => {
        if (!vigente) return
        setBandeja(data)
        const avisos = data.notificaciones || []
        const conversacionesNecesarias = avisos.some(aviso => aviso.tipo === 'NUEVO_MENSAJE' && !aviso.productoId)
        let conversaciones = []
        if (conversacionesNecesarias) {
          try { conversaciones = await listarConversaciones() } catch { /* Las notificaciones siguen disponibles sin miniaturas. */ }
        }
        const resumenesPedido = new Map()
        const detallesPedido = new Map()
        const detallesProducto = new Map()
        const vendedores = new Map()
        const productos = await Promise.all(avisos.map(async aviso => {
          let producto = aviso.productoImagenUrl
            ? { imagen: urlImagen(aviso.productoImagenUrl) }
            : null
          let productoId = aviso.productoId
          if (aviso.tipo === 'NUEVO_MENSAJE') {
            const conversacion = conversaciones.find(item => String(item.idConversacion) === String(aviso.idConversacion))
            if (conversacion) {
              productoId ||= conversacion.productoId
              producto = {
                nombre: conversacion.productoNombre,
                imagen: urlImagen(conversacion.productoImagenUrl),
              }
            }
          }
          if (!productoId && aviso.idPedido) {
            if (!resumenesPedido.has(aviso.idPedido)) {
              resumenesPedido.set(aviso.idPedido, obtenerResumenEntregaPedido(aviso.idPedido).catch(() => null))
            }
            const resumen = await resumenesPedido.get(aviso.idPedido)
            let linea = resumen?.lineas?.[0]
            if (!linea) {
              if (!detallesPedido.has(aviso.idPedido)) {
                detallesPedido.set(aviso.idPedido, obtenerDetallePedido(aviso.idPedido).catch(() => null))
              }
              linea = (await detallesPedido.get(aviso.idPedido))?.detalles?.[0]
              if (linea?.nombreProducto) producto = { ...producto, nombre: linea.nombreProducto }
            }
            productoId = linea?.productoId ?? linea?.idProducto
          }
          if (!productoId) return [aviso.idNotificacion, producto ? { ...producto, productoId: null } : null]
          if (!producto?.nombre || !producto?.imagen) {
            if (!detallesProducto.has(productoId)) {
              detallesProducto.set(productoId, obtenerProducto(productoId).catch(() => null))
            }
            const detalle = await detallesProducto.get(productoId)
            if (!detalle) return [aviso.idNotificacion, producto ? { ...producto, productoId } : null]
            let vendedorNombre = ''
            if (detalle.vendedorId != null) {
              if (!vendedores.has(detalle.vendedorId)) {
                vendedores.set(detalle.vendedorId,
                  obtenerResumenCalificacionesVendedor(detalle.vendedorId).catch(() => null))
              }
              const vendedor = await vendedores.get(detalle.vendedorId)
              vendedorNombre = vendedor?.nombreComercial?.trim() || vendedor?.nombre?.trim() || ''
            }
            producto = {
              nombre: producto?.nombre || detalle.nombre,
              imagen: producto?.imagen || urlImagen(detalle.imagenUrl),
              vendedorNombre,
            }
          }
          return [aviso.idNotificacion, { ...producto, productoId }]
        }))
        if (vigente) setProductosAvisos(Object.fromEntries(productos))
      })
      .catch((err) => { if (vigente) setError(err?.response?.data?.messages?.[0] || 'No se pudieron cargar las notificaciones.') })
      .finally(() => { if (vigente) setCargando(false) })
    return () => { vigente = false }
  }, [tipo, estado, fecha, pagina, version, sesion?.rol])

  // Cambiar un filtro vuelve a la primera página (HU 53).
  function cambiarFiltro(setter) {
    return (evento) => { setter(evento.target.value); setPagina(0) }
  }

  const hayFiltrosActivos = Boolean(tipo || estado || fecha)

  function limpiarFiltros() {
    setTipo('')
    setEstado('')
    setFecha('')
    setPagina(0)
  }

  async function marcarLeida(aviso, destino) {
    if (accionando) return
    try {
      setAccionando(aviso.idNotificacion)
      setError('')
      await marcarNotificacionLeida(aviso.idNotificacion)
      if (destino) navegar(destino)
      else setVersion((valor) => valor + 1)
    } catch (err) {
      setError(err?.response?.data?.messages?.[0] || 'No se pudo marcar la notificación como leída.')
    } finally {
      setAccionando(null)
    }
  }

  function abrirDetalle(evento, aviso, destino = aviso.enlace) {
    if (evento.defaultPrevented || evento.button !== 0 || evento.metaKey || evento.ctrlKey
      || evento.shiftKey || evento.altKey || aviso.estado !== 'PENDIENTE') return

    evento.preventDefault()
    marcarLeida(aviso, destino)
  }

  async function marcarTodas() {
    if (accionando || !bandeja.pendientes) return
    try {
      setAccionando('todas')
      setError('')
      await marcarTodasComoLeidas()
      setVersion((valor) => valor + 1)
    } catch (err) {
      setError(err?.response?.data?.messages?.[0] || 'No se pudieron marcar las notificaciones como leídas.')
    } finally {
      setAccionando(null)
    }
  }

  async function eliminarAviso(aviso) {
    if (accionando || !window.confirm('¿Eliminar este aviso? El pedido y el producto no se modificarán.')) return
    try {
      setAccionando(aviso.idNotificacion)
      setError('')
      await eliminarNotificacion(aviso.idNotificacion)
      if (notificaciones.length === 1 && pagina > 0) setPagina((actual) => actual - 1)
      else setVersion((actual) => actual + 1)
    } catch (err) {
      setError(err?.response?.data?.messages?.[0] || 'No se pudo eliminar el aviso.')
    } finally {
      setAccionando(null)
    }
  }

  const { notificaciones, pendientes, totalElementos, totalPaginas, tieneSiguiente } = bandeja

  const cantidadAvisos = `${totalElementos} ${totalElementos === 1 ? 'aviso' : 'avisos'}`

  return <section className="bandeja-notificaciones">
    <header className="bandeja-cabecera">
      <div>
        <h2>Notificaciones</h2>
        <p aria-live="polite">{pendientes === 0
          ? 'Estás al día'
          : pendientes === 1 ? '1 aviso sin leer' : `${pendientes} avisos sin leer`}</p>
      </div>
      <button className="btn-secundario" type="button" disabled={accionando !== null || !pendientes}
        onClick={marcarTodas}>
        {accionando === 'todas' ? 'Marcando…' : 'Marcar todas como leídas'}
      </button>
    </header>

    <div className="bandeja-filtro-estado" role="group" aria-label="Estado de lectura">
      {OPCIONES_ESTADO.map(({ valor, etiqueta }) => <button key={valor} className="btn-secundario"
        type="button" aria-pressed={estado === valor}
        onClick={() => { setEstado(valor); setPagina(0) }}>{etiqueta}</button>)}
    </div>

    <div className="bandeja-filtros" role="group" aria-label="Filtrar notificaciones">
      <label>Categoría
        <select value={tipo} onChange={cambiarFiltro(setTipo)}>
          {OPCIONES_TIPO.map((opcion) => <option key={opcion.valor} value={opcion.valor}>{opcion.etiqueta}</option>)}
        </select>
      </label>
      <label>Fecha
        <select value={fecha} onChange={cambiarFiltro(setFecha)}>
          {OPCIONES_FECHA.map((opcion) => <option key={opcion.valor} value={opcion.valor}>{opcion.etiqueta}</option>)}
        </select>
      </label>
      <div className="bandeja-filtros-acciones">
        <button className="btn-secundario" type="button" disabled={cargando}
          onClick={() => setVersion((valor) => valor + 1)}>Actualizar</button>
        {hayFiltrosActivos && <button className="btn-secundario" type="button" onClick={limpiarFiltros}>
          Limpiar filtros
        </button>}
      </div>
    </div>

    {error && <div className="alerta error" role="alert">{error}</div>}
    {cargando && <p role="status">Cargando notificaciones…</p>}
    {!cargando && !error && !notificaciones.length &&
      <p className="bandeja-vacia">{tipo || estado || fecha
        ? 'No hay avisos que coincidan con estos filtros.'
        : 'Todavía no tienes notificaciones.'}</p>}

    {!cargando && notificaciones.length > 0 && <div className="bandeja-lista">
      {notificaciones.map((aviso) => <article className="bandeja-aviso"
        data-pendiente={aviso.estado === 'PENDIENTE'} key={aviso.idNotificacion}>
        {productosAvisos[aviso.idNotificacion]?.imagen && (() => {
          const producto = productosAvisos[aviso.idNotificacion]
          const imagen = <img className="bandeja-producto-imagen" src={producto.imagen}
            alt={producto.nombre || 'Imagen del producto'} loading="lazy"
            onError={() => setProductosAvisos((actuales) => ({
              ...actuales,
              [aviso.idNotificacion]: { ...actuales[aviso.idNotificacion], imagen: null },
            }))} />
          return producto.productoId != null
            ? <Link className="bandeja-producto-imagen-link" to={`/producto/${producto.productoId}`}
              aria-label={`Ver ${producto.nombre || 'producto'}`}
              onClick={evento => abrirDetalle(evento, aviso, `/producto/${producto.productoId}`)}>{imagen}</Link>
            : <div className="bandeja-producto-imagen-link bandeja-producto-imagen-estatica">{imagen}</div>
        })()}
        <div className="bandeja-aviso-texto">
          <p>{resumenNotificacionVisible(aviso)}</p>
          {productosAvisos[aviso.idNotificacion]?.nombre && <div className="bandeja-producto-datos">
            {productosAvisos[aviso.idNotificacion].productoId != null
              ? <Link className="bandeja-producto-nombre" to={`/producto/${productosAvisos[aviso.idNotificacion].productoId}`}
                onClick={evento => abrirDetalle(evento, aviso, `/producto/${productosAvisos[aviso.idNotificacion].productoId}`)}>
                {productosAvisos[aviso.idNotificacion].nombre}
              </Link>
              : <strong className="bandeja-producto-nombre">{productosAvisos[aviso.idNotificacion].nombre}</strong>}
            {productosAvisos[aviso.idNotificacion].vendedorNombre &&
              <span>Vendido por {productosAvisos[aviso.idNotificacion].vendedorNombre}</span>}
          </div>}
          <div className="bandeja-aviso-meta">
            {aviso.estado === 'PENDIENTE' && <span className="bandeja-estado">Sin leer</span>}
            {aviso.estado === 'LEIDA' && <span className="bandeja-estado bandeja-estado-leida">Leída</span>}
            <span>{fechaHoraPedidoVisible(aviso.fecha)}</span>
          </div>
        </div>
        <div className="bandeja-acciones">
          <Link className="btn-secundario bandeja-ver-detalle" to={aviso.enlace}
            onClick={(evento) => abrirDetalle(evento, aviso)}>
            {ACCIONES_POR_TIPO[aviso.tipo] ?? 'Ver detalle'}
          </Link>
          {aviso.estado === 'PENDIENTE' && <button className="btn-secundario bandeja-marcar-leida" type="button"
            aria-label="Marcar como leída" title="Marcar como leída" disabled={accionando !== null}
            onClick={() => marcarLeida(aviso)}>
            <span aria-hidden="true">{accionando === aviso.idNotificacion ? '…' : '✓'}</span>
          </button>}
          <button className="btn-secundario bandeja-eliminar" type="button"
            aria-label="Eliminar notificación" title="Eliminar notificación" disabled={accionando !== null}
            onClick={() => eliminarAviso(aviso)}>
            <svg viewBox="0 0 24 24" aria-hidden="true" focusable="false">
              <path d="M4 7h16M10 11v6m4-6v6M6 7l1 14h10l1-14M9 7V4h6v3" />
            </svg>
          </button>
        </div>
      </article>)}
    </div>}

    {!cargando && !error && totalElementos > 0 && totalPaginas <= 1 && <span>{cantidadAvisos}</span>}
    {totalPaginas > 1 && <nav className="bandeja-paginacion" aria-label="Paginación de notificaciones">
      <button className="btn-secundario" type="button" disabled={cargando || pagina === 0}
        onClick={() => setPagina((valor) => Math.max(0, valor - 1))}>Anterior</button>
      <span>Página {pagina + 1} de {totalPaginas} · {cantidadAvisos}</span>
      <button className="btn-secundario" type="button" disabled={cargando || !tieneSiguiente}
        onClick={() => setPagina((valor) => valor + 1)}>Siguiente</button>
    </nav>}
  </section>
}
