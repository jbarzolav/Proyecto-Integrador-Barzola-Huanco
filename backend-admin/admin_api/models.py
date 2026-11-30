from django.db import models


class UsuarioCompartido(models.Model):
    """Vista de solo lectura; Spring Boot es dueño de la tabla y de sus escrituras."""

    id = models.BigAutoField(primary_key=True)
    correo = models.CharField(max_length=255)
    nombre = models.CharField(max_length=100, null=True, blank=True)
    telefono = models.CharField(max_length=20, null=True, blank=True)
    foto_url = models.CharField(max_length=500, null=True, blank=True)
    rol = models.CharField(max_length=32)
    activo = models.BooleanField(default=True)

    class Meta:
        managed = False
        db_table = "usuarios"
        verbose_name = "usuario de PulgaTec"
        verbose_name_plural = "usuarios de PulgaTec"

    def __str__(self):
        return self.correo


class ProductoCompartido(models.Model):
    """Publicaciones y stock que administra Spring; Django solo los muestra."""

    id = models.BigAutoField(primary_key=True)
    nombre = models.CharField(max_length=255)
    descripcion = models.CharField(max_length=1000)
    precio = models.DecimalField(max_digits=12, decimal_places=2)
    stock = models.IntegerField()
    categoria = models.CharField(max_length=255, null=True, blank=True)
    estado = models.CharField(max_length=255, null=True, blank=True)
    imagen_url = models.CharField(max_length=255, null=True, blank=True)
    vendedor = models.ForeignKey(UsuarioCompartido, db_column="vendedor_id",
                                 on_delete=models.DO_NOTHING, db_constraint=False)

    class Meta:
        managed = False
        db_table = "productos"
        verbose_name = "producto y stock"
        verbose_name_plural = "productos y stock"

    def __str__(self):
        return self.nombre


class PerfilVendedorCompartido(models.Model):
    id = models.BigAutoField(primary_key=True)
    usuario = models.OneToOneField(UsuarioCompartido, db_column="usuario_id",
                                   on_delete=models.DO_NOTHING, db_constraint=False)
    nombre_comercial = models.CharField(max_length=80)
    descripcion = models.CharField(max_length=500)
    telefono_contacto = models.CharField(max_length=20)

    class Meta:
        managed = False
        db_table = "perfiles_vendedor"
        verbose_name = "perfil de vendedor"
        verbose_name_plural = "perfiles de vendedores"

    def __str__(self):
        return self.nombre_comercial


class ImagenProductoCompartida(models.Model):
    id = models.BigAutoField(primary_key=True)
    producto = models.ForeignKey(ProductoCompartido, db_column="producto_id",
                                  on_delete=models.DO_NOTHING, db_constraint=False)
    url = models.CharField(max_length=500)

    class Meta:
        managed = False
        db_table = "imagenes_producto"


class UmbralStockCompartido(models.Model):
    id = models.BigAutoField(primary_key=True)
    producto = models.OneToOneField(ProductoCompartido, db_column="producto_id",
                                    on_delete=models.DO_NOTHING, db_constraint=False)
    umbral = models.IntegerField()
    alerta_disparada = models.BooleanField()
    alertas_emitidas = models.IntegerField()
    fecha_actualizacion = models.DateTimeField()

    class Meta:
        managed = False
        db_table = "umbrales_stock"
        verbose_name = "alerta de stock"
        verbose_name_plural = "alertas de stock"

    def __str__(self):
        return f"Alerta de stock · {self.producto} · {self.producto.vendedor.correo}"


class PedidoCompartido(models.Model):
    id = models.BigAutoField(primary_key=True)
    cliente = models.ForeignKey(UsuarioCompartido, db_column="cliente_id",
                                 on_delete=models.DO_NOTHING, db_constraint=False,
                                 related_name="pedidos_como_cliente")
    vendedor = models.ForeignKey(UsuarioCompartido, db_column="vendedor_id",
                                  on_delete=models.DO_NOTHING, db_constraint=False,
                                  related_name="pedidos_como_vendedor", null=True)
    fecha = models.DateTimeField()
    estado = models.CharField(max_length=30, null=True, blank=True)
    estado_pago = models.CharField(max_length=255, null=True, blank=True)
    metodo_pago = models.CharField(max_length=20, null=True, blank=True)
    total = models.DecimalField(max_digits=12, decimal_places=2)

    class Meta:
        managed = False
        db_table = "pedidos"
        verbose_name = "pedido"
        verbose_name_plural = "pedidos"

    def __str__(self):
        return f"Pedido #{self.pk} · {self.cliente.correo}"


class DetallePedidoCompartido(models.Model):
    id = models.BigAutoField(primary_key=True)
    pedido = models.ForeignKey(PedidoCompartido, db_column="pedido_id",
                                on_delete=models.DO_NOTHING, db_constraint=False)
    producto = models.ForeignKey(ProductoCompartido, db_column="producto_id",
                                  on_delete=models.DO_NOTHING, db_constraint=False)
    cantidad = models.IntegerField()
    precio_unitario = models.DecimalField(max_digits=12, decimal_places=2)

    class Meta:
        managed = False
        db_table = "detalles_pedido"


class ConversacionCompartida(models.Model):
    id = models.BigAutoField(primary_key=True)
    cliente = models.ForeignKey(UsuarioCompartido, db_column="cliente_id",
                                 on_delete=models.DO_NOTHING, db_constraint=False,
                                 related_name="consultas_como_cliente")
    vendedor = models.ForeignKey(UsuarioCompartido, db_column="vendedor_id",
                                  on_delete=models.DO_NOTHING, db_constraint=False,
                                  related_name="consultas_como_vendedor")
    producto = models.ForeignKey(ProductoCompartido, db_column="producto_id",
                                  on_delete=models.DO_NOTHING, db_constraint=False)
    fecha_creacion = models.DateTimeField()

    class Meta:
        managed = False
        db_table = "conversaciones"
        verbose_name = "consulta y conversación"
        verbose_name_plural = "consultas y conversaciones"

    def __str__(self):
        return f"Consulta #{self.pk} · {self.producto.nombre} · {self.cliente.correo}"


class MensajeCompartido(models.Model):
    id = models.BigAutoField(primary_key=True)
    conversacion = models.ForeignKey(ConversacionCompartida, db_column="conversacion_id",
                                      on_delete=models.DO_NOTHING, db_constraint=False)
    emisor = models.ForeignKey(UsuarioCompartido, db_column="emisor_id",
                                on_delete=models.DO_NOTHING, db_constraint=False)
    contenido = models.TextField()
    fecha = models.DateTimeField()

    class Meta:
        managed = False
        db_table = "mensajes"


class MensajeEntregaCompartido(models.Model):
    id = models.BigAutoField(primary_key=True)
    pedido = models.ForeignKey(PedidoCompartido, db_column="pedido_id",
                                on_delete=models.DO_NOTHING, db_constraint=False)
    autor = models.ForeignKey(UsuarioCompartido, db_column="autor_id",
                               on_delete=models.DO_NOTHING, db_constraint=False)
    texto = models.CharField(max_length=2000)
    fecha = models.DateTimeField()

    class Meta:
        managed = False
        db_table = "mensajes_entrega"


class RegistroAuditoriaCompartido(models.Model):
    """Proyección de solo lectura de la auditoría administrada por Spring."""

    id = models.BigAutoField(primary_key=True)
    accion = models.CharField(max_length=48)
    usuario = models.CharField(max_length=255)
    usuario_afectado_id = models.BigIntegerField(null=True, blank=True)
    valor_anterior = models.CharField(max_length=48, null=True, blank=True)
    valor_nuevo = models.CharField(max_length=48, null=True, blank=True)
    fecha = models.DateTimeField()

    class Meta:
        managed = False
        db_table = "registros_auditoria"
        verbose_name = "registro de auditoría"
        verbose_name_plural = "registros de auditoría"


class ListaRevision(models.Model):
    nombre = models.CharField(max_length=120)
    fecha = models.DateField(auto_now_add=True)

    class Meta:
        verbose_name = "lista de revisión"
        verbose_name_plural = "listas de revisión"

    def __str__(self):
        return self.nombre


class ItemRevision(models.Model):
    lista = models.ForeignKey(ListaRevision, on_delete=models.CASCADE, related_name="items")
    tarea = models.CharField(max_length=180)
    completado = models.BooleanField(default=False)

    class Meta:
        verbose_name = "ítem de revisión"
        verbose_name_plural = "ítems de revisión"

    def __str__(self):
        return self.tarea
