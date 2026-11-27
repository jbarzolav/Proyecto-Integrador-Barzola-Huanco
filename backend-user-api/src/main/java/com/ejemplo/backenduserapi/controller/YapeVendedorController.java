package com.ejemplo.backenduserapi.controller;

import com.ejemplo.backenduserapi.entity.Usuario;
import com.ejemplo.backenduserapi.entity.YapeVendedor;
import com.ejemplo.backenduserapi.exception.ExperienciaCompraException;
import com.ejemplo.backenduserapi.repository.YapeVendedorRepository;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import static org.springframework.http.HttpStatus.BAD_REQUEST;

@RestController
@RequestMapping("/api/vendedores/me/yape")
public class YapeVendedorController {
    private final YapeVendedorRepository numeros;

    public YapeVendedorController(YapeVendedorRepository numeros) { this.numeros = numeros; }

    public record NumeroYape(String numero) {}

    @GetMapping
    public NumeroYape consultar(@RequestAttribute("usuarioSesion") Usuario vendedor) {
        return new NumeroYape(numeros.findById(vendedor.getId()).map(YapeVendedor::getNumero).orElse(null));
    }

    @PutMapping
    @Transactional
    public NumeroYape guardar(@RequestAttribute("usuarioSesion") Usuario vendedor, @RequestBody NumeroYape solicitud) {
        String numero = solicitud == null || solicitud.numero() == null ? "" : solicitud.numero().trim();
        if (!numero.matches("9[0-9]{8}"))
            throw new ExperienciaCompraException(BAD_REQUEST, "El número Yape debe tener 9 dígitos y empezar con 9");
        YapeVendedor yape = numeros.findById(vendedor.getId())
                .orElseGet(() -> new YapeVendedor(vendedor.getId(), numero));
        yape.setNumero(numero);
        return new NumeroYape(numeros.save(yape).getNumero());
    }
}
