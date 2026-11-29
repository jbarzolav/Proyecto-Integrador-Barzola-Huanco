import { useEffect, useRef, useState } from 'react'
import { Link } from 'react-router-dom'
import { guardarSesion, leerSesion } from '../api/sesion.js'
import {
  actualizarPerfil,
  actualizarFotoPerfil,
  obtenerPerfil,
  urlFotoPerfil,
  activarCuentaVendedor,
  obtenerNumeroYape,
  actualizarNumeroYape,
} from '../api/auth.js'
import { mensajeErrorApi } from '../utils/erroresApi.js'
import { obtenerMisProductos } from '../api/productos.js'
import { listarUmbralesStock } from '../api/umbralesStock.js'

/**
 * HU 27 - Visualizar perfil del usuario.
 *
 * Consume GET /api/usuarios/me, requiere sesión válida, muestra solo datos
 * autorizados (sin contraseñas ni hashes). Incluye avatar predeterminado.
 *
 * HU 28 - Modo edición de los campos personales habilitados (nombre, correo,
 * teléfono) con validación local, Guardar/Cancelary refresco con el backend.
 */

const CORREO_REGEX = /^[^\s@]+@[^\s@]+\.[^\s@]+$/
const TELEFONO_REGEX = /^\+?[0-9][0-9 \-]{5,17}[0-9]$/

export default function Perfil() {
  const [perfil, setPerfil] = useState(null)
  const [cargando, setCargando] = useState(true)
  const [error, setError] = useState('')

  // HU 28 - estado de la edición de datos personales
  const [editando, setEditando] = useState(false)
  const [borrador, setBorrador] = useState({ nombre: '', correo: '', telefono: '' })
  const [erroresCampo, setErroresCampo] = useState({})
  const [guardando, setGuardando] = useState(false)
  const [aviso, setAviso] = useState(null)
  const [formularioVendedor, setFormularioVendedor] = useState(false)
  const [datosVendedor, setDatosVendedor] = useState({ nombreComercial: '', descripcion: '', telefono: '', numeroYape: '' })
  const [confirmarYape, setConfirmarYape] = useState(false)
  const [erroresVendedor, setErroresVendedor] = useState({})
  const [activandoVendedor, setActivandoVendedor] = useState(false)
  const [rolSesion, setRolSesion] = useState(() => leerSesion()?.rol)
  const [numeroYapeActual, setNumeroYapeActual] = useState('')
  const [numeroYapeBorrador, setNumeroYapeBorrador] = useState('')
  const [guardandoYape, setGuardandoYape] = useState(false)
  const [resumenTienda, setResumenTienda] = useState(null)
  // HU 30 - selección temporal y vista previa de foto de perfil.
  const [fotoSeleccionada, setFotoSeleccionada] = useState(null)
  const [subiendoFoto, setSubiendoFoto] = useState(false)
  const [avisoFoto, setAvisoFoto] = useState('')
  const [previsualizacion, setPrevisualizacion] = useState('')
  const selectorFoto = useRef(null)

  useEffect(() => {
    if (!fotoSeleccionada) { setPrevisualizacion(''); return undefined }
    const url = URL.createObjectURL(fotoSeleccionada)
    setPrevisualizacion(url)
    return () => URL.revokeObjectURL(url)
  }, [fotoSeleccionada])

  function seleccionarFoto(evento) {
    const archivo = evento.target.files?.[0]
    evento.target.value = ''
    setAvisoFoto('')
    if (!archivo) return
    if (!['image/jpeg', 'image/png'].includes(archivo.type)) {
      setAvisoFoto('Selecciona una imagen JPG o PNG.')
      return
    }
    if (archivo.size > 2 * 1024 * 1024) {
      setAvisoFoto('La foto no puede superar 2 MB.')
      return
    }
    setFotoSeleccionada(archivo)
  }

  async function guardarFoto() {
    if (!fotoSeleccionada || subiendoFoto) return
    setSubiendoFoto(true)
    setAvisoFoto('')
    try {
      const actualizado = await actualizarFotoPerfil(fotoSeleccionada)
      setPerfil(actualizado)
      setFotoSeleccionada(null)
      setAvisoFoto('Foto de perfil actualizada correctamente.')
    } catch (err) {
      setAvisoFoto(err?.response?.data?.messages?.[0] || 'No se pudo actualizar la foto. Inténtalo de nuevo.')
    } finally {
      setSubiendoFoto(false)
    }
  }

  async function cargarPerfil() {
    try {
      setCargando(true)
      setError('')
      const datos = await obtenerPerfil()
      setPerfil(datos)
      return datos
    } catch (e) {
      if (e?.response?.status === 401) {
        setError('Tu sesión ha vencido o es inválida. Inicia sesión nuevamente.')
      } else if (e?.response?.status === 403) {
        setError('No tienes permiso para ver tu perfil.')
      } else if (e?.request) {
        setError('No se pudo conectar con el servidor.')
      } else {
        setError('No se pudo cargar el perfil.')
      }
      return null
    } finally {
      setCargando(false)
    }
  }

  useEffect(() => {
    cargarPerfil()
  }, [])

  useEffect(() => {
    if (rolSesion !== 'VENDEDOR') return
    obtenerNumeroYape().then(datos => {
      const numero = datos?.numero || ''
      setNumeroYapeActual(numero)
      setNumeroYapeBorrador(numero)
    }).catch(() => {
      setNumeroYapeActual('')
      setNumeroYapeBorrador('')
    })
  }, [rolSesion])

  useEffect(() => {
    if (rolSesion !== 'VENDEDOR') return undefined
    let vigente = true
    Promise.all([obtenerMisProductos(), listarUmbralesStock()])
      .then(([productos, umbrales]) => {
        if (!vigente) return
        setResumenTienda({
          publicaciones: productos.length,
          disponibles: productos.filter(producto => producto.estado === 'DISPONIBLE' && producto.stock > 0).length,
          unidades: productos.filter(producto => producto.estado === 'DISPONIBLE').reduce((total, producto) => total + Number(producto.stock || 0), 0),
          stockBajo: umbrales.filter(umbral => umbral.stockBajo).length,
        })
      })
      .catch(() => { if (vigente) setResumenTienda(null) })
    return () => { vigente = false }
  }, [rolSesion])

  // HU 28 - entrar en modo edición con una copia de los datos actuales.
  function iniciarEdicion() {
    setBorrador({
      nombre: perfil?.nombre ?? '',
      correo: perfil?.correo ?? '',
      telefono: perfil?.telefono ?? '',
    })
    setErroresCampo({})
    setAviso(null)
    setEditando(true)
  }

  // HU 28 - Cancelar restaura la vista con los datos previos (sin persistir nada).
  function cancelarEdicion() {
    setEditando(false)
    setErroresCampo({})
    setAviso(null)
  }

  function cambiarBorrador(campo, valor) {
    setBorrador((prev) => ({ ...prev, [campo]: valor }))
    setErroresCampo((prev) => {
      if (!prev[campo]) return prev
      const nuevo = { ...prev }
      delete nuevo[campo]
      return nuevo
    })
  }

  // HU 28 - validación local antes de llamar al backend.
  function validarBorrador() {
    const errs = {}
    if (!borrador.nombre.trim()) {
      errs.nombre = 'El nombre es obligatorio'
    } else if (borrador.nombre.trim().length > 100) {
      errs.nombre = 'El nombre no puede superar 100 caracteres'
    }
    if (!borrador.correo.trim()) {
      errs.correo = 'El correo es obligatorio'
    } else if (!CORREO_REGEX.test(borrador.correo.trim())) {
      errs.correo = 'El correo debe tener un formato válido'
    }
    if (borrador.telefono.trim() && !TELEFONO_REGEX.test(borrador.telefono.trim())) {
      errs.telefono = 'El teléfono debe contener entre 7 y 15 dígitos (se permite +, espacios y guiones)'
    }
    return errs
  }

  // HU 28 - guardar: PATCH con solo los campos habilitados y refresco del perfil.
  async function guardarCambios(e) {
    e.preventDefault()
    const errs = validarBorrador()
    setErroresCampo(errs)
    setAviso(null)
    if (Object.keys(errs).length > 0) return

    setGuardando(true)
    try {
      const actualizado = await actualizarPerfil({
        nombre: borrador.nombre.trim(),
        correo: borrador.correo.trim(),
        telefono: borrador.telefono.trim(),
      })
      setPerfil(actualizado)
      setEditando(false)
      setAviso({ tipo: 'exito', texto: 'Datos actualizados correctamente.' })
      // El encabezado usa el nombre actualizado de la sesión.
      const sesion = leerSesion()
      if (sesion && (sesion.correo !== actualizado.correo || sesion.nombre !== actualizado.nombre)) {
        guardarSesion({ ...sesion, correo: actualizado.correo, nombre: actualizado.nombre })
      }
    } catch (err) {
      const estado = err?.response?.status
      if (estado === 409) {
        setErroresCampo({ correo: 'El correo ya está registrado por otra cuenta' })
      } else if (estado === 400) {
        setAviso({ tipo: 'error', texto: 'Revisa los datos ingresados: algunos campos son inválidos.' })
      } else if (estado === 401) {
        setAviso({ tipo: 'error', texto: 'Tu sesión ha vencido o es inválida. Inicia sesión nuevamente.' })
      } else if (err?.request) {
        setAviso({ tipo: 'error', texto: 'No se pudo conectar con el servidor.' })
      } else {
        setAviso({ tipo: 'error', texto: 'No se pudo actualizar el perfil.' })
      }
    } finally {
      setGuardando(false)
    }
  }

  function editarDatoVendedor(campo, valor) {
    setDatosVendedor(actual => ({ ...actual, [campo]: valor }))
    setErroresVendedor(actual => ({ ...actual, [campo]: '' }))
    setAviso(null)
  }

  async function activarVenta(e) {
    e.preventDefault()
    const errores = {}
    if (!datosVendedor.nombreComercial.trim()) errores.nombreComercial = 'Escribe el nombre de tu tienda.'
    if (!datosVendedor.descripcion.trim()) errores.descripcion = 'Describe brevemente qué venderás.'
    if (!/^9\d{8}$/.test(datosVendedor.telefono.trim())) errores.telefono = 'Ingresa un celular peruano de 9 dígitos.'
    if (!/^9\d{8}$/.test(datosVendedor.numeroYape.trim())) errores.numeroYape = 'Ingresa un celular peruano de 9 dígitos.'
    if (!confirmarYape) errores.confirmarYape = 'Confirma que el número puede recibir pagos por Yape.'
    setErroresVendedor(errores)
    setAviso(null)
    if (Object.keys(errores).length) return

    setActivandoVendedor(true)
    try {
      const resultado = await activarCuentaVendedor({ ...datosVendedor, confirmarNumeroYape: confirmarYape })
      const sesion = leerSesion()
      if (sesion) guardarSesion({ ...sesion, rol: resultado.rol, permisos: resultado.permisos })
      setRolSesion(resultado.rol)
      setNumeroYapeActual(datosVendedor.numeroYape)
      setNumeroYapeBorrador(datosVendedor.numeroYape)
      await cargarPerfil()
      setFormularioVendedor(false)
      setAviso({ tipo: 'exito', texto: '¡Listo! Ya puedes comprar y vender con esta misma cuenta.' })
    } catch (err) {
      const mensaje = err?.response?.data?.messages?.[0]
        || (err?.request ? 'No se pudo conectar con el servidor.' : 'No se pudo activar el perfil de vendedor.')
      setAviso({ tipo: 'error', texto: mensaje })
    } finally {
      setActivandoVendedor(false)
    }
  }

  async function guardarYape(e) {
    e.preventDefault()
    if (!/^9\d{8}$/.test(numeroYapeBorrador.trim())) {
      setAviso({ tipo: 'error', texto: 'El número Yape debe tener 9 dígitos y empezar con 9.' })
      return
    }
    setGuardandoYape(true)
    setAviso(null)
    try {
      const actualizado = await actualizarNumeroYape(numeroYapeBorrador.trim())
      setNumeroYapeActual(actualizado.numero)
      setNumeroYapeBorrador(actualizado.numero)
      setAviso({ tipo: 'exito', texto: 'Número Yape actualizado. Se usará en tus próximos pedidos.' })
    } catch (err) {
      setAviso({ tipo: 'error', texto: mensajeErrorApi(err, 'No se pudo actualizar el número Yape.') })
    } finally {
      setGuardandoYape(false)
    }
  }

  const nombreVisible = perfil?.nombre?.trim() || 'Completa tu perfil'
  const inicial = nombreVisible[0]?.toUpperCase() || 'U'

  return (
    <section className="tarjeta perfil-tarjeta">
      <h2>Mi perfil</h2>

      {cargando && <p>Cargando información...</p>}

      {error && (
        <div className="alerta error" role="alert">
          {error}
        </div>
      )}

      {!cargando && !error && perfil && (
        <div className="perfil-contenido">
          {aviso && (
            <div className={`alerta ${aviso.tipo}`} role="alert">
              {aviso.texto}
            </div>
          )}

          <header className="perfil-encabezado">
            <div className="perfil-avatar" aria-label="Avatar de usuario">
              {(previsualizacion || perfil.fotoUrl) ? (
                <img className="perfil-avatar-foto" src={previsualizacion || urlFotoPerfil(perfil.fotoUrl)} alt="Foto de perfil" />
              ) : inicial}
            </div>
            <div className="perfil-identidad">
              <h3 className="perfil-correo">{nombreVisible}</h3>
              <div className="perfil-foto-controles">
                <input ref={selectorFoto} hidden type="file" accept="image/jpeg,image/png,.jpg,.jpeg,.png"
                  onChange={seleccionarFoto} disabled={subiendoFoto || guardando} />
                {fotoSeleccionada ? (
                  <>
                    <button type="button" className="btn-primario" onClick={guardarFoto} disabled={subiendoFoto || guardando}>
                      {subiendoFoto ? 'Guardando foto…' : 'Guardar foto'}
                    </button>
                    <button type="button" className="btn-secundario" disabled={subiendoFoto}
                      onClick={() => { setFotoSeleccionada(null); setAvisoFoto('') }}>
                      Descartar foto
                    </button>
                  </>
                ) : (
                  <button type="button" className="btn-secundario" onClick={() => selectorFoto.current?.click()} disabled={guardando}>
                    {perfil.fotoUrl ? 'Cambiar foto' : 'Agregar foto'}
                  </button>
                )}
              </div>
              <small className="perfil-foto-ayuda">JPG o PNG · Hasta 2 MB</small>
            </div>
          </header>
          {avisoFoto && <p className="perfil-foto-aviso" role="status">{avisoFoto}</p>}

          {!editando && (
            <section aria-labelledby="perfil-datos-titulo">
              <div className="perfil-datos-cabecera">
                <h3 id="perfil-datos-titulo">Datos personales</h3>
                <button type="button" className="btn-secundario" onClick={iniciarEdicion}>
                  Editar datos personales
                </button>
              </div>
              <dl className="perfil-datos">
                <div>
                  <dt>Nombre</dt>
                  <dd>{perfil.nombre || 'Agrega tu nombre al perfil'}</dd>
                </div>
                <div>
                  <dt>Correo electrónico</dt>
                  <dd>{perfil.correo}</dd>
                </div>
                <div>
                  <dt>Teléfono</dt>
                  <dd>{perfil.telefono || 'Sin teléfono registrado'}</dd>
                </div>
              </dl>

              {rolSesion === 'CLIENTE' && !formularioVendedor && <section className="perfil-vender-invitacion">
                <div>
                  <h3>¿También quieres vender?</h3>
                  <p>Activa tu tienda en esta cuenta. Seguirás comprando con el mismo perfil y sin volver a iniciar sesión.</p>
                </div>
                <button type="button" className="btn-primario" onClick={() => {
                  setDatosVendedor({ nombreComercial: perfil.nombre || '', descripcion: '', telefono: perfil.telefono || '', numeroYape: perfil.telefono || '' })
                  setConfirmarYape(false)
                  setErroresVendedor({})
                  setFormularioVendedor(true)
                }}>Activar ventas</button>
              </section>}

              {rolSesion === 'VENDEDOR' && <>
                <div className="perfil-vendedor-activo" role="status">
                  <strong>Cuenta de comprador y vendedor</strong>
                  <span>Puedes comprar y vender con esta misma sesión.</span>
                </div>
                {resumenTienda && <section className="perfil-resumen-tienda" aria-label="Resumen de mi tienda">
                  <h3>Mi tienda</h3>
                  <div className="perfil-resumen-tienda-cifras">
                    <span><strong>{resumenTienda.publicaciones}</strong> publicaciones</span>
                    <span><strong>{resumenTienda.disponibles}</strong> disponibles</span>
                    <span><strong>{resumenTienda.unidades}</strong> unidades en stock</span>
                    <span><strong>{resumenTienda.stockBajo}</strong> con stock bajo</span>
                  </div>
                  <div className="perfil-resumen-tienda-enlaces">
                    <Link to="/mis-publicaciones">Ver inventario</Link>
                    <Link to="/consultas">Ver consultas</Link>
                    <Link to="/pedidos-recibidos">Ver pedidos recibidos</Link>
                  </div>
                </section>}
                <form className="perfil-yape-formulario" onSubmit={guardarYape}>
                  <div>
                    <h3>Número para recibir pagos por Yape</h3>
                    <p>Este número se mostrará al comprador al pagar. La confirmación de afiliación depende de ti.</p>
                  </div>
                  <label htmlFor="perfil-yape-actual">Celular afiliado a Yape</label>
                  <div className="perfil-yape-campo">
                    <input id="perfil-yape-actual" type="tel" inputMode="numeric" maxLength={9} value={numeroYapeBorrador}
                      onChange={e => setNumeroYapeBorrador(e.target.value)} disabled={guardandoYape} />
                    <button className="btn-secundario" type="submit" disabled={guardandoYape || numeroYapeBorrador === numeroYapeActual}>
                      {guardandoYape ? 'Guardando…' : 'Guardar número'}
                    </button>
                  </div>
                  <small className="muted">Debe tener 9 dígitos. Cambiarlo afecta los pedidos nuevos; los pedidos existentes conservan su número.</small>
                </form>
              </>}

            </section>
          )}

          {formularioVendedor && rolSesion === 'CLIENTE' && <form className="perfil-formulario perfil-formulario-vendedor" onSubmit={activarVenta} noValidate>
            <h3>Activa tu perfil de vendedor</h3>
            <p>Completa estos datos una sola vez. No necesitas crear otra cuenta.</p>
            <div className="campo">
              <label htmlFor="perfil-nombre-comercial">Nombre de tu tienda *</label>
              <input id="perfil-nombre-comercial" maxLength={80} value={datosVendedor.nombreComercial}
                onChange={e => editarDatoVendedor('nombreComercial', e.target.value)} disabled={activandoVendedor} />
              {erroresVendedor.nombreComercial && <span className="error">{erroresVendedor.nombreComercial}</span>}
            </div>
            <div className="campo">
              <label htmlFor="perfil-descripcion-vendedor">¿Qué venderás? *</label>
              <textarea id="perfil-descripcion-vendedor" maxLength={500} rows={3} value={datosVendedor.descripcion}
                onChange={e => editarDatoVendedor('descripcion', e.target.value)} disabled={activandoVendedor} />
              {erroresVendedor.descripcion && <span className="error">{erroresVendedor.descripcion}</span>}
            </div>
            <div className="campo">
              <label htmlFor="perfil-telefono-vendedor">Celular de contacto *</label>
              <input id="perfil-telefono-vendedor" type="tel" inputMode="numeric" maxLength={9} placeholder="987654321"
                value={datosVendedor.telefono} onChange={e => editarDatoVendedor('telefono', e.target.value)} disabled={activandoVendedor} />
              <small className="muted">Lo usaremos para coordinar pedidos. Puede ser distinto de tu número Yape.</small>
              {erroresVendedor.telefono && <span className="error">{erroresVendedor.telefono}</span>}
            </div>
            <div className="campo">
              <label htmlFor="perfil-numero-yape">Número celular para recibir Yape *</label>
              <input id="perfil-numero-yape" type="tel" inputMode="numeric" maxLength={9} placeholder="987654321"
                value={datosVendedor.numeroYape} onChange={e => editarDatoVendedor('numeroYape', e.target.value)} disabled={activandoVendedor} />
              <small className="muted">Este número se mostrará al comprador al pagar por Yape.</small>
              {erroresVendedor.numeroYape && <span className="error">{erroresVendedor.numeroYape}</span>}
            </div>
            <label className="registro-check registro-check-yape">
              <input type="checkbox" checked={confirmarYape} onChange={e => {
                setConfirmarYape(e.target.checked)
                setErroresVendedor(actual => ({ ...actual, confirmarYape: '' }))
              }} disabled={activandoVendedor} />
              <span>Confirmo que este número está afiliado a Yape y puede recibir pagos.</span>
            </label>
            {erroresVendedor.confirmarYape && <span className="error">{erroresVendedor.confirmarYape}</span>}
            <small className="muted registro-yape-aviso">El sistema guarda tu confirmación, pero no verifica directamente la afiliación con Yape.</small>
            <div className="botones">
              <button type="submit" className="btn-primario" disabled={activandoVendedor}>
                {activandoVendedor ? 'Activando…' : 'Activar y continuar con mi cuenta'}
              </button>
              <button type="button" className="btn-secundario" onClick={() => setFormularioVendedor(false)} disabled={activandoVendedor}>Cancelar</button>
            </div>
          </form>}

          {/* HU 28 - modo edición de los campos personales habilitados */}
          {editando && (
            <form className="perfil-formulario" onSubmit={guardarCambios} noValidate>
              <h3>Editar datos personales</h3>

              <div className="campo">
                <label htmlFor="perfil-nombre">Nombre</label>
                <input
                  id="perfil-nombre"
                  autoComplete="name"
                  type="text"
                  value={borrador.nombre}
                  onChange={(e) => cambiarBorrador('nombre', e.target.value)}
                  disabled={guardando}
                  aria-invalid={!!erroresCampo.nombre}
                />
                {erroresCampo.nombre && (
                  <span className="error" role="alert">{erroresCampo.nombre}</span>
                )}
              </div>

              <div className="campo">
                <label htmlFor="perfil-correo-input">Correo electrónico</label>
                <input
                  id="perfil-correo-input"
                  autoComplete="email"
                  type="email"
                  value={borrador.correo}
                  onChange={(e) => cambiarBorrador('correo', e.target.value)}
                  disabled={guardando}
                  aria-invalid={!!erroresCampo.correo}
                />
                {erroresCampo.correo && (
                  <span className="error" role="alert">{erroresCampo.correo}</span>
                )}
              </div>

              <div className="campo">
                <label htmlFor="perfil-telefono">Teléfono (opcional)</label>
                <input
                  id="perfil-telefono"
                  autoComplete="tel"
                  type="tel"
                  value={borrador.telefono}
                  onChange={(e) => cambiarBorrador('telefono', e.target.value)}
                  disabled={guardando}
                  aria-invalid={!!erroresCampo.telefono}
                />
                {erroresCampo.telefono && (
                  <span className="error" role="alert">{erroresCampo.telefono}</span>
                )}
              </div>

              <div className="botones">
                <button type="submit" className="btn-primario" disabled={guardando || subiendoFoto}>
                  {guardando ? 'Guardando...' : 'Guardar cambios'}
                </button>
                <button
                  type="button"
                  className="btn-secundario"
                  onClick={cancelarEdicion}
                  disabled={guardando}
                >
                  Cancelar
                </button>
              </div>
            </form>
          )}

        </div>
      )}

      {!cargando && !error && !perfil && (
        <div className="alerta error" role="alert">
          No se pudo recuperar la información del perfil.
        </div>
      )}
    </section>
  )
}
