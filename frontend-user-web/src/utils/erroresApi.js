export function mensajeErrorApi(error, fallback = 'No se pudo completar la solicitud.') {
  if (!error?.response || error.code === 'ERR_NETWORK') {
    return 'No se pudo conectar con Spring. Verifica que el servicio esté activo y permita solicitudes desde localhost:3000 (CORS).'
  }

  const mensajes = error.response.data?.messages
  const mensajeBackend = Array.isArray(mensajes) ? mensajes[0]
    : error.response.data?.message || error.response.data?.detail || error.response.data?.error
  if (mensajeBackend) return mensajeBackend

  if (error.response.status === 401) return 'La sesión venció. Inicia sesión nuevamente.'
  if (error.response.status === 403) return 'Tu cuenta no tiene permiso para consultar este pedido.'
  if (error.response.status === 404) return 'No se encontró el pedido solicitado.'
  if (error.response.status >= 500) return 'Spring encontró un problema al procesar la solicitud. Inténtalo más tarde.'
  return fallback
}
