package com.ejemplo.backenduserapi.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "yape_vendedores")
public class YapeVendedor {
    @Id
    private Long vendedorId;

    @Column(nullable = false, length = 9)
    private String numero;

    protected YapeVendedor() {}

    public YapeVendedor(Long vendedorId, String numero) {
        this.vendedorId = vendedorId;
        this.numero = numero;
    }

    public Long getVendedorId() { return vendedorId; }
    public String getNumero() { return numero; }
    public void setNumero(String numero) { this.numero = numero; }
}
