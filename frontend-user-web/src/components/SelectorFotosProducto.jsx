import { useEffect, useState } from 'react'
import { urlImagen } from '../api/productos.js'

const FORMATOS_PERMITIDOS = new Set(['image/jpeg', 'image/png'])
const EXTENSIONES_PERMITIDAS = new Set(['.jpg', '.jpeg', '.png'])
const TAMANO_MAXIMO_BYTES = 5 * 1024 * 1024

function formatoValido(archivo) {
  const extension = archivo.name.slice(archivo.name.lastIndexOf('.')).toLowerCase()
  return EXTENSIONES_PERMITIDAS.has(extension)
    && (!archivo.type || FORMATOS_PERMITIDOS.has(archivo.type))
}

export default function SelectorFotosProducto({
  id = 'fotos-producto',
  imagenes,
  onChange,
  existentes = [],
  maximo = 10,
  obligatoria = false,
  error,
  onError,
}) {
  const [previews, setPreviews] = useState([])
  const restantes = Math.max(0, maximo - existentes.length - imagenes.length)

  useEffect(() => {
    const urls = imagenes.map((archivo) => URL.createObjectURL(archivo))
    setPreviews(urls)
    return () => urls.forEach((url) => URL.revokeObjectURL(url))
  }, [imagenes])

  function seleccionar(evento) {
    const archivos = Array.from(evento.currentTarget.files || [])
    evento.currentTarget.value = ''
    if (!archivos.length) return

    if (archivos.length > restantes) {
      onError?.(`Puedes agregar como máximo ${maximo} fotos por producto. Te quedan ${restantes} espacios.`)
      return
    }
    if (archivos.some((archivo) => !formatoValido(archivo))) {
      onError?.('Cada foto debe ser JPG o PNG.')
      return
    }
    if (archivos.some((archivo) => archivo.size > TAMANO_MAXIMO_BYTES)) {
      onError?.('Cada foto puede pesar como máximo 5 MB.')
      return
    }

    onError?.('')
    onChange([...imagenes, ...archivos])
  }

  function quitar(indice) {
    onChange(imagenes.filter((_, actual) => actual !== indice))
    onError?.('')
  }

  return (
    <div className="selector-fotos-producto">
      <label htmlFor={id}>
        {obligatoria ? 'Fotos del producto *' : 'Añadir fotos'}
        <span className="selector-fotos-contador">
          {existentes.length + imagenes.length}/{maximo}
        </span>
      </label>
      <p className="selector-fotos-ayuda">Puedes seleccionar varias fotos JPG o PNG a la vez. Máximo {maximo} por producto y 5 MB por foto.</p>
      <input
        id={id}
        type="file"
        accept=".jpg,.jpeg,.png,image/jpeg,image/png"
        multiple
        onChange={seleccionar}
        disabled={restantes === 0}
        aria-describedby={error ? `${id}-error` : undefined}
      />
      {error && <span id={`${id}-error`} className="error" role="alert">{error}</span>}

      {(existentes.length > 0 || imagenes.length > 0) && <div className="selector-fotos-lista">
        {existentes.map((url, indice) => <figure key={`existente-${url}-${indice}`}>
          <img src={urlImagen(url)} alt={`Foto guardada ${indice + 1}`} />
          <figcaption>Guardada</figcaption>
        </figure>)}
        {imagenes.map((archivo, indice) => <figure key={`${archivo.name}-${archivo.lastModified}-${indice}`}>
          {previews[indice] && <img src={previews[indice]} alt={`Vista previa ${archivo.name}`} />}
          <figcaption>
            <span title={archivo.name}>{archivo.name}</span>
            <button type="button" className="btn-secundario" onClick={() => quitar(indice)} aria-label={`Quitar ${archivo.name}`}>
              Quitar
            </button>
          </figcaption>
        </figure>)}
      </div>}
    </div>
  )
}
