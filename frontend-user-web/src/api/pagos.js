import axios from 'axios'
import { API_URL, configurarSesion } from './sesion.js'

const checkoutApi = configurarSesion(axios.create({
  baseURL: `${API_URL}/api/pedidos/checkout`,
  timeout: 10000,
}))

const pagosApi = configurarSesion(axios.create({
  baseURL: `${API_URL}/api`,
  timeout: 10000,
}))

const entregaApi = configurarSesion(axios.create({
  baseURL: `${API_URL}/api/conversaciones/entrega`,
  timeout: 10000,
}))

export async function iniciarCheckout(vendedorId, itemIds, metodoPago) {
  const { data } = await checkoutApi.post('', { vendedorId, itemIds, metodoPago })
  return data
}

export async function iniciarCheckoutDirecto(productoId, cantidad, metodoPago) {
  const { data } = await checkoutApi.post('/directo', { productoId, cantidad, metodoPago })
  return data
}

export async function reintentarCheckout(idPedido) {
  const { data } = await checkoutApi.post(`/${idPedido}/reintentar`)
  return data
}

export async function consultarPagoPedido(idPedido) {
  const { data } = await pagosApi.get(`/pedidos/${idPedido}/pago`)
  return data
}

export async function registrarCodigoYape(idPedido, codigoOperacion, comentario) {
  const { data } = await pagosApi.post(`/pedidos/${idPedido}/pago/yape`, { codigoOperacion, comentario })
  return data
}

export async function confirmarCobroPedido(idPedido) {
  const { data } = await pagosApi.post(`/vendedores/me/pedidos/${idPedido}/pago/confirmar`)
  return data
}

export async function rechazarCobroPedido(idPedido, motivo) {
  const { data } = await pagosApi.post(`/vendedores/me/pedidos/${idPedido}/pago/rechazar`, { motivo })
  return data
}

export async function solicitarReembolsoPedido(idPedido) {
  const { data } = await pagosApi.post(`/pedidos/${idPedido}/reembolso/solicitar`)
  return data
}

export async function resolverReembolsoPedido(idPedido, resultado) {
  const { data } = await pagosApi.post(`/vendedores/me/pedidos/${idPedido}/reembolso/resultado`, { resultado })
  return data
}

export async function abrirEntregaPedido(idPedido) {
  const { data } = await entregaApi.get(`/${idPedido}`)
  return data
}

export async function listarChatsEntrega() {
  const { data } = await entregaApi.get('')
  return data
}

export async function obtenerResumenEntregaPedido(idPedido) {
  const { data } = await entregaApi.get(`/${idPedido}/pedido`)
  return data
}

export async function listarMensajesEntrega(idPedido) {
  const { data } = await entregaApi.get(`/${idPedido}/mensajes`)
  return data
}

export async function enviarMensajeEntrega(idPedido, texto) {
  const { data } = await entregaApi.post(`/${idPedido}/mensajes`, { texto })
  return data
}
