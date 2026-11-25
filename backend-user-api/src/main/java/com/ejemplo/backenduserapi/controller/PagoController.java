package com.ejemplo.backenduserapi.controller;

import com.ejemplo.backenduserapi.entity.Usuario;
import com.ejemplo.backenduserapi.service.PagoService;
import org.springframework.web.bind.annotation.*;

/**
 * Cobro estilo inDrive: Yape o efectivo, confirmado por el vendedor.
 *
 * Comprador (permiso COMPRAR):
 *  - GET  /api/pedidos/{id}/pago                   → comprobante e instrucciones
 *  - POST /api/pedidos/{id}/pago/yape              → registra el código de operación
 *  - POST /api/pedidos/{id}/reembolso/solicitar    → pide la devolución (HU 65)
 *
 * Vendedor (permiso GESTIONAR_PRODUCTOS, bajo /api/vendedores):
 *  - POST /api/vendedores/me/pedidos/{id}/pago/confirmar     → confirma el cobro
 *  - POST /api/vendedores/me/pedidos/{id}/pago/rechazar      → descarta el comprobante Yape
 *  - POST /api/vendedores/me/pedidos/{id}/reembolso/resultado→ aprueba o rechaza la devolución
 *
 * El vendedor consulta el estado del cobro con
 * GET /api/conversaciones/entrega/{id}/pedido (HU 63), que ya devuelve
 * la vista del checkout con metodoPago y código de operación.
 */
@RestController
public class PagoController {
    private final PagoService pagos;

    public PagoController(PagoService pagos) { this.pagos = pagos; }

    public record Motivo(String motivo) {}

    // --------------------------------------------------------------- comprador

    @GetMapping("/api/pedidos/{id}/pago")
    public PagoService.Comprobante ver(@PathVariable Long id, @RequestAttribute("usuarioSesion") Usuario u) {
        return pagos.ver(id,u);
    }

    @PostMapping("/api/pedidos/{id}/pago/yape")
    public PagoService.Comprobante pagarConYape(@PathVariable Long id, @RequestAttribute("usuarioSesion") Usuario u,
                                                @RequestBody PagoService.CodigoOperacion cuerpo) {
        return pagos.pagarConYape(id,u,cuerpo==null?null:cuerpo.codigoOperacion(),cuerpo==null?null:cuerpo.comentario());
    }

    @PostMapping("/api/pedidos/{id}/reembolso/solicitar")
    public PagoService.Comprobante solicitarReembolso(@PathVariable Long id, @RequestAttribute("usuarioSesion") Usuario u) {
        return pagos.solicitarReembolso(id,u);
    }

    // --------------------------------------------------------------- vendedor

    @PostMapping("/api/vendedores/me/pedidos/{id}/pago/confirmar")
    public PagoService.Comprobante confirmar(@PathVariable Long id, @RequestAttribute("usuarioSesion") Usuario u) {
        return pagos.confirmarCobro(id,u);
    }

    @PostMapping("/api/vendedores/me/pedidos/{id}/pago/rechazar")
    public PagoService.Comprobante rechazar(@PathVariable Long id, @RequestAttribute("usuarioSesion") Usuario u,
                                            @RequestBody(required=false) Motivo cuerpo) {
        return pagos.rechazarComprobante(id,u,cuerpo==null?null:cuerpo.motivo());
    }

    @PostMapping("/api/vendedores/me/pedidos/{id}/reembolso/resultado")
    public PagoService.Comprobante resolverReembolso(@PathVariable Long id, @RequestAttribute("usuarioSesion") Usuario u,
                                                     @RequestBody PagoService.Resultado cuerpo) {
        return pagos.resolverReembolso(id,u,cuerpo==null?null:cuerpo.resultado());
    }
}
