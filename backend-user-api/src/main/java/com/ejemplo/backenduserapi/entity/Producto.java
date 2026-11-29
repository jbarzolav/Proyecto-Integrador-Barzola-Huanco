package com.ejemplo.backenduserapi.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import org.hibernate.annotations.Fetch;
import org.hibernate.annotations.FetchMode;
import jakarta.persistence.*;

import java.math.BigDecimal;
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

    /** Nombre público para mostrar el vendedor en catálogo; no se persiste. */
    @Transient
    @JsonProperty("vendedorNombre")
    private String vendedorNombre;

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
        if (esUrlDeImagen(imagenUrl)) return imagenUrl;
        return fotos.stream()
                .map(ImagenProducto::getUrl)
                .filter(this::esUrlDeImagen)
                .findFirst()
                .orElse(null);
    }

    public void setImagenUrl(String imagenUrl) {
        this.imagenUrl = imagenUrl;
    }

    /** Las respuestas conservan imagenUrl y además exponen la galería completa. */
    @Transient
    @JsonProperty("imagenes")
    public List<String> getImagenes() {
        LinkedHashSet<String> urls = new LinkedHashSet<>();
        if (esUrlDeImagen(imagenUrl)) {
            urls.add(imagenUrl);
        }
        fotos.stream()
                .map(ImagenProducto::getUrl)
                .filter(url -> url != null && !url.isBlank())
                .forEach(urls::add);
        return List.copyOf(urls);
    }

    private boolean esUrlDeImagen(String url) {
        return url != null && !url.isBlank() && !url.contains("via.placeholder.com")
                && (url.startsWith("/") || url.startsWith("http://") || url.startsWith("https://"));
    }

    public void agregarFoto(ImagenProducto foto) {
        foto.setProducto(this);
        fotos.add(foto);
        if (!esUrlDeImagen(imagenUrl)) {
            imagenUrl = foto.getUrl();
        }
    }

    public Long getVendedorId() {
        return vendedorId;
    }

    public void setVendedorId(Long vendedorId) {
        this.vendedorId = vendedorId;
    }

    public String getVendedorNombre() { return vendedorNombre; }
    public void setVendedorNombre(String vendedorNombre) { this.vendedorNombre = vendedorNombre; }
}
