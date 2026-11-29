package com.ejemplo.backenduserapi.service;

import com.ejemplo.backenduserapi.dto.DisponibilidadProductoResponse;
import com.ejemplo.backenduserapi.dto.ProductoRequest;
import com.ejemplo.backenduserapi.dto.PaginaCatalogoResponse;
import com.ejemplo.backenduserapi.entity.Producto;
import com.ejemplo.backenduserapi.entity.ImagenProducto;
import com.ejemplo.backenduserapi.exception.CriterioOrdenInvalidoException;
import com.ejemplo.backenduserapi.exception.EstadoInvalidoException;
import com.ejemplo.backenduserapi.exception.ImagenInvalidaException;
import com.ejemplo.backenduserapi.exception.ProductoNoEncontradoException;
import com.ejemplo.backenduserapi.exception.PropietarioInvalidoException;
import com.ejemplo.backenduserapi.repository.ProductoRepository;
import com.ejemplo.backenduserapi.repository.PerfilVendedorRepository;
import com.ejemplo.backenduserapi.repository.UsuarioRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class ProductoService {

    /** Estado que indica la baja lógica de una publicación (HU 04). */
    public static final String ESTADO_RETIRADO = "RETIRADO";

    private static final Set<String> ESTADOS_PERMITIDOS =
            Set.of("DISPONIBLE", "AGOTADO", "INACTIVO", "RETIRADO");

    private static final String RUTA_PUBLICA_IMAGENES = "/imagenes/";
    public static final int MAX_IMAGENES_POR_PRODUCTO = 10;
    private static final long TAMANO_MAXIMO_IMAGEN_BYTES = 5L * 1024 * 1024;

    private final ProductoRepository productoRepository;
    private final PerfilVendedorRepository perfilesVendedor;
    private final UsuarioRepository usuarios;

    /** HU 58 - Avisos de stock bajo: se disparan desde la edicion manual. */
    private final AlertaStockService alertas;

    /**
     * Carpeta donde se guardan las imágenes reales.
     * Por defecto usa la carpeta persistente uploads del backend.
     */
    private final Path carpetaImagenes;

    public ProductoService(ProductoRepository productoRepository,
                           PerfilVendedorRepository perfilesVendedor,
                           UsuarioRepository usuarios,
                           AlertaStockService alertas,
                           @Value("${app.upload.dir:${user.dir}/uploads}") Path carpetaImagenes) {
        this.productoRepository = productoRepository;
        this.perfilesVendedor = perfilesVendedor;
        this.usuarios = usuarios;
        this.alertas = alertas;
        this.carpetaImagenes = carpetaImagenes;
    }

    // ------------------------------------------------------------------
    // HU 01 - Registro de productos
    // ------------------------------------------------------------------
    @Transactional
    public Producto registrar(ProductoRequest request) {
        Producto producto = new Producto();
        producto.setNombre(request.getNombre());
        producto.setDescripcion(request.getDescripcion());
        producto.setPrecio(request.getPrecio());
        producto.setStock(request.getStock());
        producto.setCategoria(request.getCategoria());
        producto.setEstado(request.getEstado());
        producto.setImagenUrl(request.getImagenUrl());
        producto.setVendedorId(request.getVendedorId());

        return productoRepository.save(producto);
    }

    /**
     * HU 07 - Detalle de producto: devuelve el registro completo aunque esté
     * RETIRADO (baja lógica del HU 04: sigue siendo consultable por su dueño).
     * El catálogo y la búsqueda sí excluyen los retirados.
     *
     * @throws ProductoNoEncontradoException -> 404
     */
    @Transactional(readOnly = true)
    public Producto obtenerPorId(Long id) {
        Producto producto = productoRepository.findById(id)
                .orElseThrow(() -> new ProductoNoEncontradoException(
                        "No encontramos esta publicación."));
        completarNombresVendedor(List.of(producto));
        return producto;
    }

    // ------------------------------------------------------------------
    // HU 02 - Imágenes (multipart real)
    // ------------------------------------------------------------------
    @Transactional
    public Producto agregarImagen(Long idProducto, MultipartFile file, Long vendedorId) {
        return agregarImagenes(idProducto, file == null ? List.of() : List.of(file), vendedorId);
    }

    @Transactional
    public Producto agregarImagenes(Long idProducto, List<MultipartFile> files, Long vendedorId) {
        Producto producto = obtenerProductoDelVendedorParaActualizar(idProducto, vendedorId);

        if (files == null || files.isEmpty()) {
            throw new ImagenInvalidaException("Selecciona al menos una foto.");
        }
        if (producto.getImagenes().size() + files.size() > MAX_IMAGENES_POR_PRODUCTO) {
            throw new ImagenInvalidaException("Cada producto admite hasta 10 fotos.");
        }
        files.forEach(this::validarImagen);

        List<String> nombresGuardados = new java.util.ArrayList<>();
        try {
            for (MultipartFile file : files) nombresGuardados.add(guardarImagenEnDisco(file));
            for (String nombreGuardado : nombresGuardados) {
                producto.agregarFoto(new ImagenProducto(RUTA_PUBLICA_IMAGENES + nombreGuardado));
            }
        } catch (RuntimeException error) {
            nombresGuardados.forEach(this::eliminarImagenGuardada);
            throw error;
        }

        return productoRepository.save(producto);
    }

    private void eliminarImagenGuardada(String nombre) {
        try {
            Files.deleteIfExists(carpetaImagenes.resolve(nombre));
        } catch (IOException ignored) {
            // Se conserva el error original de la carga.
        }
    }

    /**
     * Valida que el archivo tenga contenido y formato permitido (.jpg, .jpeg, .png).
     */
    private void validarImagen(MultipartFile file) {

        if (file == null || file.isEmpty()) {
            throw new ImagenInvalidaException("La imagen no puede estar vacía");
        }
        if (file.getSize() > TAMANO_MAXIMO_IMAGEN_BYTES) {
            throw new ImagenInvalidaException("Cada foto puede pesar como máximo 5 MB.");
        }

        String nombre = Optional.ofNullable(file.getOriginalFilename())
                .orElse("")
                .toLowerCase(Locale.ROOT);

        boolean extensionPermitida = nombre.endsWith(".jpg")
                || nombre.endsWith(".jpeg")
                || nombre.endsWith(".png");

        String contentType = Optional.ofNullable(file.getContentType()).orElse("");
        boolean tipoPermitido = contentType.isBlank() || contentType.startsWith("image/");

        if (!extensionPermitida || !tipoPermitido) {
            throw new ImagenInvalidaException(
                    "Formato de imagen no permitido. Solo se admiten .jpg, .jpeg y .png");
        }
    }

    private String guardarImagenEnDisco(MultipartFile file) {
        try {
            String original = Optional.ofNullable(file.getOriginalFilename())
                    .orElse("imagen.png")
                    .replaceAll("[^a-zA-Z0-9._-]", "_");

            String nombreGuardado = UUID.randomUUID() + "_" + original;

            Files.createDirectories(carpetaImagenes);
            file.transferTo(carpetaImagenes.resolve(nombreGuardado));

            return nombreGuardado;

        } catch (IOException e) {
            throw new ImagenInvalidaException("No se pudo guardar la imagen: " + e.getMessage());
        }
    }

    // ------------------------------------------------------------------
    // HU 03 - Edición de productos
    // ------------------------------------------------------------------
    @Transactional
    public Producto actualizar(Long idProducto, ProductoRequest request, Long vendedorId) {

        // HU 58 - La edición del stock se serializa con el resto de operaciones
        // que lo modifican (ventas) para que el cruce del umbral se detecte una
        // sola vez y sin avisos duplicados.
        Producto producto = obtenerProductoDelVendedorParaActualizar(idProducto, vendedorId);
        int stockAnterior = (producto.getStock() == null) ? 0 : producto.getStock();
        int stockNuevo = (request.getStock() == null) ? stockAnterior : request.getStock();

        // Campos editables (no se toca id, imagenUrl ni vendedorId)
        producto.setNombre(request.getNombre());
        producto.setDescripcion(request.getDescripcion());
        producto.setPrecio(request.getPrecio());
        producto.setStock(stockNuevo);
        producto.setCategoria(request.getCategoria());
        producto.setEstado(request.getEstado());

        Producto guardado = productoRepository.save(producto);
        // HU 58 - Punto unico de deteccion del cruce del umbral.
        alertas.registrarCambioStock(guardado, stockAnterior, stockNuevo);
        return guardado;
    }

    // ------------------------------------------------------------------
    // HU 04 - Retirar publicación (baja lógica)
    // ------------------------------------------------------------------

    /**
     * Cambia el estado del producto SIN eliminarlo de la base de datos.
     * Si no se indica estado, se asigna "RETIRADO".
     *
     * @throws ProductoNoEncontradoException -> 404
     * @throws PropietarioInvalidoException  -> 403
     * @throws EstadoInvalidoException       -> 400
     */
    @Transactional
    public Producto cambiarEstado(Long idProducto, String estadoSolicitado, Long vendedorId) {

        Producto producto = obtenerProductoDelVendedor(idProducto, vendedorId);

        String estado = (estadoSolicitado == null || estadoSolicitado.isBlank())
                ? ESTADO_RETIRADO
                : estadoSolicitado.trim().toUpperCase(Locale.ROOT);

        if (!ESTADOS_PERMITIDOS.contains(estado)) {
            throw new EstadoInvalidoException(
                    "Estado no válido: " + estadoSolicitado + ". Valores permitidos: " + ESTADOS_PERMITIDOS);
        }

        // Baja lógica: solo se actualiza el estado, el registro permanece en la BD
        producto.setEstado(estado);

        return productoRepository.save(producto);
    }

    // ------------------------------------------------------------------
    // HU 05 - Mis productos
    // ------------------------------------------------------------------
    @Transactional(readOnly = true)
    public List<Producto> obtenerProductosDelVendedor(Long vendedorId) {
        return productoRepository.findByVendedorId(vendedorId);
    }

    // ------------------------------------------------------------------
    // HU 06 - Buscar productos por nombre
    // ------------------------------------------------------------------
    @Transactional(readOnly = true)
    public List<Producto> buscarPorNombre(String nombre) {
        return buscarPorNombre(nombre, null);
    }

    // ------------------------------------------------------------------
    // HU 09 - Ordenar resultados de búsqueda
    // ------------------------------------------------------------------
    @Transactional(readOnly = true)
    public List<Producto> buscarPorNombre(String nombre, String sort) {
        if (nombre == null || nombre.isBlank()) {
            return List.of();
        }

        List<Producto> productos =
                productoRepository.findByNombreContainingIgnoreCaseAndEstado(
                        nombre.trim(), "DISPONIBLE");

        completarNombresVendedor(productos);
        return ordenarProductos(productos, sort);
    }

    private List<Producto> ordenarProductos(List<Producto> productos, String sort) {

        if (sort == null || sort.isBlank()) {
            return productos.stream().sorted(Comparator.comparing(Producto::getId).reversed()).toList();
        }

        Comparator<Producto> comparador = switch (sort.trim().toLowerCase(Locale.ROOT)) {
            case "precio_asc" ->
                    Comparator.comparing(Producto::getPrecio);

            case "precio_desc" ->
                    Comparator.comparing(Producto::getPrecio).reversed();

            case "nombre_asc" ->
                    Comparator.comparing(
                            Producto::getNombre,
                            String.CASE_INSENSITIVE_ORDER
                    );

            case "nombre_desc" ->
                    Comparator.comparing(
                            Producto::getNombre,
                            String.CASE_INSENSITIVE_ORDER
                    ).reversed();

            default -> throw new CriterioOrdenInvalidoException(
                    "Criterio de ordenamiento no permitido: " + sort
                            + ". Valores permitidos: precio_asc, precio_desc, nombre_asc, nombre_desc"
            );
        };

        return productos.stream()
                .sorted(comparador)
                .toList();
    }

    // ------------------------------------------------------------------
    // HU 07 - Catálogo de productos
    // ------------------------------------------------------------------

    /**
     * Listado público (catálogo) para que el usuario pueda seleccionar
     * un producto y entrar a su detalle (HU 08).
     *
     * Solo incluye productos DISPONIBLE: los RETIRADO quedan fuera
     * por regla de negocio (baja lógica, HU 04).
     *
     */
    @Transactional(readOnly = true)
    public List<Producto> listarDisponibles() {
        return productoRepository.findByEstado("DISPONIBLE").stream()
                .sorted(Comparator.comparing(Producto::getId).reversed())
                .toList();
    }

    /** Catálogo con filtros y paginación para la aplicación móvil. */
    @Transactional(readOnly = true)
    public PaginaCatalogoResponse listarDisponiblesPaginado(
            int page, int size, String sort, String categoria,
            BigDecimal precioMin, BigDecimal precioMax, Long vendedorId) {
        Sort orden = switch (sort == null ? "" : sort.trim().toLowerCase(Locale.ROOT)) {
            case "precio_asc" -> Sort.by(Sort.Order.asc("precio"), Sort.Order.asc("id"));
            case "precio_desc" -> Sort.by(Sort.Order.desc("precio"), Sort.Order.asc("id"));
            case "nombre_asc" -> Sort.by(Sort.Order.asc("nombre"), Sort.Order.asc("id"));
            case "nombre_desc" -> Sort.by(Sort.Order.desc("nombre"), Sort.Order.asc("id"));
            default -> Sort.by(Sort.Order.desc("id"));
        };

        String categoriaNormalizada = categoria == null || categoria.isBlank()
                ? null : categoria.trim();
        Page<Producto> productos = productoRepository.buscarCatalogoPaginado(
                categoriaNormalizada, precioMin, precioMax, vendedorId,
                PageRequest.of(Math.max(0, page), Math.max(1, Math.min(size, 50)), orden));
        completarNombresVendedor(productos.getContent());
        return PaginaCatalogoResponse.desde(productos);
    }

    /** Completa los nombres comerciales en dos consultas por página. */
    private void completarNombresVendedor(List<Producto> productos) {
        List<Long> ids = productos.stream().map(Producto::getVendedorId)
                .filter(java.util.Objects::nonNull).distinct().toList();
        if (ids.isEmpty()) return;
        Map<Long, String> nombres = usuarios.findAllById(ids).stream()
                .filter(usuario -> usuario.getNombre() != null && !usuario.getNombre().isBlank())
                .collect(Collectors.toMap(com.ejemplo.backenduserapi.entity.Usuario::getId,
                        usuario -> usuario.getNombre().trim(), (a, b) -> a));
        perfilesVendedor.findByUsuarioIdIn(ids).forEach(perfil -> {
            if (perfil.getNombreComercial() != null && !perfil.getNombreComercial().isBlank())
                nombres.put(perfil.getUsuarioId(), perfil.getNombreComercial().trim());
        });
        productos.forEach(producto -> producto.setVendedorNombre(nombres.get(producto.getVendedorId())));
    }

    // ------------------------------------------------------------------
    // HU 10 - Disponibilidad de producto
    // ------------------------------------------------------------------
    @Transactional(readOnly = true)
    public DisponibilidadProductoResponse consultarDisponibilidad(Long idProducto) {

        Producto producto = productoRepository.findById(idProducto)
                .orElseThrow(() -> new ProductoNoEncontradoException(
                        "No encontramos esta publicación."));

        boolean disponible = "DISPONIBLE".equalsIgnoreCase(producto.getEstado())
                && producto.getStock() != null
                && producto.getStock() > 0;

        return new DisponibilidadProductoResponse(
                producto.getId(),
                producto.getStock(),
                producto.getEstado(),
                disponible
        );
    }

    // ------------------------------------------------------------------
    // Reglas compartidas
    // ------------------------------------------------------------------

    /**
     * Busca el producto y valida de forma segura (null-safe) que pertenezca al vendedor.
     *
     * @throws ProductoNoEncontradoException -> 404
     * @throws PropietarioInvalidoException  -> 403
     */
    private Producto obtenerProductoDelVendedor(Long idProducto, Long vendedorId) {

        Producto producto = productoRepository.findById(idProducto)
                .orElseThrow(() -> new ProductoNoEncontradoException(
                        "No encontramos esta publicación."));

        if (producto.getVendedorId() == null || !producto.getVendedorId().equals(vendedorId)) {
            throw new PropietarioInvalidoException("El producto no pertenece al vendedor");
        }

        return producto;
    }

    /**
     * HU 58 - Igual que {@link #obtenerProductoDelVendedor(Long, Long)} pero con
     * bloqueo de escritura y refresco de caché sobre la publicación.
     */
    private Producto obtenerProductoDelVendedorParaActualizar(Long idProducto, Long vendedorId) {

        Producto producto = productoRepository.buscarParaActualizar(idProducto)
                .orElseThrow(() -> new ProductoNoEncontradoException(
                        "No encontramos esta publicación."));

        if (producto.getVendedorId() == null || !producto.getVendedorId().equals(vendedorId)) {
            throw new PropietarioInvalidoException("El producto no pertenece al vendedor");
        }

        return producto;
    }
}
