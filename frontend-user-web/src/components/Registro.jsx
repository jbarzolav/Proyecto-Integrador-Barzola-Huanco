import { useRef, useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { login, registrar } from '../api/auth.js'
import { guardarSesion } from '../api/sesion.js'

/**
 * HU 26 - Registro de cuenta.
 *
 * Consume POST /api/auth/registro e inicia sesión tras crear la cuenta.
 * El rol lo asigna siempre el backend y la contraseña no se almacena.
 */
export default function Registro() {
  const [nombre, setNombre] = useState('')
  const [telefono, setTelefono] = useState('')
  const [correo, setCorreo] = useState('')
  const [password, setPassword] = useState('')
  const [confirmacion, setConfirmacion] = useState('')
  const [quieroVender, setQuieroVender] = useState(false)
  const [nombreComercial, setNombreComercial] = useState('')
  const [descripcionVendedor, setDescripcionVendedor] = useState('')
  const [numeroYape, setNumeroYape] = useState('')
  const [confirmarNumeroYape, setConfirmarNumeroYape] = useState(false)
  const [errores, setErrores] = useState({})
  const [mensaje, setMensaje] = useState(null)
  const [cargando, setCargando] = useState(false)

  // Corta el doble envío de forma SÍNCRONA, igual que el login.
  const enviandoRef = useRef(false)
  const navigate = useNavigate()

  // HU 26 - Validación local antes de llamar al backend.
  const validar = () => {
    const errs = {}

    if (!nombre.trim()) {
      errs.nombre = 'El nombre es obligatorio'
    } else if (nombre.trim().length > 100) {
      errs.nombre = 'El nombre no puede superar 100 caracteres'
    }

    if (!telefono.trim()) {
      errs.telefono = 'El teléfono es obligatorio'
    } else if (!/^9\d{8}$/.test(telefono.trim())) {
      errs.telefono = 'Escribe un celular peruano de 9 dígitos que empiece con 9'
    }

    if (!correo.trim()) {
      errs.correo = 'El correo es obligatorio'
    } else if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(correo.trim())) {
      errs.correo = 'El correo debe tener un formato válido'
    }

    if (!password) {
      errs.password = 'La contraseña es obligatoria'
    } else if (password.length < 8) {
      errs.password = 'La contraseña debe tener al menos 8 caracteres'
    } else if (new TextEncoder().encode(password).length > 72) {
      errs.password = 'La contraseña supera el límite de 72 bytes.'
    }

    if (!confirmacion) {
      errs.confirmacion = 'La confirmación de contraseña es obligatoria'
    } else if (password !== confirmacion) {
      errs.confirmacion = 'Las contraseñas no coinciden.'
    }

    if (quieroVender) {
      if (!nombreComercial.trim()) errs.nombreComercial = 'El nombre de tu tienda es obligatorio'
      else if (nombreComercial.trim().length > 80) errs.nombreComercial = 'Máximo 80 caracteres'
      if (!descripcionVendedor.trim()) errs.descripcionVendedor = 'Cuéntanos brevemente qué venderás'
      else if (descripcionVendedor.trim().length > 500) errs.descripcionVendedor = 'Máximo 500 caracteres'
      if (!/^9\d{8}$/.test(numeroYape.trim())) errs.numeroYape = 'El número Yape debe tener 9 dígitos y empezar con 9'
      if (!confirmarNumeroYape) errs.confirmarNumeroYape = 'Confirma que el número puede recibir pagos por Yape'
    }

    return errs
  }

  const handleChange = (setter, campo) => (e) => {
    setter(e.target.value)

    setErrores((prev) => {
      if (!prev[campo]) return prev
      const nuevo = { ...prev }
      delete nuevo[campo]
      return nuevo
    })

    setMensaje(null)
  }

  const handleSubmit = async (e) => {
    e.preventDefault()

    if (enviandoRef.current) return

    const errs = validar()
    setErrores(errs)
    setMensaje(null)

    if (Object.keys(errs).length > 0) {
      return
    }

    enviandoRef.current = true
    setCargando(true)

    let cuentaCreada = false
    try {
      await registrar({
        nombre: nombre.trim(), telefono: telefono.trim(), correo: correo.trim(), password,
        confirmacionPassword: confirmacion, quieroVender,
        ...(quieroVender && {
          nombreComercial: nombreComercial.trim(), descripcionVendedor: descripcionVendedor.trim(),
          numeroYape: numeroYape.trim(), confirmarNumeroYape,
        }),
      })
      cuentaCreada = true
      const sesion = await login(correo.trim(), password)
      guardarSesion({ ...sesion, nombre: nombre.trim() })
      navigate('/')
    } catch (error) {
      if (cuentaCreada) {
        navigate('/login', { state: { mensaje: 'Cuenta creada correctamente. Inicia sesión para continuar.' } })
        return
      }

      const estado = error.response?.status
      const mensajes = error.response?.data?.messages

      if (estado === 409) {
        setMensaje({ tipo: 'error', texto: 'El correo ya está registrado.' })
      } else if (estado === 400) {
        setMensaje({
          tipo: 'error',
          texto: Array.isArray(mensajes) ? mensajes.join(' ') : 'Revisa los datos ingresados.',
        })
      } else {
        setMensaje({
          tipo: 'error',
          texto: 'No hay conexión con el servidor (localhost:9000). Inténtalo de nuevo.',
        })
      }
    } finally {
      enviandoRef.current = false
      setCargando(false)
    }
  }

  return (
    <section className="tarjeta login-tarjeta">
      <h2>Crear cuenta</h2>

      <form onSubmit={handleSubmit} noValidate>
        <div className="campo">
          <label htmlFor="nombre">Nombre completo *</label>
          <input
            id="nombre"
            name="nombre"
            type="text"
            autoComplete="name"
            maxLength={100}
            placeholder="Tu nombre completo"
            value={nombre}
            onChange={handleChange(setNombre, 'nombre')}
          />
          {errores.nombre && <span className="error">{errores.nombre}</span>}
        </div>

        <div className="campo">
          <label htmlFor="telefono">Celular de contacto *</label>
          <input
            id="telefono"
            name="telefono"
            type="tel"
            inputMode="numeric"
            autoComplete="tel-national"
            maxLength={9}
            placeholder="987654321"
            value={telefono}
            onChange={handleChange(setTelefono, 'telefono')}
          />
          <small className="muted">Lo usaremos para coordinar tus pedidos.</small>
          {errores.telefono && <span className="error">{errores.telefono}</span>}
        </div>

        <div className="registro-vender-opcion">
          <label className="registro-check">
            <input type="checkbox" checked={quieroVender} onChange={(e) => {
              setQuieroVender(e.target.checked)
              setNumeroYape(actual => actual || telefono.trim())
              setErrores(actual => ({ ...actual, nombreComercial: undefined, descripcionVendedor: undefined, numeroYape: undefined, confirmarNumeroYape: undefined }))
              setMensaje(null)
            }} />
            <span><strong>También quiero vender</strong><small>Usa esta misma cuenta para comprar y publicar productos.</small></span>
          </label>
        </div>

        {quieroVender && <section className="registro-vendedor-datos" aria-labelledby="registro-vendedor-titulo">
          <h3 id="registro-vendedor-titulo">Configura tu perfil de vendedor</h3>
          <p>Podrás comprar y vender sin cerrar sesión ni abrir otra cuenta.</p>
          <div className="campo">
            <label htmlFor="nombre-comercial">Nombre de tu tienda *</label>
            <input id="nombre-comercial" type="text" maxLength={80} autoComplete="organization"
              placeholder="Ej. TecnoGrecia" value={nombreComercial}
              onChange={handleChange(setNombreComercial, 'nombreComercial')} />
            {errores.nombreComercial && <span className="error">{errores.nombreComercial}</span>}
          </div>
          <div className="campo">
            <label htmlFor="descripcion-vendedor">¿Qué venderás? *</label>
            <textarea id="descripcion-vendedor" maxLength={500} rows={3}
              placeholder="Describe brevemente los productos de tu tienda" value={descripcionVendedor}
              onChange={handleChange(setDescripcionVendedor, 'descripcionVendedor')} />
            {errores.descripcionVendedor && <span className="error">{errores.descripcionVendedor}</span>}
          </div>
          <div className="campo">
            <label htmlFor="numero-yape">Número para recibir pagos por Yape *</label>
            <input id="numero-yape" type="tel" inputMode="numeric" maxLength={9}
              placeholder="987654321" value={numeroYape}
              onChange={handleChange(setNumeroYape, 'numeroYape')} />
            <small className="muted">Puede ser el mismo celular de contacto. Se mostrará al comprador al pagar.</small>
            {errores.numeroYape && <span className="error">{errores.numeroYape}</span>}
          </div>
          <label className="registro-check registro-check-yape">
            <input type="checkbox" checked={confirmarNumeroYape} onChange={(e) => {
              setConfirmarNumeroYape(e.target.checked)
              setErrores(actual => ({ ...actual, confirmarNumeroYape: undefined }))
            }} />
            <span>Confirmo que este número está afiliado a Yape y puede recibir pagos.</span>
          </label>
          {errores.confirmarNumeroYape && <span className="error">{errores.confirmarNumeroYape}</span>}
          <small className="muted registro-yape-aviso">La confirmación la haces tú; el sistema no consulta ni verifica directamente tu cuenta de Yape.</small>
        </section>}

        <div className="campo">
          <label htmlFor="correo">Correo *</label>
          <input
            id="correo"
            name="correo"
            type="email"
            autoComplete="email"
            placeholder="tucorreo@ejemplo.com"
            value={correo}
            onChange={handleChange(setCorreo, 'correo')}
          />
          {errores.correo && <span className="error">{errores.correo}</span>}
        </div>

        <div className="campo">
          <label htmlFor="password">Contraseña *</label>
          <input
            id="password"
            name="password"
            type="password"
            autoComplete="new-password"
            value={password}
            onChange={handleChange(setPassword, 'password')}
          />
          <small className="muted">Mínimo 8 caracteres.</small>
          {errores.password && <span className="error">{errores.password}</span>}
        </div>

        <div className="campo">
          <label htmlFor="confirmacion">Confirmar contraseña *</label>
          <input
            id="confirmacion"
            name="confirmacion"
            type="password"
            autoComplete="new-password"
            value={confirmacion}
            onChange={handleChange(setConfirmacion, 'confirmacion')}
          />
          {errores.confirmacion && <span className="error">{errores.confirmacion}</span>}
        </div>

        <div className="botones">
          <button
            type="submit"
            className="btn-primario"
            disabled={cargando}
          >
            {cargando ? 'Creando cuenta...' : 'Crear cuenta'}
          </button>
        </div>
      </form>

      <p><Link to="/login">Ya tengo una cuenta</Link></p>

      {mensaje && (
        <div
          className={mensaje.tipo === 'exito' ? 'alerta exito' : 'alerta error'}
          role="alert"
        >
          {mensaje.texto}
        </div>
      )}
    </section>
  )
}
