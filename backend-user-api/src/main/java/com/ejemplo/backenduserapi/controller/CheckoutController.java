package com.ejemplo.backenduserapi.controller;

import com.ejemplo.backenduserapi.entity.Usuario;
import com.ejemplo.backenduserapi.service.CheckoutService;
import java.util.List;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/pedidos/checkout")
public class CheckoutController {
    private final CheckoutService checkout;
    public CheckoutController(CheckoutService checkout) { this.checkout=checkout; }
    public record Seleccion(Long vendedorId,List<Long> itemIds,String metodoPago) {}
    public record SeleccionMultiple(List<Long> itemIds, String metodoPago, String claveCheckout) {}
    @PostMapping public CheckoutService.Vista iniciar(@RequestAttribute("usuarioSesion") Usuario u,@RequestBody Seleccion s) {
        return checkout.iniciar(u,s.vendedorId(),s.itemIds(),s.metodoPago());
    }
    public record CompraDirecta(Long productoId,Integer cantidad,String metodoPago) {}
    @PostMapping("/directo") public CheckoutService.Vista iniciarDirecto(@RequestAttribute("usuarioSesion") Usuario u,@RequestBody CompraDirecta s) {
        return checkout.iniciarDirecto(u,s.productoId(),s.cantidad(),s.metodoPago());
    }
    @PostMapping("/grupos") public List<CheckoutService.Vista> iniciarGrupo(
            @RequestAttribute("usuarioSesion") Usuario u, @RequestBody SeleccionMultiple s) {
        return checkout.iniciarGrupo(u, s.itemIds(), s.metodoPago(), s.claveCheckout());
    }
    @GetMapping("/{id}") public CheckoutService.Vista ver(@PathVariable Long id,@RequestAttribute("usuarioSesion") Usuario u) {return checkout.consultar(id,u);}
    @PostMapping("/{id}/reintentar") public CheckoutService.Vista reintentar(@PathVariable Long id,@RequestAttribute("usuarioSesion") Usuario u) {return checkout.reintentar(id,u);}
}
