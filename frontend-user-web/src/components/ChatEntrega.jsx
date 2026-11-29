import { useCallback, useEffect, useRef, useState } from 'react'
import { Link, useParams } from 'react-router-dom'
import { abrirEntregaPedido, enviarMensajeEntrega, listarMensajesEntrega, obtenerResumenEntregaPedido } from '../api/pagos.js'
import { obtenerProducto, urlImagen } from '../api/productos.js'
import { leerSesion } from '../api/sesion.js'
import { numeroPedidoVisible } from '../utils/formatoPedidos.js'
import { mensajeErrorApi } from '../utils/erroresApi.js'

function fechaMensajeVisible(valor) {
  if (!valor) return ''
  const fecha = new Date(valor)
  return Number.isNaN(fecha.getTime()) ? '' : new Intl.DateTimeFormat('es-PE', {
    dateStyle: 'short', timeStyle: 'short',
  }).format(fecha)
}

export default function ChatEntrega() {
  const { idPedido } = useParams()
  const sesion = leerSesion()
  const [hilo, setHilo] = useState(null)
  const [productosPedido, setProductosPedido] = useState([])
  const [mensajes, setMensajes] = useState([])
  const [texto, setTexto] = useState('')
  const [cargando, setCargando] = useState(true)
  const [enviando, setEnviando] = useState(false)
  const [error, setError] = useState('')
  const historial = useRef(null)
  const cargaActual = useRef(0)
  const [pedidoCargadoId, setPedidoCargadoId] = useState(null)

  const cargar = useCallback(async (inicial = false) => {
    const idSolicitado = String(idPedido)
    const numeroCarga = inicial ? ++cargaActual.current : cargaActual.current
    try {
      if (inicial) {
        setCargando(true)
        setError('')
        setHilo(null)
        setProductosPedido([])
        setMensajes([])
        setTexto('')
        setPedidoCargadoId(null)
        const [conversacion, resumen] = await Promise.all([
          abrirEntregaPedido(idPedido),
          obtenerResumenEntregaPedido(idPedido),
        ])
        if (numeroCarga !== cargaActual.current) return
        setHilo(conversacion)
        const productos = await Promise.all((resumen.lineas || []).map(async linea => {
          try {
            const producto = await obtenerProducto(linea.productoId)
            return { ...linea, nombre: producto.nombre, imagen: urlImagen(producto.imagenUrl) }
          } catch {
            return { ...linea, nombre: 'Producto del pedido', imagen: null }
          }
        }))
        if (numeroCarga !== cargaActual.current) return
        setProductosPedido(productos)
      }
      const lista = await listarMensajesEntrega(idPedido)
      if (numeroCarga !== cargaActual.current) return
      const recibidos = Array.isArray(lista) ? lista : []
      if (inicial) setMensajes(recibidos)
      else setMensajes(actuales => {
        const porId = new Map(actuales.map(mensaje => [mensaje.id, mensaje]))
        recibidos.forEach(mensaje => porId.set(mensaje.id, mensaje))
        return [...porId.values()].sort((a, b) => new Date(a.fecha) - new Date(b.fecha) || Number(a.id) - Number(b.id))
      })
      if (inicial) setPedidoCargadoId(idSolicitado)
    } catch (err) {
      if (inicial && numeroCarga === cargaActual.current) {
        setError(mensajeErrorApi(err, 'No se pudo abrir el chat de entrega.'))
      }
    } finally {
      if (inicial && numeroCarga === cargaActual.current) setCargando(false)
    }
  }, [idPedido])

  useEffect(() => {
    cargar(true)
    return () => { cargaActual.current += 1 }
  }, [cargar])
  useEffect(() => {
    if (!hilo) return undefined
    const timer = window.setInterval(() => cargar(false), 3000)
    return () => window.clearInterval(timer)
  }, [cargar, hilo])
  useEffect(() => {
    if (historial.current) historial.current.scrollTop = historial.current.scrollHeight
  }, [mensajes])

  async function enviar(evento) {
    evento.preventDefault()
    const mensaje = texto.trim()
    if (!mensaje || enviando) return
    const numeroCarga = cargaActual.current
    setEnviando(true)
    setError('')
    try {
      const creado = await enviarMensajeEntrega(idPedido, mensaje)
      if (numeroCarga !== cargaActual.current) return
      setMensajes(actuales => [...actuales, creado])
      setTexto('')
    } catch (err) {
      if (numeroCarga !== cargaActual.current) return
      setError(mensajeErrorApi(err, 'No se pudo enviar el mensaje.'))
    } finally {
      setEnviando(false)
    }
  }

  const volver = sesion?.rol === 'VENDEDOR' ? `/pedidos-recibidos/${idPedido}` : `/pedidos/${idPedido}`
  const esComprador = hilo && String(sesion?.id) === String(hilo.compradorId)
  const nombreOtro = esComprador
    ? hilo.nombreVendedor : hilo?.nombreComprador
  const rolOtro = esComprador ? 'Vendedor' : 'Cliente'

  if (cargando || (pedidoCargadoId !== String(idPedido) && !error)) return <section className="tarjeta"><p role="status">Abriendo coordinación de entrega…</p></section>
  if (error && !hilo) return <section className="tarjeta">
    <h2>Chat de entrega</h2>
    <div className="alerta error" role="alert">{error}</div>
    <Link className="btn-secundario" to={volver}>Volver al pedido</Link>
  </section>

  return <section className="tarjeta chat-entrega">
    <header className="chat-entrega-cabecera">
      <div><p className="chat-entrega-etiqueta">Coordinación de entrega</p><h2>Pedido N.º {numeroPedidoVisible(idPedido)}</h2>
        <p className="chat-entrega-contacto"><span className="chat-entrega-contacto-icono" aria-hidden="true">{(nombreOtro || 'P').trim().charAt(0).toUpperCase()}</span>
          <span className="chat-entrega-contacto-datos"><small>Estás coordinando con</small><strong>{nombreOtro || 'el otro participante del pedido'}</strong>
            <span className="chat-entrega-rol">{rolOtro}</span></span>
          <span className="chat-entrega-identificador">Pedido N.º {numeroPedidoVisible(idPedido)}</span>
        </p>
      </div>
      <div className="chat-entrega-navegacion">
        <Link className="btn-secundario" to="/coordinacion">Todos los chats</Link>
        <Link className="btn-secundario" to={volver}>Volver al pedido</Link>
      </div>
    </header>
    <p className="chat-entrega-aviso">Este chat está asociado a este pedido y solo está disponible para el comprador y el vendedor.</p>
    {error && <div className="alerta error" role="alert">{error}</div>}
    {productosPedido.length > 0 && <section className="chat-entrega-productos" aria-label="Productos de este pedido">
      <h3>Productos del pedido</h3>
      <ul>{productosPedido.map((producto, indice) => <li key={`${producto.productoId}-${indice}`}>
        <Link className="chat-entrega-producto-enlace" to={`/producto/${producto.productoId}`}>
          {producto.imagen
            ? <img src={producto.imagen} alt={producto.nombre} />
            : <span className="chat-entrega-producto-sin-imagen" aria-hidden="true">Sin imagen</span>}
          <span className="chat-entrega-producto-datos"><strong>{producto.nombre}</strong><small>Cantidad: {producto.cantidad}</small></span>
        </Link>
      </li>)}</ul>
    </section>}
    <div className="chat-entrega-mensajes" ref={historial} aria-live="polite" aria-label="Mensajes de coordinación">
      {mensajes.length === 0 ? <p className="chat-entrega-vacio">Aún no hay mensajes. Coordinen aquí los detalles de la entrega.</p> : mensajes.map((mensaje, indice) => {
        const propio = String(mensaje.autorId) === String(sesion?.id)
        return <article className={`chat-entrega-mensaje${propio ? ' propio' : ''}`} key={mensaje.id ?? `${mensaje.autorId}-${indice}`}>
          <p>{mensaje.texto}</p><time>{propio ? 'Tú' : nombreOtro || 'Participante'} · {fechaMensajeVisible(mensaje.fecha)}</time>
        </article>
      })}
    </div>
    <form className="chat-entrega-form" onSubmit={enviar}>
      <label className="visualmente-oculto" htmlFor="mensaje-entrega">Mensaje</label>
      <textarea id="mensaje-entrega" value={texto} onChange={evento => setTexto(evento.target.value)}
        maxLength={2000} rows={3} placeholder="Escribe un mensaje sobre la entrega…" required />
      <div className="chat-entrega-pie"><span>{texto.length}/2000</span>
        <button className="btn-primario" type="submit" disabled={!texto.trim() || enviando}>
          {enviando ? 'Enviando…' : 'Enviar mensaje'}
        </button>
      </div>
    </form>
  </section>
}
