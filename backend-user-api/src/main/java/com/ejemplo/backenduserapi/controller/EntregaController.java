package com.ejemplo.backenduserapi.controller;
import com.ejemplo.backenduserapi.entity.Usuario;
import com.ejemplo.backenduserapi.service.*;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/conversaciones/entrega")
public class EntregaController {
    private final EntregaService entrega;
    public record Texto(String texto) {}
    @GetMapping public java.util.List<EntregaService.ResumenChat> listar(@RequestAttribute("usuarioSesion") Usuario u) {return entrega.listar(u);}
    @GetMapping("/{id}/mensajes") public java.util.List<com.ejemplo.backenduserapi.entity.MensajeEntrega> mensajes(@PathVariable Long id,@RequestAttribute("usuarioSesion") Usuario u) {return entrega.leer(id,u);}
    @PostMapping("/{id}/mensajes") public com.ejemplo.backenduserapi.entity.MensajeEntrega enviar(@PathVariable Long id,@RequestAttribute("usuarioSesion") Usuario u,@RequestBody Texto cuerpo) {return entrega.enviar(id,u,cuerpo.texto());}
    public EntregaController(EntregaService entrega) {this.entrega=entrega;}
    @GetMapping("/{id}") public EntregaService.Hilo abrir(@PathVariable Long id,@RequestAttribute("usuarioSesion") Usuario u) {return entrega.abrir(id,u);}
    @GetMapping("/{id}/pedido") public CheckoutService.Vista resumen(@PathVariable Long id,@RequestAttribute("usuarioSesion") Usuario u) {return entrega.resumen(id,u);}
}
