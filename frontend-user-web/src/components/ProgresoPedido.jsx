const ESTADOS_PAGO_OK = ['PAGADO', 'REEMBOLSADO']

export default function ProgresoPedido({ pago }) {
  const estadoPago = pago?.estadoPago || ''
  const pagado = ESTADOS_PAGO_OK.includes(estadoPago)
  const rechazado = estadoPago === 'RECHAZADO'
  const entregado = pago?.estadoEntrega === 'ENTREGADO'
  const cancelado = estadoPago === 'CANCELADO' || pago?.estadoEntrega === 'CANCELADO'
  const pasos = [
    { id: 'reserva', titulo: 'Pedido reservado', detalle: 'Productos apartados para este vendedor.', estado: 'completo' },
    {
      id: 'pago', titulo: estadoPago === 'REEMBOLSADO' ? 'Pago reembolsado' : 'Confirmación del pago',
      detalle: rechazado ? 'El vendedor observó el comprobante; registra uno nuevo.'
        : pagado ? 'El vendedor confirmó el cobro.'
          : pago?.metodoPago === 'EFECTIVO' ? 'El vendedor debe aceptar el pedido; el efectivo se confirma al entregar.'
            : 'El vendedor debe confirmar el pago Yape.',
      estado: pagado ? 'completo' : rechazado ? 'atencion' : cancelado ? 'cancelado' : 'actual',
    },
    {
      id: 'entrega', titulo: 'Entrega',
      detalle: entregado ? 'Pedido entregado.' : estadoPago === 'PENDIENTE_EFECTIVO' && pago?.estadoEntrega === 'EN_PROCESO' ? 'Coordina la entrega por el chat; el vendedor confirmará el efectivo al entregarlo.' : estadoPago === 'PENDIENTE_EFECTIVO' ? 'El chat se habilita cuando el vendedor acepte el pedido.' : pago?.estadoEntrega === 'EN_PROCESO' && pagado && !cancelado ? 'Coordina la entrega por el chat del pedido.' : 'Se habilita cuando el vendedor confirme el pago.',
      estado: entregado ? 'completo' : cancelado ? 'cancelado' : pago?.estadoEntrega === 'EN_PROCESO' || pagado ? 'actual' : 'pendiente',
    },
  ]
  if (pago?.estadoReembolso) {
    const reembolsado = pago.estadoReembolso === 'REEMBOLSADO'
    const rechazadoReembolso = pago.estadoReembolso === 'FALLIDO'
    pasos.push({
      id: 'devolucion', titulo: reembolsado ? 'Devolución completada' : rechazadoReembolso ? 'Devolución rechazada' : 'Devolución solicitada',
      detalle: reembolsado ? 'El cobro fue devuelto y el stock repuesto.'
        : rechazadoReembolso ? 'El pedido continúa pagado.'
          : 'El vendedor debe revisar la solicitud.',
      estado: reembolsado ? 'completo' : rechazadoReembolso ? 'atencion' : 'actual',
    })
  }

  return <ol className="progreso-pedido" aria-label="Etapas del pedido">
    {pasos.map((paso, indice) => <li className={`progreso-pedido-paso estado-${paso.estado}`} key={paso.id}>
      <span className="progreso-pedido-numero" aria-hidden="true">{paso.estado === 'completo' ? '✓' : indice + 1}</span>
      <div><strong>{paso.titulo}</strong><p>{paso.detalle}</p></div>
    </li>)}
  </ol>
}
