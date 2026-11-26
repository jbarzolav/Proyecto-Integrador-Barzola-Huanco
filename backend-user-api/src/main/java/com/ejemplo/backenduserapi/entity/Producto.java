package com.ejemplo.backenduserapi.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import org.hibernate.annotations.Fetch;
import org.hibernate.annotations.FetchMode;
import jakarta.persistence.*;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;

@Entity
@Table(name = "productos")
public class Producto {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String nombre;

    @Column(nullable = false, length = 1000)
    private String descripcion;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal precio;

    @Column(nullable = false)
    private Integer stock;

    private String categoria;

    private String estado;

    private String imagenUrl;

    private Long vendedorId;

    // HU 19 - Publicación destacada (beneficio del vendedor Premium).
    @Column(nullable = false)
    private boolean esDestacado = false;

    /** Momento en que se destacó la publicación (HU 19). */
    private Timestamp fechaDestacado;

    @JsonIgnore
    @OneToMany(mappedBy = "producto", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @Fetch(FetchMode.SUBSELECT)
    @OrderBy("id ASC")
    private List<ImagenProducto> fotos = new ArrayList<>();

    public Producto() {
    }

    public Producto(Long id, String nombre, String descripcion, BigDecimal precio, Integer stock,
                    String categoria, String estado, String imagenUrl, Long vendedorId) {
        this.id = id;
        this.nombre = nombre;
        this.descripcion = descripcion;
        this.precio = precio;
        this.stock = stock;
        this.categoria = categoria;
        this.estado = estado;
        this.imagenUrl = imagenUrl;
        this.vendedorId = vendedorId;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public void setDescripcion(String descripcion) {
        this.descripcion = descripcion;
    }

    public BigDecimal getPrecio() {
        return precio;
    }

    public void setPrecio(BigDecimal precio) {
        this.precio = precio;
    }

    public Integer getStock() {
        return stock;
    }

    public void setStock(Integer stock) {
        this.stock = stock;
    }

    public String getCategoria() {
        return categoria;
    }

    public void setCategoria(String categoria) {
        this.categoria = categoria;
    }

    public String getEstado() {
        return estado;
    }

    public void setEstado(String estado) {
        this.estado = estado;
    }

    public String getImagenUrl() {
        return imagenUrl;
    }

    public void setImagenUrl(String imagenUrl) {
        this.imagenUrl = imagenUrl;
    }

    /** Las respuestas conservan imagenUrl y además exponen la galería completa. */
    @Transient
    @JsonProperty("imagenes")
    public List<String> getImagenes() {
        LinkedHashSet<String> urls = new LinkedHashSet<>();
        if (imagenUrl != null && !imagenUrl.isBlank() && !imagenUrl.contains("via.placeholder.com")) {
            urls.add(imagenUrl);
        }
        fotos.stream()
                .map(ImagenProducto::getUrl)
                .filter(url -> url != null && !url.isBlank())
                .forEach(urls::add);
        return List.copyOf(urls);
    }

    public void agregarFoto(ImagenProducto foto) {
        foto.setProducto(this);
        fotos.add(foto);
        if (imagenUrl == null || imagenUrl.isBlank() || imagenUrl.contains("via.placeholder.com")) {
            imagenUrl = foto.getUrl();
        }
    }

    public Long getVendedorId() {
        return vendedorId;
    }

    public void setVendedorId(Long vendedorId) {
        this.vendedorId = vendedorId;
    }

    public boolean isEsDestacado() {
        return esDestacado;
    }

    public void setEsDestacado(boolean esDestacado) {
        this.esDestacado = esDestacado;
    }

    public Timestamp getFechaDestacado() {
        return fechaDestacado;
    }

    public void setFechaDestacado(Timestamp fechaDestacado) {
        this.fechaDestacado = fechaDestacado;
    }
}
