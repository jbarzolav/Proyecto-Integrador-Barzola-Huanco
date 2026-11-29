import CampoTextoAjustable from './CampoTextoAjustable.jsx'
import SelectorFotosProducto from './SelectorFotosProducto.jsx'
import { CATEGORIAS_PRODUCTO } from '../utils/categoriasProducto.js'
import { useState } from 'react'
import { crearProducto, subirImagenesProducto } from '../api/productos.js'
import { usuarioActualId } from '../api/sesion.js'
import { validarProducto } from '../validation/productoValidaciones.js'

const FORM_INICIAL = {
  nombre: '',
  descripcion: '',
  precio: '',
  categoria: '',
  stock: '',
  estado: 'DISPONIBLE',
}

export default function PublicarProducto({ onProductoCreado, onCancelar }) {
  const [formulario, setFormulario] = useState(FORM_INICIAL)
  const [errores, setErrores] = useState({})
  const [mensaje, setMensaje] = useState(null)
  const [cargando, setCargando] = useState(false)
  const [productoPendienteFotos, setProductoPendienteFotos] = useState(null)

  // HU02 - Fotos seleccionadas para la publicación (máximo cinco).
  const [imagenes, setImagenes] = useState([])

  const validar = (datos) => {
    const errs = validarProducto(datos)

    if (errores.imagen && imagenes.length) errs.imagen = errores.imagen
    if (!imagenes.length && !(productoPendienteFotos?.fotosSubidas > 0)) {
      errs.imagen = 'Agrega al menos una foto del producto.'
    }

    return errs
  }

  const handleChange = (e) => {
    const { name, value } = e.target

    setFormulario((prev) => ({
      ...prev,
      [name]: value,
    }))

    setErrores((prev) => {
      if (!prev[name]) return prev

      const nuevo = { ...prev }
      delete nuevo[name]
      return nuevo
    })

    setMensaje(null)
  }

  const handleCancelar = () => {
    setFormulario(FORM_INICIAL)
    setErrores({})
    setMensaje(null)
    setImagenes([])
    setProductoPendienteFotos(null)
    onCancelar?.()
  }

  const handleSubmit = async (e) => {
    e.preventDefault()
    setMensaje(null)

    const errs = validar(formulario)
    setErrores(errs)

    if (Object.keys(errs).length > 0) {
      setMensaje({
        tipo: 'error',
        texto: 'Corrige los campos marcados antes de publicar.',
      })
      return
    }

    const payload = {
      imagenUrl: imagenes[0]?.name ?? '',
      vendedorId: usuarioActualId(), // HU 23 - Vendedor autenticado.
      ...formulario,
      precio: Number(formulario.precio),
      stock: Number(formulario.stock),
    }

    let productoEnProceso = productoPendienteFotos?.producto ?? null
    try {
      setCargando(true)

      // Si una foto falló luego de crear el producto, reintenta sobre ese
      // mismo registro para no publicar duplicados.
      if (!productoEnProceso) {
        productoEnProceso = await crearProducto(payload)
        setProductoPendienteFotos({ producto: productoEnProceso, fotosSubidas: 0 })
      }

      // HU02 - Subir el archivo REAL de la imagen (multipart)
      const productoFinalizado = imagenes.length
        ? await subirImagenesProducto(
          productoEnProceso.id,
          imagenes,
          payload.vendedorId,
          (fotoSubida, productoActualizado) => {
            setImagenes((pendientes) => pendientes.filter((foto) => foto !== fotoSubida))
            productoEnProceso = productoActualizado
            setProductoPendienteFotos((pendiente) => ({
              producto: productoActualizado,
              fotosSubidas: (pendiente?.fotosSubidas ?? 0) + 1,
            }))
          }
        )
        : productoEnProceso

      setMensaje({
        tipo: 'exito',
        texto: `¡Producto y fotos registrados correctamente! (ID ${productoFinalizado.id})`,
      })

      // HU03 - Ofrece el producto recién creado al formulario de edición
      onProductoCreado?.(productoFinalizado)

      setFormulario(FORM_INICIAL)
      setImagenes([])
      setProductoPendienteFotos(null)
      setErrores({})
    } catch (error) {
      if (error.response?.data?.messages) {
        setMensaje({
          tipo: 'error',
          texto: productoEnProceso
            ? `El producto N.º ${productoEnProceso.id} ya fue creado. No se completó la carga de fotos; vuelve a publicar para reintentar solo las pendientes. ${error.response.data.messages.join(' | ')}`
            : error.response.data.messages.join(' | '),
        })
      } else if (error.response) {
        setMensaje({
          tipo: 'error',
          texto: productoEnProceso
            ? `El producto N.º ${productoEnProceso.id} ya fue creado. No se completó la carga de fotos; vuelve a publicar para reintentar solo las pendientes.`
            : `Error ${error.response.status}: no se pudo registrar el producto.`,
        })
      } else {
        setMensaje({
          tipo: 'error',
          texto: productoEnProceso
            ? `El producto N.º ${productoEnProceso.id} ya fue creado. No se completó la carga de fotos; vuelve a publicar para reintentar solo las pendientes.`
            : 'No hay conexión con el backend. Verifica que esté corriendo en el puerto 9000.',
        })
      }
    } finally {
      setCargando(false)
    }
  }

  return (
      <section className="tarjeta">
        <h2>Publicar producto</h2>

        <form onSubmit={handleSubmit} noValidate>

          <div className="campo">
            <label htmlFor="nombre">Nombre *</label>
            <input
                id="nombre"
                name="nombre"
                type="text"
                value={formulario.nombre}
                onChange={handleChange}
                placeholder="Ej. Laptop Lenovo"
            />
            {errores.nombre && (
                <span className="error">{errores.nombre}</span>
            )}
          </div>

          <div className="campo">
            <label htmlFor="descripcion">Descripción *</label>
            <CampoTextoAjustable
                id="descripcion"
                name="descripcion"
                value={formulario.descripcion}
                onChange={handleChange}
                placeholder="Describe el producto"
            />
            {errores.descripcion && (
                <span className="error">{errores.descripcion}</span>
            )}
          </div>

          <div className="fila">

            <div className="campo">
              <label htmlFor="precio">Precio (S/) *</label>
              <input
                  id="precio"
                  name="precio"
                  type="number"
                  step="0.01"
                  min="0"
                  value={formulario.precio}
                  onChange={handleChange}
                  placeholder="0.00"
              />
              {errores.precio && (
                  <span className="error">{errores.precio}</span>
              )}
            </div>

            <div className="campo">
              <label htmlFor="stock">Stock *</label>
              <input
                  id="stock"
                  name="stock"
                  type="number"
                  min="0"
                  value={formulario.stock}
                  onChange={handleChange}
                  placeholder="0"
              />
              {errores.stock && (
                  <span className="error">{errores.stock}</span>
              )}
            </div>

          </div>

          <div className="fila">

            <div className="campo">
              <label htmlFor="categoria">Categoría *</label>
              <select
                  id="categoria"
                  name="categoria"
                  value={formulario.categoria}
                  onChange={handleChange}
              >
                <option value="" disabled>Selecciona una categoría</option>
                {CATEGORIAS_PRODUCTO.map(categoria => (
                  <option key={categoria} value={categoria}>{categoria}</option>
                ))}
              </select>
              {errores.categoria && (
                  <span className="error">{errores.categoria}</span>
              )}
            </div>

            <div className="campo">
              <label htmlFor="estado">Estado</label>
              <select
                  id="estado"
                  name="estado"
                  value={formulario.estado}
                  onChange={handleChange}
              >
                <option value="DISPONIBLE">DISPONIBLE</option>
                <option value="AGOTADO">AGOTADO</option>
                <option value="INACTIVO">INACTIVO</option>
              </select>
            </div>

          </div>

          <div className="campo">
            <SelectorFotosProducto
              imagenes={imagenes}
              onChange={setImagenes}
              id="crear-fotos-producto"
              obligatoria
              error={errores.imagen}
              onError={(texto) => setErrores((prev) => {
                const siguiente = { ...prev }
                if (texto) siguiente.imagen = texto
                else delete siguiente.imagen
                return siguiente
              })}
            />
          </div>

          <div className="botones">
            <button
                type="submit"
                className="btn-primario"
                disabled={cargando}
            >
              {cargando ? 'Publicando…' : 'Publicar'}
            </button>

            <button
                type="button"
                className="btn-secundario"
                onClick={handleCancelar}
                disabled={cargando}
            >
              Cancelar
            </button>
          </div>

        </form>

        {mensaje && (
            <p
                className={
                  mensaje.tipo === 'exito'
                      ? 'alerta exito'
                      : 'alerta error'
                }
                role="status"
            >
              {mensaje.texto}
            </p>
        )}

      </section>
  )
}
