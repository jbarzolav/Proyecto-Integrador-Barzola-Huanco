package com.ejemplo.backenduserapi.service;

import com.ejemplo.backenduserapi.dto.ConversacionResponse;
import com.ejemplo.backenduserapi.dto.ConversacionResponse.MensajeResponse;
import com.ejemplo.backenduserapi.dto.ConversacionResumenResponse;
import com.ejemplo.backenduserapi.dto.PaginaMensajesResponse;
import com.ejemplo.backenduserapi.entity.*;
import com.ejemplo.backenduserapi.exception.AutorizacionException;
import com.ejemplo.backenduserapi.repository.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Service
@Transactional
public class ConversacionService {
    private final ConversacionRepository conversaciones;
    private final MensajeRepository mensajes;
    private final ProductoRepository productos;
    private final UsuarioRepository usuarios;
    private final NotificacionService notificaciones;
    private final ConversacionArchivadaRepository archivadas;
    private final int longitudMaxima;

    public ConversacionService(ConversacionRepository conversaciones, MensajeRepository mensajes,
            ProductoRepository productos, UsuarioRepository usuarios, NotificacionService notificaciones,
            ConversacionArchivadaRepository archivadas,
            @Value("${app.conversaciones.longitud-maxima:2000}") int longitudMaxima) {
        if (longitudMaxima < 1 || longitudMaxima > 10000) throw new IllegalArgumentException("Longitud máxima: 1 a 10000.");
        this.conversaciones = conversaciones;
        this.mensajes = mensajes;
        this.productos = productos;
        this.usuarios = usuarios;
        this.notificaciones = notificaciones;
        this.archivadas = archivadas;
        this.longitudMaxima = longitudMaxima;
    }
    public int getLongitudMaxima() { return longitudMaxima; }

    public ConversacionResponse consultar(Usuario cliente, Long productoId, String texto) {
        exigirComprar(cliente);
        String contenido = validarMensaje(texto);
        if (productoId == null || productoId <= 0) throw error(HttpStatus.BAD_REQUEST, "Producto obligatorio.");
        Producto producto = productos.buscarParaConsulta(productoId)
                .orElseThrow(() -> error(HttpStatus.NOT_FOUND, "Producto no encontrado."));
        if (!"DISPONIBLE".equals(producto.getEstado()) && !"AGOTADO".equals(producto.getEstado()))
            throw error(HttpStatus.CONFLICT, "Este producto no admite nuevas consultas.");
        Usuario vendedor = producto.getVendedorId() == null ? null : usuarios.findById(producto.getVendedorId()).orElse(null);
        if (vendedor == null || vendedor.getRol() != Rol.VENDEDOR || vendedor.getId().equals(cliente.getId()))
            throw error(HttpStatus.CONFLICT, "El producto no tiene un vendedor válido.");
        Conversacion conversacion = conversaciones.findByProducto_IdAndCliente_IdAndVendedor_Id(
                productoId, cliente.getId(), vendedor.getId())
                .orElseGet(() -> conversaciones.save(new Conversacion(producto, cliente, vendedor)));
        reactivar(conversacion);
        // HU 53 - El vendedor recibe un aviso cuando el cliente escribe.
        notificaciones.notificarMensaje(mensajes.save(new Mensaje(conversacion, cliente, contenido)));
        return respuesta(conversacion, cliente);
    }

    public MensajeResponse responder(Usuario usuario, Long id, String texto) {
        exigirParticipanteRol(usuario);
        Conversacion conversacion = buscar(id);
        exigirParticipante(usuario, conversacion);
        reactivar(conversacion);
        Mensaje mensaje = mensajes.save(new Mensaje(conversacion, usuario, validarMensaje(texto)));
        notificaciones.notificarMensaje(mensaje);
        return MensajeResponse.desde(mensaje);
    }

    @Transactional(readOnly = true)
    public List<ConversacionResumenResponse> listar(Usuario usuario, boolean incluirArchivadas) {
        exigirParticipanteRol(usuario);
        var idsArchivadas = archivadas.findByUsuarioId(usuario.getId()).stream()
                .map(a -> a.getConversacion().getId()).collect(java.util.stream.Collectors.toSet());
        return conversaciones.findByCliente_IdOrVendedor_IdOrderByIdDesc(usuario.getId(), usuario.getId()).stream()
                .filter(c -> idsArchivadas.contains(c.getId()) == incluirArchivadas)
                .map(conversacion -> resumen(conversacion, usuario)).toList();
    }

    public void archivar(Usuario usuario, Long id) {
        exigirParticipanteRol(usuario);
        Conversacion conversacion = buscar(id);
        exigirParticipante(usuario, conversacion);
        if (archivadas.findByUsuarioIdAndConversacion_Id(usuario.getId(), id).isEmpty())
            archivadas.save(new ConversacionArchivada(usuario.getId(), conversacion));
    }

    public void restaurar(Usuario usuario, Long id) {
        exigirParticipanteRol(usuario);
        Conversacion conversacion = buscar(id);
        exigirParticipante(usuario, conversacion);
        archivadas.findByUsuarioIdAndConversacion_Id(usuario.getId(), id).ifPresent(archivadas::delete);
    }

    private void reactivar(Conversacion conversacion) {
        List<ConversacionArchivada> archivos = archivadas.findByConversacion_Id(conversacion.getId());
        if (!archivos.isEmpty()) archivadas.deleteAll(archivos);
    }

    @Transactional(readOnly = true)
    public ConversacionResponse obtener(Usuario usuario, Long id) {
        exigirParticipanteRol(usuario);
        Conversacion conversacion = buscar(id);
        exigirParticipante(usuario, conversacion);
        return respuesta(conversacion, usuario);
    }

    /** HU38 - Devuelve mensajes en orden cronológico y paginados solo al participante. */
    @Transactional(readOnly = true)
    public PaginaMensajesResponse listarMensajes(Usuario usuario, Long id, int pagina, int tamano) {
        exigirParticipanteRol(usuario);
        if (pagina < 0 || tamano < 1 || tamano > 100)
            throw error(HttpStatus.BAD_REQUEST, "La página debe ser no negativa y el tamaño debe estar entre 1 y 100.");
        Conversacion conversacion = buscar(id);
        exigirParticipante(usuario, conversacion);
        Page<Mensaje> resultado = mensajes.findByConversacion_IdOrderByIdDesc(id, PageRequest.of(pagina, tamano));
        return new PaginaMensajesResponse(resultado.getContent().stream().map(MensajeResponse::desde).toList(),
                pagina, tamano, resultado.getTotalElements(), resultado.getTotalPages(), resultado.hasNext());
    }

    private Conversacion buscar(Long id) {
        return conversaciones.findById(id).orElseThrow(() -> error(HttpStatus.NOT_FOUND, "Conversación no encontrada."));
    }
    private ConversacionResponse respuesta(Conversacion c, Usuario usuario) {
        return new ConversacionResponse(c.getId(), c.getProducto().getId(), c.getProducto().getNombre(),
                c.getProducto().getImagenUrl(), productoDisponible(c.getProducto()),
                c.getFechaCreacion(), mensajes.findByConversacion_IdOrderByIdAsc(c.getId()).stream().map(MensajeResponse::desde).toList(),
                otroParticipante(c, usuario));
    }
    /** HU38 - Incluye el último mensaje sin cargar todo el historial en la lista. */
    private ConversacionResumenResponse resumen(Conversacion c, Usuario usuario) {
        MensajeResponse ultimo = mensajes.findFirstByConversacion_IdOrderByIdDesc(c.getId())
                .map(MensajeResponse::desde).orElse(null);
        return new ConversacionResumenResponse(c.getId(), c.getProducto().getId(), c.getProducto().getNombre(),
                c.getProducto().getImagenUrl(), productoDisponible(c.getProducto()),
                c.getFechaCreacion(), ultimo, otroParticipante(c, usuario));
    }
    private String otroParticipante(Conversacion c, Usuario usuario) {
        return (c.getCliente().getId().equals(usuario.getId()) ? c.getVendedor() : c.getCliente()).getNombre();
    }
    private boolean productoDisponible(Producto producto) {
        return "DISPONIBLE".equalsIgnoreCase(producto.getEstado())
                && producto.getStock() != null && producto.getStock() > 0;
    }
    private void exigirParticipante(Usuario usuario, Conversacion conversacion) {
        if (!conversacion.getCliente().getId().equals(usuario.getId())
                && !conversacion.getVendedor().getId().equals(usuario.getId()))
            throw error(HttpStatus.FORBIDDEN, "No participas en esta conversación.");
    }
    private String validarMensaje(String texto) {
        String contenido = texto == null ? "" : texto.strip();
        if (contenido.isBlank()) throw error(HttpStatus.BAD_REQUEST, "El mensaje es obligatorio.");
        if (contenido.length() > longitudMaxima) throw error(HttpStatus.BAD_REQUEST, "El mensaje admite hasta " + longitudMaxima + " caracteres.");
        return contenido;
    }
    private void exigirParticipanteRol(Usuario usuario) {
        if (usuario.getRol() != Rol.CLIENTE && usuario.getRol() != Rol.VENDEDOR)
            throw error(HttpStatus.FORBIDDEN, "Solo clientes y vendedores pueden consultar conversaciones.");
    }
    private void exigirComprar(Usuario usuario) {
        if (usuario == null || !usuario.getRol().puedeComprar())
            throw error(HttpStatus.FORBIDDEN, "Esta operación requiere una cuenta habilitada para comprar.");
    }
    private AutorizacionException error(HttpStatus estado, String mensaje) { return new AutorizacionException(estado, mensaje); }
}
