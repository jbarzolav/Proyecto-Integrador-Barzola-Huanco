from django import forms
from django.conf import settings
from django.contrib import admin
from django.contrib.auth import get_user_model
from django.contrib.auth.models import Group, Permission
from django.contrib.auth.admin import UserAdmin
from django.contrib.auth.forms import UserCreationForm
from django.contrib.admin.widgets import FilteredSelectMultiple
from django.core.exceptions import PermissionDenied
from django.db.models import F, OuterRef, Q, Subquery, Sum
from django.http import Http404
from django.template.response import TemplateResponse
from django.urls import path, reverse
from django.utils.html import format_html, format_html_join
from django.utils.formats import date_format
from django.utils.timezone import localtime

from .models import (
    ConversacionCompartida, DetallePedidoCompartido, ImagenProductoCompartida,
    ItemRevision, ListaRevision, MensajeCompartido, MensajeEntregaCompartido,
    PedidoCompartido, PerfilVendedorCompartido, ProductoCompartido,
    RegistroAuditoriaCompartido, UmbralStockCompartido, UsuarioCompartido,
)
from .serializers import AsignarRolSerializer
from .services import AdminService


class PanelUserCreationForm(UserCreationForm):
    email = forms.EmailField(label="Correo electrónico", required=True)
    first_name = forms.CharField(label="Nombre", required=False)
    last_name = forms.CharField(label="Apellidos", required=False)
    is_active = forms.BooleanField(label="Cuenta activa", required=False, initial=True)
    is_staff = forms.BooleanField(label="Acceso al panel", required=False, initial=True)
    is_superuser = forms.BooleanField(label="Acceso completo", required=False, initial=False)

    class Meta(UserCreationForm.Meta):
        model = get_user_model()
        fields = ("username", "first_name", "last_name", "email", "is_active", "is_staff", "is_superuser")

    def clean_email(self):
        email = self.cleaned_data["email"].strip()
        users = get_user_model()._default_manager.filter(email__iexact=email)
        if users.exists():
            raise forms.ValidationError("Ya existe una cuenta con este correo. Usa un correo único para recuperar el acceso.")
        return email


class AccesoCuentaFilter(admin.SimpleListFilter):
    parameter_name = ""
    field_name = ""
    etiqueta_si = "Sí"
    etiqueta_no = "No"

    def lookups(self, request, model_admin):
        return (("si", self.etiqueta_si), ("no", self.etiqueta_no))

    def queryset(self, request, queryset):
        if self.value() == "si":
            return queryset.filter(**{self.field_name: True})
        if self.value() == "no":
            return queryset.filter(**{self.field_name: False})
        return queryset


class AccesoPanelFilter(AccesoCuentaFilter):
    title = "Acceso al panel"
    parameter_name = "acceso_panel"
    field_name = "is_staff"


class AccesoCompletoFilter(AccesoCuentaFilter):
    title = "Acceso completo"
    parameter_name = "acceso_completo"
    field_name = "is_superuser"


class EstadoCuentaPanelFilter(AccesoCuentaFilter):
    title = "Estado de la cuenta"
    parameter_name = "estado_cuenta"
    field_name = "is_active"
    etiqueta_si = "Activa"
    etiqueta_no = "Inactiva"


class TipoCuentaFilter(admin.SimpleListFilter):
    title = "Tipo de cuenta"
    parameter_name = "rol"

    def lookups(self, request, model_admin):
        return (
            ("CLIENTE", "Comprador"),
            ("VENDEDOR", "Vendedor"),
            ("ADMINISTRADOR", "Administrador"),
        )

    def queryset(self, request, queryset):
        if self.value():
            return queryset.filter(rol=self.value())
        return queryset


class PanelUserAdmin(UserAdmin):
    # Evita mostrar el selector de acciones masivas cuando la única acción disponible es borrar.
    actions = None
    list_per_page = 20
    list_max_show_all = 100
    add_form = PanelUserCreationForm
    list_display = ("nombre_perfil", "email", "ultimo_ingreso", "is_staff", "is_superuser", "is_active")
    list_filter = (AccesoPanelFilter, AccesoCompletoFilter, EstadoCuentaPanelFilter)
    search_fields = ("username", "email", "first_name", "last_name")
    ordering = ("username",)
    fieldsets = (
        (None, {"fields": ("username",)}),
        ("Información de contacto", {"fields": ("first_name", "last_name", "email")}),
        ("Acceso al panel", {
            "description": "Activo permite iniciar sesión; acceso al panel habilita Django Admin; acceso completo concede todos los permisos.",
            "fields": ("is_active", "is_staff", "is_superuser"),
        }),
        ("Grupos y permisos", {
            "description": "Los grupos aplican permisos a usuarios del panel que no sean superusuarios.",
            "fields": ("groups",),
        }),
    )
    add_fieldsets = (
        (None, {
            "classes": ("wide",),
            "fields": (
                "username", "email", "first_name", "last_name", "password1", "password2",
                "is_active", "is_staff", "is_superuser",
            ),
        }),
    )

    @admin.display(description="Nombre del perfil", ordering="first_name")
    def nombre_perfil(self, obj):
        nombre = " ".join(parte for parte in (obj.first_name, obj.last_name) if parte).strip()
        return nombre or "Perfil por completar"

    @admin.display(description="Último ingreso", ordering="last_login")
    def ultimo_ingreso(self, obj):
        return localtime(obj.last_login).strftime("%d/%m/%Y %H:%M") if obj.last_login else "Sin ingresos registrados"

    def has_add_permission(self, request):
        return request.user.is_superuser

    def has_change_permission(self, request, obj=None):
        return request.user.is_superuser

    def has_delete_permission(self, request, obj=None):
        return request.user.is_superuser


User = get_user_model()
admin.site.unregister(User)
admin.site.register(User, PanelUserAdmin)


class PermisoGrupoField(forms.ModelMultipleChoiceField):
    MODELOS = {
        "user": "Cuentas del panel",
        "usuariocompartido": "Usuarios de PulgaTec",
        "registroauditoriacompartido": "Registros de auditoría",
        "listarevision": "Listas de revisión",
        "itemrevision": "Tareas de revisión",
    }
    ACCIONES = {"add": "Crear", "change": "Editar", "delete": "Eliminar", "view": "Consultar"}

    def label_from_instance(self, permission):
        modelo = self.MODELOS.get(permission.content_type.model, permission.content_type.model)
        accion = next(
            (texto for prefijo, texto in self.ACCIONES.items()
             if permission.codename.startswith(f"{prefijo}_")),
            permission.name,
        )
        return f"{modelo} · {accion}"


class GrupoPanelForm(forms.ModelForm):
    permissions = PermisoGrupoField(
        label="Acciones permitidas",
        required=False,
        queryset=Permission.objects.none(),
        help_text="Los permisos se limitan a las opciones mostradas. La gestión de roles y la activación de cuentas de PulgaTec requieren acceso de superusuario.",
        widget=FilteredSelectMultiple("acciones", is_stacked=False),
    )

    class Meta:
        model = Group
        fields = ("name", "permissions")

    def __init__(self, *args, **kwargs):
        super().__init__(*args, **kwargs)
        permisos = Permission.objects.filter(
            Q(content_type__app_label="auth", content_type__model="user",
              codename="view_user")
            | Q(content_type__app_label="admin_api",
                content_type__model__in=("usuariocompartido", "registroauditoriacompartido"),
                codename__startswith="view_")
            | Q(content_type__app_label="admin_api",
                content_type__model__in=("listarevision", "itemrevision"),
                codename__in=(
                    "add_listarevision", "change_listarevision", "delete_listarevision", "view_listarevision",
                    "add_itemrevision", "change_itemrevision", "delete_itemrevision", "view_itemrevision",
                ))
        )
        if self.instance.pk:
            permisos = Permission.objects.filter(
                Q(pk__in=permisos.values("pk")) | Q(group__pk=self.instance.pk)
            )
        self.fields["permissions"].queryset = permisos.select_related(
            "content_type"
        ).order_by("content_type__model", "codename")


class GrupoPanelAdmin(admin.ModelAdmin):
    # La gestión de grupos se realiza desde sus formularios, no con borrado masivo.
    actions = None
    list_per_page = 20
    list_max_show_all = 100
    form = GrupoPanelForm
    list_display = ("name", "cantidad_permisos")
    search_fields = ("name",)
    fieldsets = ((None, {
        "fields": ("name", "permissions"),
        "description": "Crea grupos para dar acceso limitado a integrantes del panel. Luego asigna el grupo en Cuentas del panel.",
    }),)

    def delete_view(self, request, object_id, extra_context=None):
        grupo = self.get_object(request, object_id)
        if grupo is not None:
            campo_permisos = PermisoGrupoField(queryset=Permission.objects.none(), required=False)
            permisos = grupo.permissions.select_related("content_type").order_by(
                "content_type__model", "codename"
            )
            cuentas = grupo.user_set.order_by("username")
            extra_context = {
                **(extra_context or {}),
                "permisos_asignados": [
                    campo_permisos.label_from_instance(permiso) for permiso in permisos
                ],
                "cuentas_asignadas": [
                    {
                        "usuario": cuenta.username,
                        "nombre": " ".join(
                            parte for parte in (cuenta.first_name, cuenta.last_name) if parte
                        ) or cuenta.username,
                        "correo": cuenta.email,
                    }
                    for cuenta in cuentas
                ],
            }
        return super().delete_view(request, object_id, extra_context=extra_context)

    def get_list_display(self, request):
        puede_editar = self.has_change_permission(request)
        puede_eliminar = self.has_delete_permission(request)
        if not (puede_editar or puede_eliminar):
            return self.list_display

        @admin.display(description="Acciones")
        def acciones(grupo):
            enlaces = []
            if puede_editar and self.has_change_permission(request, grupo):
                enlaces.append(format_html(
                    '<a class="admin-table-action" href="{}">Editar</a>',
                    reverse("admin:auth_group_change", args=[grupo.pk]),
                ))
            if puede_eliminar and self.has_delete_permission(request, grupo):
                enlaces.append(format_html(
                    '<a class="admin-table-action admin-table-action--danger" href="{}">Eliminar</a>',
                    reverse("admin:auth_group_delete", args=[grupo.pk]),
                ))
            return format_html(
                '<div class="admin-table-actions">{}</div>',
                format_html_join("", "{}", ((enlace,) for enlace in enlaces)),
            )

        return (*self.list_display, acciones)

    @admin.display(description="Permisos")
    def cantidad_permisos(self, grupo):
        return grupo.permissions.count()


admin.site.unregister(Group)
admin.site.register(Group, GrupoPanelAdmin)


class ConsultaCompartidaAdmin(admin.ModelAdmin):
    actions = None
    list_per_page = 20
    list_max_show_all = 100

    def changelist_view(self, request, extra_context=None):
        contexto = {
            "title": self.model._meta.verbose_name_plural[:1].upper()
            + self.model._meta.verbose_name_plural[1:],
            "subtitle": "Consulta los registros de la plataforma PulgaTec.",
            **(extra_context or {}),
        }
        return super().changelist_view(request, extra_context=contexto)

    def get_queryset(self, request):
        return super().get_queryset(request).using(settings.SHARED_DB_ALIAS)

    def has_add_permission(self, request):
        return False

    def has_change_permission(self, request, obj=None):
        return False

    def has_delete_permission(self, request, obj=None):
        return False


class CambioRolForm(forms.Form):
    rol = forms.ChoiceField(
        label="Nuevo rol", choices=AsignarRolSerializer().fields["rol"].choices.items()
    )
    password = forms.CharField(
        label="Contraseña del administrador",
        widget=forms.PasswordInput,
    )


class EstadoCuentaForm(forms.Form):
    confirmar = forms.BooleanField(
        label="Confirmo esta operación",
        required=True,
        widget=forms.CheckboxInput(attrs={"class": "account-confirm-checkbox"}),
    )


@admin.register(UsuarioCompartido)
class UsuarioCompartidoAdmin(ConsultaCompartidaAdmin):
    list_display = ("correo", "rol", "estado", "acciones")
    fields = ("correo", "nombre", "telefono", "foto_url", "rol", "activo",
              "perfil_comercial", "resumen_publicaciones", "resumen_consultas", "resumen_pedidos")
    readonly_fields = fields
    search_fields = ("correo",)
    list_filter = (TipoCuentaFilter, "activo")
    ordering = ("id",)
    list_per_page = 20

    def get_list_filter(self, request):
        if request.resolver_match and request.resolver_match.url_name in {
            "admin_api_usuariocompartido_compradores",
            "admin_api_usuariocompartido_vendedores",
        }:
            return ("activo",)
        return super().get_list_filter(request)

    def get_list_display(self, request):
        columnas = super().get_list_display(request)
        if request.user.is_superuser:
            return columnas
        return tuple(columna for columna in columnas if columna != "acciones")

    def _lista_por_rol(self, request, rol, titulo):
        parametros = request.GET.copy()
        parametros["rol"] = rol
        request.GET = parametros
        return self.changelist_view(request, extra_context={
            "title": titulo,
            "subtitle": "Cuentas de PulgaTec filtradas por tipo de usuario.",
        })

    def listar_compradores(self, request):
        return self._lista_por_rol(request, "CLIENTE", "Usuarios compradores")

    def listar_vendedores(self, request):
        return self._lista_por_rol(request, "VENDEDOR", "Usuarios vendedores")

    def _url_lista_por_rol(self, rol):
        ruta = {
            "CLIENTE": "admin:admin_api_usuariocompartido_compradores",
            "VENDEDOR": "admin:admin_api_usuariocompartido_vendedores",
        }.get(rol, "admin:admin_api_usuariocompartido_changelist")
        return reverse(ruta)

    def _correo_admin_spring(self, request):
        administradores = UsuarioCompartido.objects.using(settings.SHARED_DB_ALIAS).filter(
            rol="ADMINISTRADOR", activo=True
        )
        correo_sesion = (request.user.email or "").strip()
        if correo_sesion and administradores.filter(correo__iexact=correo_sesion).exists():
            return correo_sesion
        correos = list(administradores.order_by("id").values_list("correo", flat=True)[:2])
        return correos[0] if len(correos) == 1 else None

    @admin.display(description="Estado", boolean=True, ordering="activo")
    def estado(self, usuario):
        return usuario.activo

    @admin.display(description="Perfil comercial")
    def perfil_comercial(self, usuario):
        perfil = PerfilVendedorCompartido.objects.using(settings.SHARED_DB_ALIAS).filter(
            usuario_id=usuario.pk
        ).first()
        if perfil:
            url = reverse("admin:admin_api_perfilvendedorcompartido_change", args=(perfil.pk,))
            return format_html('<a href="{}">{}</a>', url, perfil.nombre_comercial)
        if usuario.rol == "CLIENTE":
            return "No aplica: cuenta compradora"
        return "Sin perfil comercial registrado"

    @admin.display(description="Publicaciones y stock")
    def resumen_publicaciones(self, usuario):
        datos = ProductoCompartido.objects.using(settings.SHARED_DB_ALIAS).filter(
            vendedor_id=usuario.pk
        ).aggregate(total=Sum("stock"))
        cantidad = ProductoCompartido.objects.using(settings.SHARED_DB_ALIAS).filter(
            vendedor_id=usuario.pk
        ).count()
        return f"{cantidad} publicaciones · {datos['total'] or 0} unidades en stock"

    @admin.display(description="Consultas")
    def resumen_consultas(self, usuario):
        return ConversacionCompartida.objects.using(settings.SHARED_DB_ALIAS).filter(
            Q(cliente_id=usuario.pk) | Q(vendedor_id=usuario.pk)
        ).count()

    @admin.display(description="Pedidos")
    def resumen_pedidos(self, usuario):
        return PedidoCompartido.objects.using(settings.SHARED_DB_ALIAS).filter(
            Q(cliente_id=usuario.pk) | Q(vendedor_id=usuario.pk)
        ).count()

    @admin.display(description="Acciones")
    def acciones(self, usuario):
        enlaces = []
        if usuario.activo:
            enlaces.append(format_html(
                '<a class="admin-table-action" href="{}">Cambiar rol</a>',
                reverse("admin:pulgatec_cambiar_rol", args=[usuario.pk]),
            ))
        accion = "Desactivar" if usuario.activo else "Reactivar"
        enlaces.append(format_html(
            '<a class="admin-table-action admin-table-action--secondary" href="{}">{}</a>',
            reverse("admin:pulgatec_estado_usuario", args=[usuario.pk]), accion,
        ))
        return format_html(
            '<div class="admin-table-actions">{}</div>',
            format_html_join("", "{}", ((enlace,) for enlace in enlaces)),
        )

    def get_urls(self):
        return [
            path("compradores/", self.admin_site.admin_view(self.listar_compradores),
                 name="admin_api_usuariocompartido_compradores"),
            path("vendedores/", self.admin_site.admin_view(self.listar_vendedores),
                 name="admin_api_usuariocompartido_vendedores"),
            path("<int:usuario_id>/rol/", self.admin_site.admin_view(self.asignar_rol),
                 name="pulgatec_cambiar_rol"),
            path("<int:usuario_id>/estado/", self.admin_site.admin_view(self.cambiar_estado),
                 name="pulgatec_estado_usuario"),
        ] + super().get_urls()

    def asignar_rol(self, request, usuario_id):
        if not request.user.is_superuser:
            raise PermissionDenied
        usuario = self.get_object(request, str(usuario_id))
        if usuario is None:
            raise Http404
        correo_admin = self._correo_admin_spring(request)
        if not usuario.activo:
            return TemplateResponse(request, "admin/cambiar_rol.html", {
                **self.admin_site.each_context(request),
                "title": "Cuenta inactiva",
                "usuario": usuario,
                "form": CambioRolForm(),
                "usuarios_url": self._url_lista_por_rol(usuario.rol),
                "correo_admin": correo_admin,
                "mensaje_error": "Reactiva la cuenta antes de cambiar su rol.",
            }, status=409)
        form = CambioRolForm(request.POST if request.method == "POST" else None,
                             initial={"rol": usuario.rol})
        if request.method == "POST" and form.is_valid():
            datos = form.cleaned_data
            if datos["rol"] == usuario.rol:
                form.add_error("rol", "Selecciona un rol distinto al actual.")
            elif not correo_admin:
                form.add_error(None, "No se encontró una única cuenta administradora activa en PulgaTec.")
            else:
                datos["correo"] = correo_admin
                status, result = AdminService.cambiar_rol_desde_django(usuario.pk, datos)
                if status == 200:
                    rol_nuevo = result.get("rol", datos["rol"]) if isinstance(result, dict) else datos["rol"]
                    auditoria_url = reverse("admin:admin_api_registroauditoriacompartido_changelist")
                    return TemplateResponse(request, "admin/cambiar_rol.html", {
                        **self.admin_site.each_context(request),
                        "title": "Cambio de rol registrado",
                        "usuario": usuario,
                        "guardado": True,
                        "rol_anterior": usuario.rol,
                        "rol_nuevo": rol_nuevo,
                        "usuarios_url": self._url_lista_por_rol(rol_nuevo),
                        "auditoria_url": f"{auditoria_url}?accion=CAMBIO_ROL",
                    })
                error = result.get("messages") if isinstance(result, dict) else None
                form.add_error(None, error[0] if error else "No se pudo cambiar el rol. Verifica la cuenta y la conexión con Spring.")
        return TemplateResponse(request, "admin/cambiar_rol.html", {
            **self.admin_site.each_context(request),
            "title": "Cambiar rol",
            "usuario": usuario,
            "form": form,
            "usuarios_url": self._url_lista_por_rol(usuario.rol),
            "correo_admin": correo_admin,
        })

    def cambiar_estado(self, request, usuario_id):
        if not request.user.is_superuser:
            raise PermissionDenied
        usuario = self.get_object(request, str(usuario_id))
        if usuario is None:
            raise Http404
        activar = not usuario.activo
        form = EstadoCuentaForm(request.POST if request.method == "POST" else None)
        if request.method == "POST" and form.is_valid():
            code, result = AdminService.cambiar_estado_desde_django(
                usuario.pk, request.user.email or request.user.get_username(), activar
            )
            if code == 204:
                auditoria_url = reverse("admin:admin_api_registroauditoriacompartido_changelist")
                accion = "REACTIVAR_CUENTA" if activar else "DESACTIVAR_CUENTA"
                return TemplateResponse(request, "admin/estado_usuario.html", {
                    **self.admin_site.each_context(request),
                    "title": "Cuenta reactivada" if activar else "Cuenta desactivada",
                    "usuario": usuario,
                    "activar": activar,
                    "guardado": True,
                    "usuarios_url": self._url_lista_por_rol(usuario.rol),
                    "auditoria_url": f"{auditoria_url}?accion={accion}",
                })
            error = result.get("messages") if isinstance(result, dict) else None
            form.add_error(None, error[0] if error else "No se pudo cambiar el estado. Verifica el acceso a Spring.")
        return TemplateResponse(request, "admin/estado_usuario.html", {
            **self.admin_site.each_context(request),
            "title": "Reactivar cuenta" if activar else "Desactivar cuenta",
            "usuario": usuario,
            "activar": activar,
            "form": form,
            "usuarios_url": self._url_lista_por_rol(usuario.rol),
        })


class VendedorPerfilFilter(admin.SimpleListFilter):
    title = "Vendedor"
    parameter_name = "vendedor"

    def lookups(self, request, model_admin):
        ids = model_admin.get_queryset(request).order_by().values_list(
            "usuario_id", flat=True
        )
        usuarios = UsuarioCompartido.objects.using(settings.SHARED_DB_ALIAS).filter(
            pk__in=ids
        ).order_by("correo")
        return [(str(usuario.pk), usuario.correo) for usuario in usuarios]

    def queryset(self, request, queryset):
        if self.value():
            return queryset.filter(usuario_id=self.value())
        return queryset


@admin.register(PerfilVendedorCompartido)
class PerfilVendedorAdmin(ConsultaCompartidaAdmin):
    list_display = ("nombre_comercial", "usuario", "telefono_contacto", "publicaciones")
    search_fields = ("nombre_comercial", "usuario__correo")
    list_filter = (VendedorPerfilFilter,)
    fields = ("usuario", "nombre_comercial", "descripcion", "telefono_contacto", "publicaciones")
    readonly_fields = fields

    def get_queryset(self, request):
        return super().get_queryset(request).select_related("usuario")

    @admin.display(description="Publicaciones")
    def publicaciones(self, perfil):
        return ProductoCompartido.objects.using(settings.SHARED_DB_ALIAS).filter(
            vendedor_id=perfil.usuario_id
        ).count()


class UsuarioRelacionadoFilter(admin.SimpleListFilter):
    """Filter shared records using only the clients or sellers they reference."""

    field_path = None
    def lookups(self, request, model_admin):
        ids = model_admin.get_queryset(request).order_by().values_list(
            self.field_path, flat=True
        ).distinct()
        usuarios = UsuarioCompartido.objects.using(settings.SHARED_DB_ALIAS).filter(
            pk__in=ids
        ).order_by("correo")
        return [
            (
                str(usuario.pk),
                f"{usuario.nombre} · {usuario.correo}" if usuario.nombre else usuario.correo,
            )
            for usuario in usuarios
        ]

    def queryset(self, request, queryset):
        if self.value():
            return queryset.filter(**{self.field_path: self.value()})
        return queryset


class VendedorProductoFilter(UsuarioRelacionadoFilter):
    title = "Vendedor"
    parameter_name = "vendedor"
    field_path = "vendedor_id"


class VendedorAlertaFilter(UsuarioRelacionadoFilter):
    title = "Vendedor"
    parameter_name = "vendedor"
    field_path = "producto__vendedor_id"


class VendedorPedidoFilter(UsuarioRelacionadoFilter):
    title = "Vendedor"
    parameter_name = "vendedor"
    field_path = "vendedor_id"


class ClientePedidoFilter(UsuarioRelacionadoFilter):
    title = "Cliente"
    parameter_name = "cliente"
    field_path = "cliente_id"


class VendedorConversacionFilter(UsuarioRelacionadoFilter):
    title = "Vendedor"
    parameter_name = "vendedor"
    field_path = "vendedor_id"


class ClienteConversacionFilter(UsuarioRelacionadoFilter):
    title = "Cliente"
    parameter_name = "cliente"
    field_path = "cliente_id"


class ProductoConversacionFilter(admin.SimpleListFilter):
    title = "Producto"
    parameter_name = "producto"

    def lookups(self, request, model_admin):
        ids = model_admin.get_queryset(request).order_by().values_list(
            "producto_id", flat=True
        ).distinct()
        productos = ProductoCompartido.objects.using(settings.SHARED_DB_ALIAS).filter(
            pk__in=ids
        ).order_by("nombre", "pk")
        return [(str(producto.pk), producto.nombre) for producto in productos]

    def queryset(self, request, queryset):
        if self.value():
            return queryset.filter(producto_id=self.value())
        return queryset


@admin.register(ProductoCompartido)
class ProductoCompartidoAdmin(ConsultaCompartidaAdmin):
    list_display = (
        "nombre", "vendedor", "stock", "umbral_stock", "estado", "precio", "cantidad_fotos"
    )
    search_fields = ("nombre", "vendedor__correo")
    list_filter = ("estado", "categoria", VendedorProductoFilter)
    ordering = ("id",)
    fields = ("nombre", "descripcion", "vendedor", "precio", "stock", "umbral_stock",
              "categoria", "estado", "fotos_producto")
    readonly_fields = fields

    def get_queryset(self, request):
        return super().get_queryset(request).select_related("vendedor")

    @admin.display(description="Umbral")
    def umbral_stock(self, producto):
        valor = UmbralStockCompartido.objects.using(settings.SHARED_DB_ALIAS).filter(
            producto_id=producto.pk
        ).values_list("umbral", flat=True).first()
        return valor if valor is not None else "—"

    def _urls_fotos(self, producto):
        urls = list(ImagenProductoCompartida.objects.using(settings.SHARED_DB_ALIAS).filter(
            producto_id=producto.pk
        ).order_by("id").values_list("url", flat=True))
        if producto.imagen_url and producto.imagen_url not in urls:
            urls.insert(0, producto.imagen_url)
        return urls

    @admin.display(description="Fotos")
    def cantidad_fotos(self, producto):
        return len(self._urls_fotos(producto))

    @admin.display(description="Galería")
    def fotos_producto(self, producto):
        urls = self._urls_fotos(producto)
        if not urls:
            return "—"
        enlaces = [(f"{settings.USER_API_BASE_URL}{url}", indice)
                   for indice, url in enumerate(urls, 1) if url.startswith("/imagenes/")]
        return format_html_join(" · ", '<a href="{}" target="_blank" rel="noopener">Foto {}</a>', enlaces) or "—"


class EstadoStockFilter(admin.SimpleListFilter):
    title = "Estado del stock"
    parameter_name = "estado_stock"

    def lookups(self, request, model_admin):
        return (("bajo", "Stock bajo"), ("suficiente", "Stock suficiente"))

    def queryset(self, request, queryset):
        if self.value() == "bajo":
            return queryset.filter(producto__stock__lte=F("umbral"))
        if self.value() == "suficiente":
            return queryset.filter(producto__stock__gt=F("umbral"))
        return queryset


@admin.register(UmbralStockCompartido)
class UmbralStockAdmin(ConsultaCompartidaAdmin):
    list_display = (
        "producto", "vendedor", "stock_actual", "umbral", "estado_stock",
        "aviso_emitido", "alertas_emitidas",
    )
    search_fields = ("producto__nombre", "producto__vendedor__correo")
    list_filter = (EstadoStockFilter, VendedorAlertaFilter)
    ordering = ("producto__nombre",)
    fieldsets = (
        ("Publicación y responsable", {
            "description": "Producto publicado y vendedor responsable de mantener su stock.",
            "fields": ("producto_enlace", "vendedor_enlace", "tienda_vendedor"),
        }),
        ("Situación del inventario", {
            "description": "El stock se considera bajo cuando llega al umbral o queda por debajo.",
            "fields": ("stock_actual", "umbral", "estado_stock"),
        }),
        ("Avisos", {
            "description": (
                "El indicador confirma si ya se emitió un aviso en el episodio actual; "
                "el contador conserva los episodios notificados."
            ),
            "fields": ("aviso_emitido", "alertas_emitidas", "fecha_actualizacion"),
        }),
    )
    readonly_fields = (
        "producto_enlace", "vendedor_enlace", "tienda_vendedor", "stock_actual",
        "umbral", "estado_stock", "aviso_emitido", "alertas_emitidas", "fecha_actualizacion",
    )

    def get_queryset(self, request):
        return super().get_queryset(request).select_related("producto", "producto__vendedor")

    @admin.display(description="Producto")
    def producto_enlace(self, alerta):
        url = reverse("admin:admin_api_productocompartido_change", args=(alerta.producto_id,))
        return format_html('<a href="{}">{} · #{}</a>', url, alerta.producto.nombre, alerta.producto_id)

    @admin.display(description="Vendedor", ordering="producto__vendedor__correo")
    def vendedor(self, alerta):
        return alerta.producto.vendedor.correo

    @admin.display(description="Vendedor")
    def vendedor_enlace(self, alerta):
        vendedor = alerta.producto.vendedor
        url = reverse("admin:admin_api_usuariocompartido_change", args=(vendedor.pk,))
        nombre = vendedor.nombre or vendedor.correo
        return format_html('<a href="{}">{} · {}</a>', url, nombre, vendedor.correo)

    @admin.display(description="Tienda del vendedor")
    def tienda_vendedor(self, alerta):
        perfil = PerfilVendedorCompartido.objects.using(settings.SHARED_DB_ALIAS).filter(
            usuario_id=alerta.producto.vendedor_id
        ).first()
        if not perfil:
            return "Sin perfil comercial registrado"
        url = reverse("admin:admin_api_perfilvendedorcompartido_change", args=(perfil.pk,))
        return format_html('<a href="{}">{}</a>', url, perfil.nombre_comercial)

    @admin.display(description="Stock actual")
    def stock_actual(self, alerta):
        return alerta.producto.stock

    @admin.display(description="Estado del stock", ordering="producto__stock")
    def estado_stock(self, alerta):
        bajo = alerta.producto.stock <= alerta.umbral
        texto = "Stock bajo" if bajo else "Stock suficiente"
        clase = "stock-status stock-status--low" if bajo else "stock-status stock-status--ok"
        return format_html('<span class="{}">{}</span>', clase, texto)

    @admin.display(description="Aviso emitido", boolean=True)
    def aviso_emitido(self, alerta):
        valor = alerta.alerta_disparada
        return bool(int.from_bytes(valor)) if isinstance(valor, bytes) else bool(valor)


@admin.register(PedidoCompartido)
class PedidoCompartidoAdmin(ConsultaCompartidaAdmin):
    list_display = ("id", "cliente", "vendedor", "estado", "estado_pago", "total", "fecha_pedido")
    search_fields = ("cliente__correo", "vendedor__correo", "id")
    list_filter = (
        "estado", "estado_pago", "metodo_pago", VendedorPedidoFilter, ClientePedidoFilter
    )
    # Django agrega la PK como desempate determinista sin mostrar una segunda
    # prioridad de ordenamiento en el encabezado.
    ordering = ("-fecha",)
    fields = ("id", "cliente", "vendedor", "fecha", "estado", "estado_pago", "metodo_pago",
              "total", "productos_comprados", "coordinacion_entrega")
    readonly_fields = fields

    def get_queryset(self, request):
        return super().get_queryset(request).select_related("cliente", "vendedor")

    @admin.display(description="Fecha del pedido", ordering="fecha")
    def fecha_pedido(self, pedido):
        return date_format(localtime(pedido.fecha), "j M Y, H:i")

    @admin.display(description="Productos comprados")
    def productos_comprados(self, pedido):
        detalles = DetallePedidoCompartido.objects.using(settings.SHARED_DB_ALIAS).filter(
            pedido_id=pedido.pk
        ).select_related("producto")
        return format_html_join("", "<p>{} × {} · S/ {}</p>",
                                ((detalle.cantidad, detalle.producto.nombre, detalle.precio_unitario)
                                 for detalle in detalles)) or "—"

    @admin.display(description="Coordinación de entrega")
    def coordinacion_entrega(self, pedido):
        mensajes = MensajeEntregaCompartido.objects.using(settings.SHARED_DB_ALIAS).filter(
            pedido_id=pedido.pk
        ).select_related("autor").order_by("fecha", "id")
        return format_html_join("", "<p><strong>{}</strong>: {}</p>",
                                ((mensaje.autor.correo, mensaje.texto) for mensaje in mensajes)) or "—"


@admin.register(ConversacionCompartida)
class ConversacionCompartidaAdmin(ConsultaCompartidaAdmin):
    list_display = (
        "id", "cliente", "vendedor", "producto", "cantidad_mensajes", "fecha_creacion_local"
    )
    search_fields = ("cliente__correo", "vendedor__correo", "producto__nombre")
    list_filter = (
        ClienteConversacionFilter, VendedorConversacionFilter,
        ProductoConversacionFilter, "fecha_creacion",
    )
    sortable_by = ("fecha_creacion_local",)
    # La PK sigue resolviendo empates internamente; así el usuario ve un solo
    # criterio de orden de fecha; los filtros permiten encontrar conversaciones
    # por cliente, vendedor, producto o fecha.
    ordering = ("-fecha_creacion",)
    fields = ("cliente", "vendedor", "producto", "fecha_creacion", "historial_mensajes")
    readonly_fields = fields

    def get_queryset(self, request):
        return super().get_queryset(request).select_related("cliente", "vendedor", "producto")

    @admin.display(description="Fecha de creación", ordering="fecha_creacion")
    def fecha_creacion_local(self, conversacion):
        return date_format(localtime(conversacion.fecha_creacion), "j M Y, H:i")

    @admin.display(description="Mensajes")
    def cantidad_mensajes(self, conversacion):
        return MensajeCompartido.objects.using(settings.SHARED_DB_ALIAS).filter(
            conversacion_id=conversacion.pk
        ).count()

    @admin.display(description="Historial de la consulta")
    def historial_mensajes(self, conversacion):
        mensajes = MensajeCompartido.objects.using(settings.SHARED_DB_ALIAS).filter(
            conversacion_id=conversacion.pk
        ).select_related("emisor").order_by("fecha", "id")
        return format_html_join("", "<p><strong>{}</strong>: {}</p>",
                                ((mensaje.emisor.correo, mensaje.contenido) for mensaje in mensajes)) or "—"


ACCIONES_AUDITORIA = {
    "CAMBIO_ROL": "Cambio de rol",
    "DESACTIVAR_CUENTA": "Cuenta desactivada",
    "REACTIVAR_CUENTA": "Cuenta reactivada",
    "LOGIN": "Inicio de sesión",
    "LOGOUT": "Cierre de sesión",
}


class AccionAuditoriaFilter(admin.SimpleListFilter):
    title = "acción"
    parameter_name = "accion"

    def lookups(self, request, model_admin):
        acciones = model_admin.get_queryset(request).order_by("accion").values_list("accion", flat=True).distinct()
        return [(accion, ACCIONES_AUDITORIA.get(accion, accion)) for accion in acciones]

    def queryset(self, request, queryset):
        if self.value():
            return queryset.filter(accion=self.value())
        return queryset


@admin.register(RegistroAuditoriaCompartido)
class RegistroAuditoriaAdmin(ConsultaCompartidaAdmin):
    list_display = ("accion_visible", "realizado_por", "usuario_afectado", "cambio", "fecha_local")
    fields = ("accion_visible", "realizado_por", "usuario_afectado", "cambio", "fecha_local")
    readonly_fields = fields
    search_fields = ("usuario",)
    list_filter = (AccionAuditoriaFilter, "fecha")
    ordering = ("-fecha",)

    def get_queryset(self, request):
        queryset = super().get_queryset(request)
        correo_afectado = UsuarioCompartido.objects.using(settings.SHARED_DB_ALIAS).filter(
            pk=OuterRef("usuario_afectado_id")
        ).values("correo")[:1]
        return queryset.annotate(correo_afectado=Subquery(correo_afectado))

    @admin.display(description="Acción", ordering="accion")
    def accion_visible(self, registro):
        return ACCIONES_AUDITORIA.get(registro.accion, registro.accion)

    @admin.display(description="Realizado por", ordering="usuario")
    def realizado_por(self, registro):
        return registro.usuario

    @admin.display(description="Cuenta afectada", ordering="correo_afectado")
    def usuario_afectado(self, registro):
        correo = getattr(registro, "correo_afectado", None)
        if correo:
            return correo
        if registro.usuario_afectado_id:
            return f"ID {registro.usuario_afectado_id}"
        return "—"

    @admin.display(description="Cambio")
    def cambio(self, registro):
        anterior = registro.valor_anterior
        nuevo = registro.valor_nuevo
        if anterior is None and nuevo is None:
            return "—"
        etiquetas = {"ACTIVA": "Activa", "INACTIVA": "Inactiva"}
        anterior = etiquetas.get(anterior, anterior or "—")
        nuevo = etiquetas.get(nuevo, nuevo or "—")
        return f"{anterior} → {nuevo}"

    @admin.display(description="Fecha y hora", ordering="fecha")
    def fecha_local(self, registro):
        return date_format(localtime(registro.fecha), "j M Y, H:i")


class ItemRevisionInline(admin.TabularInline):
    model = ItemRevision
    extra = 1


@admin.register(ListaRevision)
class ListaRevisionAdmin(admin.ModelAdmin):
    list_display = ("nombre", "fecha")
    actions = None
    list_per_page = 20
    list_max_show_all = 100
    search_fields = ("nombre",)
    list_filter = ("fecha",)

    def get_list_display(self, request):
        puede_editar = self.has_change_permission(request)
        puede_eliminar = self.has_delete_permission(request)
        if not (puede_editar or puede_eliminar):
            return self.list_display

        def acciones(lista):
            enlaces = []
            if puede_editar:
                enlaces.append(format_html(
                    '<a class="admin-table-action" href="{}">Editar</a>',
                    reverse("admin:admin_api_listarevision_change", args=[lista.pk]),
                ))
            if puede_eliminar:
                enlaces.append(format_html(
                    '<a class="admin-table-action admin-table-action--danger" href="{}">Eliminar</a>',
                    reverse("admin:admin_api_listarevision_delete", args=[lista.pk]),
                ))
            return format_html(
                '<div class="admin-table-actions">{}</div>',
                format_html_join("", "{}", ((enlace,) for enlace in enlaces)),
            )

        acciones.short_description = "Acciones"
        return (*self.list_display, acciones)
    inlines = (ItemRevisionInline,)
