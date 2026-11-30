from functools import wraps

from django import forms
from django.contrib.admin import AdminSite
from django.contrib import messages
from django.contrib.auth import get_user_model
from django.core.exceptions import PermissionDenied
from django.shortcuts import redirect
from django.template.response import TemplateResponse
from django.urls import path, reverse
from django.utils.timezone import localtime


class MiPerfilForm(forms.ModelForm):
    first_name = forms.CharField(label="Nombre", max_length=150)
    last_name = forms.CharField(label="Apellidos", max_length=150, required=False)

    class Meta:
        model = get_user_model()
        fields = ("first_name", "last_name")


class PulgaTecAdminSite(AdminSite):
    site_header = "Administración de PulgaTec"
    site_title = "PulgaTec"
    index_title = "Gestión de PulgaTec"
    site_url = None

    def get_urls(self):
        urls = super().get_urls()
        custom_urls = [
            path("mi-perfil/", self.admin_view(self.mi_perfil), name="mi_perfil"),
            path("mi-perfil/editar/", self.admin_view(self.editar_mi_perfil), name="editar_mi_perfil"),
        ]
        return custom_urls + urls

    def mi_perfil(self, request):
        user = request.user
        contexto = {
            **self.each_context(request),
            "title": "Mi perfil",
            "perfil_nombre": user.get_full_name().strip() or user.get_username(),
            "ultimo_ingreso": localtime(user.last_login) if user.last_login else None,
            "fecha_alta": localtime(user.date_joined),
            "grupos_perfil": list(user.groups.order_by("name").values_list("name", flat=True)),
        }
        return TemplateResponse(request, "admin/mi_perfil.html", contexto)

    def editar_mi_perfil(self, request):
        form = MiPerfilForm(
            data=request.POST if request.method == "POST" else None,
            instance=request.user,
        )
        if request.method == "POST" and form.is_valid():
            form.save()
            messages.success(request, "Tu perfil se actualizó correctamente.")
            return redirect("admin:mi_perfil")
        return TemplateResponse(
            request,
            "admin/mi_perfil_editar.html",
            {
                **self.each_context(request),
                "title": "Editar mi perfil",
                "form": form,
                "guardado": False,
            },
        )

    def admin_view(self, view, cacheable=False):
        protected_view = super().admin_view(view, cacheable=cacheable)

        @wraps(view)
        def view_with_permission_message(request, *args, **kwargs):
            try:
                return protected_view(request, *args, **kwargs)
            except PermissionDenied:
                return TemplateResponse(
                    request,
                    "admin/permission_denied.html",
                    {
                        **self.each_context(request),
                        "title": "Acceso restringido",
                        "dashboard_url": reverse("admin:index"),
                    },
                    status=403,
                )

        return view_with_permission_message

    def get_app_list(self, request, app_label=None):
        apps = super().get_app_list(request, app_label)
        for app in apps:
            modelos = []
            for model in app["models"]:
                etiqueta = model["model"]._meta.label_lower
                if etiqueta == "auth.user":
                    model["name"] = "Cuentas del panel"
                    modelos.append(model)
                    continue
                if etiqueta == "admin_api.usuariocompartido":
                    for nombre, ruta, object_name in (
                        (
                            "Usuarios compradores",
                            "admin:admin_api_usuariocompartido_compradores",
                            "UsuariosCompradores",
                        ),
                        (
                            "Usuarios vendedores",
                            "admin:admin_api_usuariocompartido_vendedores",
                            "UsuariosVendedores",
                        ),
                    ):
                        modelos.append({
                            **model,
                            "name": nombre,
                            "object_name": object_name,
                            "admin_url": reverse(ruta),
                            "add_url": None,
                            "view_only": True,
                        })
                    continue
                modelos.append(model)
            app["models"] = modelos
        return apps
