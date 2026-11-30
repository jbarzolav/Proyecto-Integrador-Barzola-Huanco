package com.ejemplo.backenduserapi.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "conversaciones_archivadas", uniqueConstraints = @UniqueConstraint(
        name = "uk_conversacion_archivada_usuario", columnNames = {"usuario_id", "conversacion_id"}))
public class ConversacionArchivada {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "usuario_id", nullable = false)
    private Long usuarioId;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "conversacion_id", nullable = false)
    private Conversacion conversacion;

    protected ConversacionArchivada() { }
    public ConversacionArchivada(Long usuarioId, Conversacion conversacion) {
        this.usuarioId = usuarioId;
        this.conversacion = conversacion;
    }
    public Long getId() { return id; }
    public Long getUsuarioId() { return usuarioId; }
    public Conversacion getConversacion() { return conversacion; }
}
