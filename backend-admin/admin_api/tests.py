from datetime import datetime, timezone
from unittest.mock import call, patch

from django.contrib.auth import get_user_model
from django.contrib.auth.models import Group, Permission

from django.db import connection
from django.test import SimpleTestCase, TestCase, TransactionTestCase
from django.urls import reverse
from rest_framework.test import APIClient

from .models import (
    ConversacionCompartida, DetallePedidoCompartido, ImagenProductoCompartida,
    ListaRevision, MensajeCompartido, MensajeEntregaCompartido, PedidoCompartido,
    PerfilVendedorCompartido, ProductoCompartido, RegistroAuditoriaCompartido,
    UmbralStockCompartido, UsuarioCompartido,
)
from .services import AdminService


class AdminEndpointsTests(SimpleTestCase):
    def setUp(self):
        self.client = APIClient()
        self.client.credentials(HTTP_AUTHORIZATION="Bearer opaque-test-session")

    @patch("admin_api.services.UserApiRepository.leer_usuarios")
    @patch("admin_api.services.UserApiRepository.autenticar_administrador")
    def test_admin_lista_usuarios_directo_de_bd_sin_campos_sensibles(self, authenticate, reader):
        authenticate.return_value = (200, b'{"id":1,"correo":"admin@example.test","rol":"ADMINISTRADOR"}')
        reader.return_value = [{"id": 1, "correo": "admin@example.test", "rol": "ADMINISTRADOR", "permisos": []}]
        response = self.client.get("/api/admin/usuarios")
        self.assertEqual(response.status_code, 200)
        self.assertEqual(response.json()[0]["correo"], "admin@example.test")
        self.assertNotIn("password", response.content.decode().lower())
        self.assertNotIn("token", response.content.decode().lower())
        authenticate.assert_called_once_with("Bearer opaque-test-session")
        reader.assert_called_once_with()

    @patch("admin_api.services.UserApiRepository.asignar_rol")
    @patch("admin_api.services.UserApiRepository.autenticar_administrador")
    def test_admin_delega_cambio_de_rol_solo_a_api_interna(self, authenticate, internal):
        authenticate.return_value = (200, b'{"id":1,"correo":"admin@example.test","rol":"ADMINISTRADOR"}')
        internal.return_value = (200, b'{"id":2,"correo":"u@example.test","rol":"CLIENTE"}')
        for role in ("CLIENTE", "VENDEDOR", "ADMINISTRADOR"):
            response = self.client.patch(
                "/api/admin/usuarios/2/rol", {"rol": role}, format="json"
            )
            self.assertEqual(response.status_code, 200)
            self.assertEqual(internal.call_args.args, (2, "Bearer opaque-test-session", {"rol": role}))

    def test_rol_desconocido_es_400_sin_llamar_spring(self):
        with patch("admin_api.views.AdminService.asignar_rol") as upstream:
            response = self.client.patch(
                "/api/admin/usuarios/2/rol", {"rol": "SUPERADMIN"}, format="json"
            )
        self.assertEqual(response.status_code, 400)
        upstream.assert_not_called()

    @patch("admin_api.services.UserApiRepository.asignar_rol")
    @patch("admin_api.services.UserApiRepository.autenticar_administrador")
    def test_usuario_inexistente_se_propaga_como_404(self, authenticate, internal):
        authenticate.return_value = (200, b'{"id":1,"correo":"admin@example.test","rol":"ADMINISTRADOR"}')
        internal.return_value = (404, b'{"status":404,"error":"No encontrado"}')
        response = self.client.patch(
            "/api/admin/usuarios/999/rol", {"rol": "VENDEDOR"}, format="json"
        )
        self.assertEqual(response.status_code, 404)

    @patch("admin_api.services.UserApiRepository.asignar_rol")
    @patch("admin_api.services.UserApiRepository.autenticar_administrador")
    def test_cliente_y_vendedor_no_llegan_a_escritura(self, authenticate, internal):
        for role in ("CLIENTE", "VENDEDOR"):
            authenticate.return_value = (200, f'{{"id":2,"correo":"u@example.test","rol":"{role}"}}'.encode())
            response = self.client.patch(
                "/api/admin/usuarios/2/rol", {"rol": "ADMINISTRADOR"}, format="json"
            )
            self.assertEqual(response.status_code, 403)
        internal.assert_not_called()

    @patch("admin_api.services.UserApiRepository.leer_auditoria")
    @patch("admin_api.services.UserApiRepository.autenticar_administrador")
    def test_auditoria_directa_paginada_y_campos_publicos(self, authenticate, reader):
        authenticate.return_value = (200, b'{"id":1,"correo":"admin@example.test","rol":"ADMINISTRADOR"}')
        reader.return_value = {"contenido": [{"id": 1, "accion": "LOGIN", "usuario": "u@example.test", "fecha": "2026-10-16T00:00:00Z"}], "pagina": 0, "tamano": 20, "totalElementos": 1, "totalPaginas": 1}
        response = self.client.get("/api/admin/auditoria?page=0&size=20")
        self.assertEqual(response.status_code, 200)
        self.assertEqual(response.json()["contenido"][0]["accion"], "LOGIN")
        body = response.content.decode().lower()
        for secret in ("password", "passwordhash", "token", "recovery"):
            self.assertNotIn(secret, body)
        reader.assert_called_once_with(0, 20)

    @patch("admin_api.services.UserApiRepository.leer_auditoria")
    @patch("admin_api.services.UserApiRepository.autenticar_administrador")
    def test_auditoria_vacia_se_conserva(self, authenticate, reader):
        authenticate.return_value = (200, b'{"id":1,"correo":"admin@example.test","rol":"ADMINISTRADOR"}')
        reader.return_value = {"contenido": [], "pagina": 0, "tamano": 20, "totalElementos": 0, "totalPaginas": 0}
        response = self.client.get("/api/admin/auditoria")
        self.assertEqual(response.status_code, 200)
        self.assertEqual(response.json()["contenido"], [])

    @patch("admin_api.services.UserApiRepository.autenticar_administrador")
    def test_no_auth_y_roles_sin_permiso_dan_401_403(self, authenticate):
        casos = [
            ("get", "/api/admin/usuarios", None),
            ("patch", "/api/admin/usuarios/2/rol", {"rol": "VENDEDOR"}),
            ("get", "/api/admin/auditoria", None),
        ]
        self.client.credentials()
        authenticate.return_value = (401, b'{"status":401,"error":"No autenticado"}')
        for metodo, ruta, body in casos:
            if body:
                respuesta = getattr(self.client, metodo)(ruta, body, format="json")
            else:
                respuesta = getattr(self.client, metodo)(ruta)
            self.assertEqual(respuesta.status_code, 401, f"{metodo.upper()} {ruta} sin token")

        self.client.credentials(HTTP_AUTHORIZATION="Bearer user-session")
        authenticate.return_value = (200, b'{"id":2,"correo":"user@example.test","rol":"CLIENTE"}')
        for metodo, ruta, body in casos:
            if body:
                respuesta = getattr(self.client, metodo)(ruta, body, format="json")
            else:
                respuesta = getattr(self.client, metodo)(ruta)
            self.assertEqual(respuesta.status_code, 403, f"{metodo.upper()} {ruta} sin rol ADMINISTRADOR")

    @patch("admin_api.services.UserApiRepository.leer_auditoria")
    @patch("admin_api.services.UserApiRepository.autenticar_administrador")
    def test_parametros_auditoria_invalidos_son_validados_en_django(self, authenticate, reader):
        authenticate.return_value = (200, b'{"id":1,"correo":"admin@example.test","rol":"ADMINISTRADOR"}')
        response = self.client.get("/api/admin/auditoria?page=-1&size=101")
        self.assertEqual(response.status_code, 400)
        reader.assert_not_called()


class AdminServiceFailureTests(SimpleTestCase):
    def test_respuesta_no_json_del_upstream_es_502(self):
        from admin_api.services import AdminService

        with patch("admin_api.services.UserApiRepository.autenticar_administrador", return_value=(200, b"not-json")):
            code, data = AdminService.listar_usuarios("Bearer token")
        self.assertEqual(code, 502)
        self.assertEqual(data["error"], "Respuesta inválida del backend de usuarios.")


class MySqlSharedReadTests(TransactionTestCase):
    """Ejercita modelos managed=False sobre tablas de prueba aisladas en SQLite."""

    @classmethod
    def setUpClass(cls):
        super().setUpClass()
        with connection.schema_editor() as editor:
            editor.create_model(UsuarioCompartido)
            editor.create_model(RegistroAuditoriaCompartido)

    @classmethod
    def tearDownClass(cls):
        with connection.schema_editor() as editor:
            editor.delete_model(RegistroAuditoriaCompartido)
            editor.delete_model(UsuarioCompartido)
        super().tearDownClass()

    def setUp(self):
        UsuarioCompartido.objects.create(id=50, correo="safe@example.test", rol="ADMINISTRADOR")
        UsuarioCompartido.objects.create(id=51, correo="afectado@example.test", rol="CLIENTE")
        RegistroAuditoriaCompartido.objects.create(
            id=101, accion="LOGIN", usuario="safe@example.test",
            fecha=datetime(2026, 10, 16, 9, 0, tzinfo=timezone.utc),
        )
        RegistroAuditoriaCompartido.objects.create(
            id=102, accion="CAMBIO_ROL", usuario="safe@example.test",
            usuario_afectado_id=51, valor_anterior="CLIENTE", valor_nuevo="VENDEDOR",
            fecha=datetime(2026, 10, 16, 10, 0, tzinfo=timezone.utc),
        )

    def tearDown(self):
        RegistroAuditoriaCompartido.objects.all().delete()
        UsuarioCompartido.objects.all().delete()
        super().tearDown()

    @patch("admin_api.repositories.UserApiRepository.autenticar_administrador")
    def test_bd_compartida_lee_usuario_sin_hash(self, authenticate):
        authenticate.return_value = (200, b'{"id":1,"correo":"admin@example.test","rol":"ADMINISTRADOR"}')
        code, users = AdminService.listar_usuarios("Bearer test-token")
        self.assertEqual(code, 200)
        self.assertEqual(users[0]["correo"], "safe@example.test")
        self.assertEqual(users[0]["rol"], "ADMINISTRADOR")
        self.assertNotIn("passwordHash", users[0])

    @patch("admin_api.repositories.UserApiRepository.autenticar_administrador")
    def test_bd_compartida_lee_auditoria_mas_reciente_primero(self, authenticate):
        authenticate.return_value = (200, b'{"id":1,"correo":"admin@example.test","rol":"ADMINISTRADOR"}')
        code, result = AdminService.listar_auditoria("?page=0&size=1", "Bearer test-token")
        self.assertEqual(code, 200)
        self.assertEqual(result["contenido"][0]["accion"], "CAMBIO_ROL")
        self.assertEqual(result["contenido"][0]["usuarioAfectadoId"], 51)
        self.assertEqual(result["contenido"][0]["valorAnterior"], "CLIENTE")
        self.assertEqual(result["contenido"][0]["valorNuevo"], "VENDEDOR")
        self.assertEqual(result["totalElementos"], 2)
        self.assertNotIn("passwordHash", str(result))

    @patch("admin_api.repositories.UserApiRepository.autenticar_administrador")
    def test_lectura_compartida_requiere_rol_admin(self, authenticate):
        authenticate.return_value = (200, b'{"id":1,"correo":"user@example.test","rol":"CLIENTE"}')
        code, _ = AdminService.listar_usuarios("Bearer client-token")
        self.assertEqual(code, 403)

    @patch("admin_api.repositories.UserApiRepository.autenticar_administrador")
    def test_paginacion_rechaza_parametros_invalidos(self, authenticate):
        authenticate.return_value = (200, b'{"id":1,"correo":"admin@example.test","rol":"ADMINISTRADOR"}')
        code, _ = AdminService.listar_auditoria("?page=-1&size=101", "Bearer test-token")
        self.assertEqual(code, 400)

    @patch("admin_api.repositories.UserApiRepository.asignar_rol")
    @patch("admin_api.repositories.UserApiRepository.request")
    def test_admin_django_lista_filtra_y_delega_cambio_de_rol(self, request_spring, assign):
        self.client.force_login(get_user_model().objects.create_superuser("operador"))
        users_url = reverse("admin:admin_api_usuariocompartido_changelist")
        users = self.client.get(users_url, {"q": "safe@", "rol": "ADMINISTRADOR"})
        self.assertContains(users, "safe@example.test")
        self.assertContains(users, "Acciones")
        self.assertContains(users, "Cambiar rol")
        self.assertContains(users, "Desactivar")
        audit_url = reverse("admin:admin_api_registroauditoriacompartido_changelist")
        audit = self.client.get(audit_url, {"accion": "CAMBIO_ROL"})
        self.assertEqual(audit.context["cl"].result_count, 1)
        detalle_auditoria = self.client.get(reverse(
            "admin:admin_api_registroauditoriacompartido_change", args=[102]
        ))
        self.assertContains(detalle_auditoria, "Realizado por:")
        self.assertContains(detalle_auditoria, "safe@example.test")
        self.assertContains(detalle_auditoria, "Cuenta afectada:")
        self.assertContains(detalle_auditoria, "afectado@example.test")
        self.assertContains(detalle_auditoria, "CLIENTE → VENDEDOR")

        request_spring.side_effect = [
            (200, b'{"token":"sesion-temporal"}'),
            (200, b'{"rol":"ADMINISTRADOR"}'),
            (200, b'{}'),
        ]
        assign.return_value = (200, b'{"rol":"VENDEDOR"}')
        role_url = reverse("admin:pulgatec_cambiar_rol", args=[50])
        formulario = self.client.get(role_url)
        self.assertContains(formulario, "Guardar cambio")
        self.assertContains(formulario, "Administrador que autoriza")
        self.assertContains(formulario, "safe@example.test")
        self.assertContains(formulario, "Contraseña del administrador")
        self.assertNotContains(formulario, "Correo del administrador de PulgaTec")
        self.assertContains(formulario, 'id="guardar-cambio-rol" type="submit" value="Guardar cambio" disabled')
        response = self.client.post(role_url, {
            "rol": "VENDEDOR", "password": "clave-de-prueba",
        })
        self.assertEqual(response.status_code, 200)
        self.assertContains(response, "El rol se actualizó correctamente")
        self.assertContains(response, "Rol anterior")
        self.assertContains(response, "Rol nuevo")
        self.assertContains(response, f'{audit_url}?accion=CAMBIO_ROL')
        self.assertContains(
            response,
            reverse("admin:admin_api_usuariocompartido_vendedores"),
        )
        assign.assert_called_once_with(50, "Bearer sesion-temporal", {"rol": "VENDEDOR"})
        self.assertEqual(request_spring.call_args_list, [
            call("/api/auth/login", method="POST",
                 body={"correo": "safe@example.test", "password": "clave-de-prueba"}),
            call("/api/auth/me", authorization="Bearer sesion-temporal"),
            call("/api/auth/logout", method="POST", authorization="Bearer sesion-temporal"),
        ])

    def test_usuarios_tienen_busqueda_filtros_y_paginacion(self):
        self.client.force_login(get_user_model().objects.create_superuser("operador"))
        UsuarioCompartido.objects.bulk_create([
            UsuarioCompartido(id=100 + index, correo=f"cliente{index}@example.test", rol="CLIENTE")
            for index in range(26)
        ])

        url = reverse("admin:admin_api_usuariocompartido_changelist")
        primera_pagina = self.client.get(url, {"q": "cliente", "rol": "CLIENTE", "p": "1"})
        self.assertEqual(primera_pagina.status_code, 200)
        self.assertContains(primera_pagina, "26 usuarios de PulgaTec")
        self.assertContains(primera_pagina, "Comprador")
        self.assertContains(primera_pagina, "Vendedor")
        self.assertContains(primera_pagina, 'href="?p=2')
        segunda_pagina = self.client.get(url, {"q": "cliente", "rol": "CLIENTE", "p": "2"})
        self.assertEqual(segunda_pagina.status_code, 200)
        self.assertContains(segunda_pagina, "cliente25@example.test")

    def test_cambio_de_rol_mismo_valor_no_llama_a_spring(self):
        self.client.force_login(get_user_model().objects.create_superuser("operador"))
        role_url = reverse("admin:pulgatec_cambiar_rol", args=[50])
        with patch("admin_api.admin.AdminService.cambiar_rol_desde_django") as change_role:
            response = self.client.post(role_url, {
                "rol": "ADMINISTRADOR", "password": "clave-de-prueba",
            })
        self.assertEqual(response.status_code, 200)
        self.assertContains(response, "Selecciona un rol distinto al actual.")
        change_role.assert_not_called()

    def test_error_de_spring_se_muestra_y_no_indica_rol_actualizado(self):
        self.client.force_login(get_user_model().objects.create_superuser("operador"))
        role_url = reverse("admin:pulgatec_cambiar_rol", args=[50])
        with patch("admin_api.admin.AdminService.cambiar_rol_desde_django", return_value=(
            503, {"messages": ["No fue posible completar el cambio de rol."]}
        )):
            response = self.client.post(role_url, {
                "rol": "VENDEDOR", "password": "clave-de-prueba",
            })
        self.assertEqual(response.status_code, 200)
        self.assertContains(response, "No fue posible completar el cambio de rol.")
        self.assertContains(response, "Rol actual")
        self.assertContains(response, "ADMINISTRADOR")
        self.assertNotContains(response, "Cambio de rol registrado")

    def test_cambio_de_rol_rechaza_personal_sin_superusuario(self):
        staff = get_user_model().objects.create_user("staff", is_staff=True)
        self.client.force_login(staff)
        response = self.client.get(reverse("admin:pulgatec_cambiar_rol", args=[50]))
        self.assertEqual(response.status_code, 403)
        self.assertContains(response, "No tienes permiso para realizar esta acción", status_code=403)


class PermisosPanelUsuariosTests(TransactionTestCase):
    """Las cuentas de consulta no deben ver acciones que acabarían en un 403."""

    @classmethod
    def setUpClass(cls):
        super().setUpClass()
        with connection.schema_editor() as editor:
            editor.create_model(UsuarioCompartido)

    @classmethod
    def tearDownClass(cls):
        with connection.schema_editor() as editor:
            editor.delete_model(UsuarioCompartido)
        super().tearDownClass()

    def test_soporte_solo_lectura_no_ve_acciones_y_403_es_amigable(self):
        comprador = UsuarioCompartido.objects.create(
            id=301, correo="comprador@example.test", rol="CLIENTE", activo=True,
        )
        soporte = get_user_model().objects.create_user(
            "soporte@example.test", email="soporte@example.test", is_staff=True,
        )
        permiso = Permission.objects.get(
            content_type__app_label="admin_api",
            content_type__model="usuariocompartido",
            codename="view_usuariocompartido",
        )
        soporte.user_permissions.add(permiso)
        self.client.force_login(soporte)

        listado = self.client.get(reverse("admin:admin_api_usuariocompartido_compradores"))
        self.assertEqual(listado.status_code, 200)
        self.assertContains(listado, comprador.correo)
        self.assertNotContains(listado, "Cambiar rol")
        self.assertNotContains(listado, "Desactivar")

        for url in (
            reverse("admin:pulgatec_cambiar_rol", args=[comprador.pk]),
            reverse("admin:pulgatec_estado_usuario", args=[comprador.pk]),
        ):
            respuesta = self.client.get(url)
            self.assertEqual(respuesta.status_code, 403, msg=url)
            self.assertContains(
                respuesta,
                "No tienes permiso para realizar esta acción",
                status_code=403,
            )

    def test_permisos_directos_no_permiten_editar_o_borrar_cuentas_del_panel(self):
        operador = get_user_model().objects.create_user(
            "operador@example.test", email="operador@example.test", is_staff=True,
        )
        operador.user_permissions.add(*Permission.objects.filter(
            content_type__app_label="auth",
            content_type__model="user",
            codename__in=("change_user", "delete_user"),
        ))
        objetivo = get_user_model().objects.create_user(
            "cuenta@example.test", email="cuenta@example.test",
        )
        self.client.force_login(operador)

        change_url = reverse("admin:auth_user_change", args=[objetivo.pk])
        vista = self.client.get(change_url)
        self.assertEqual(vista.status_code, 200)
        self.assertContains(vista, objetivo.email)
        self.assertNotContains(vista, 'name="_save"')

        casos = (
            (change_url, lambda url: self.client.post(url, {"username": "cuenta@example.test"})),
            (reverse("admin:auth_user_delete", args=[objetivo.pk]), self.client.get),
        )
        for url, solicitar in casos:
            respuesta = solicitar(url)
            self.assertEqual(respuesta.status_code, 403, msg=url)
            self.assertContains(
                respuesta,
                "No tienes permiso para realizar esta acción",
                status_code=403,
            )

    def test_grupo_solo_consulta_no_muestra_acciones_de_edicion(self):
        operador = get_user_model().objects.create_user(
            "auditor@example.test", email="auditor@example.test", is_staff=True,
        )
        operador.user_permissions.add(Permission.objects.get(
            content_type__app_label="auth",
            content_type__model="group",
            codename="view_group",
        ))
        Group.objects.create(name="Consulta")
        self.client.force_login(operador)

        respuesta = self.client.get(reverse("admin:auth_group_changelist"))
        self.assertEqual(respuesta.status_code, 200)
        self.assertNotContains(respuesta, "Editar")
        self.assertNotContains(respuesta, "Eliminar")


class ListaRevisionAdminTests(TestCase):
    def test_lista_muestra_acciones_por_fila_sin_selector_confuso(self):
        self.client.force_login(get_user_model().objects.create_superuser("operador"))
        ListaRevision.objects.create(nombre="Revisión de pedidos")

        response = self.client.get(reverse("admin:admin_api_listarevision_changelist"))

        self.assertContains(response, "Acciones")
        self.assertContains(response, "Editar")
        self.assertContains(response, "Eliminar")
        self.assertNotContains(response, "Eliminar listas de revisión seleccionadas")

    def test_alta_guarda_el_item_en_el_formulario_de_lista(self):
        self.client.force_login(get_user_model().objects.create_superuser("operador"))
        response = self.client.post(reverse("admin:admin_api_listarevision_add"), {
            "nombre": "Revisión de pedidos",
            "items-TOTAL_FORMS": "1", "items-INITIAL_FORMS": "0",
            "items-MIN_NUM_FORMS": "0", "items-MAX_NUM_FORMS": "1000",
            "items-0-tarea": "Validar el estado del pedido", "items-0-completado": "on",
        })
        self.assertEqual(response.status_code, 302)
        item = ListaRevision.objects.get(nombre="Revisión de pedidos").items.get()
        self.assertEqual(item.tarea, "Validar el estado del pedido")
        self.assertTrue(item.completado)


class PresentacionRelacionTests(TransactionTestCase):
    """El panel muestra la relación cliente-vendedor, producto, stock y consulta."""

    modelos = (
        UsuarioCompartido, ProductoCompartido, PerfilVendedorCompartido,
        ImagenProductoCompartida, UmbralStockCompartido, PedidoCompartido,
        DetallePedidoCompartido, ConversacionCompartida, MensajeCompartido,
        MensajeEntregaCompartido,
    )

    @classmethod
    def setUpClass(cls):
        super().setUpClass()
        with connection.schema_editor() as editor:
            for modelo in cls.modelos:
                editor.create_model(modelo)

    @classmethod
    def tearDownClass(cls):
        with connection.schema_editor() as editor:
            for modelo in reversed(cls.modelos):
                editor.delete_model(modelo)
        super().tearDownClass()

    def test_panel_muestra_relacion_de_grecia_y_barzola(self):
        fecha = datetime(2026, 11, 29, 10, 0, tzinfo=timezone.utc)
        grecia = UsuarioCompartido.objects.create(correo="greciahuancob@gmail.com", rol="CLIENTE")
        barzola = UsuarioCompartido.objects.create(correo="barzola@gmail.com", rol="VENDEDOR")
        producto = ProductoCompartido.objects.create(
            nombre="Cuaderno universitario", descripcion="Cuaderno de demostración",
            precio="12.90", stock=12, categoria="Otros", estado="DISPONIBLE",
            imagen_url="/imagenes/demo/cuaderno.jpg", vendedor=barzola,
        )
        perfil_barzola = PerfilVendedorCompartido.objects.create(
            usuario=barzola, nombre_comercial="Tienda Barzola",
            descripcion="Útiles", telefono_contacto="900000000",
        )
        ImagenProductoCompartida.objects.create(producto=producto, url="/imagenes/demo/cuaderno.jpg")
        UmbralStockCompartido.objects.create(
            producto=producto, umbral=6, alerta_disparada=False,
            alertas_emitidas=0, fecha_actualizacion=fecha,
        )
        pedido = PedidoCompartido.objects.create(
            cliente=grecia, vendedor=barzola, fecha=fecha, estado="REGISTRADO",
            estado_pago="PENDIENTE_EFECTIVO", metodo_pago="EFECTIVO", total="12.90",
        )
        DetallePedidoCompartido.objects.create(
            pedido=pedido, producto=producto, cantidad=1, precio_unitario="12.90",
        )
        consulta = ConversacionCompartida.objects.create(
            cliente=grecia, vendedor=barzola, producto=producto, fecha_creacion=fecha,
        )
        MensajeCompartido.objects.create(
            conversacion=consulta, emisor=grecia, contenido="¿Está disponible?", fecha=fecha,
        )
        MensajeEntregaCompartido.objects.create(
            pedido=pedido, autor=barzola, texto="Coordinamos la entrega.", fecha=fecha,
        )
        self.client.force_login(get_user_model().objects.create_superuser("operador"))

        usuario = self.client.get(reverse("admin:admin_api_usuariocompartido_change", args=[grecia.pk]))
        self.assertContains(usuario, "Consultas:")
        self.assertContains(usuario, "Pedidos:")
        self.assertContains(usuario, "No aplica: cuenta compradora")

        compradores = self.client.get(
            reverse("admin:admin_api_usuariocompartido_compradores")
        )
        vendedores = self.client.get(
            reverse("admin:admin_api_usuariocompartido_vendedores")
        )
        self.assertEqual(compradores.status_code, 200)
        self.assertEqual(vendedores.status_code, 200)
        self.assertContains(compradores, "Usuarios compradores")
        self.assertContains(compradores, "Usuarios vendedores")
        self.assertEqual(
            list(compradores.context["cl"].queryset.values_list("pk", flat=True)),
            [grecia.pk],
        )
        self.assertEqual(
            list(vendedores.context["cl"].queryset.values_list("pk", flat=True)),
            [barzola.pk],
        )

        vendedor_vista = self.client.get(
            reverse("admin:admin_api_usuariocompartido_change", args=[barzola.pk])
        )
        self.assertContains(vendedor_vista, "Tienda Barzola")
        self.assertContains(
            vendedor_vista,
            reverse("admin:admin_api_perfilvendedorcompartido_change", args=[perfil_barzola.pk]),
        )
        perfiles_filtrados = self.client.get(
            reverse("admin:admin_api_perfilvendedorcompartido_changelist"),
            {"vendedor": barzola.pk},
        )
        self.assertEqual(
            list(perfiles_filtrados.context["cl"].queryset.values_list("pk", flat=True)),
            [perfil_barzola.pk],
        )
        producto_vista = self.client.get(reverse("admin:admin_api_productocompartido_change", args=[producto.pk]))
        self.assertContains(producto_vista, "12")
        self.assertContains(producto_vista, "Foto 1")
        pedido_vista = self.client.get(reverse("admin:admin_api_pedidocompartido_change", args=[pedido.pk]))
        self.assertContains(pedido_vista, "greciahuancob@gmail.com")
        self.assertContains(pedido_vista, "barzola@gmail.com")
        self.assertContains(pedido_vista, "Coordinamos la entrega.")
        consulta_vista = self.client.get(reverse("admin:admin_api_conversacioncompartida_change", args=[consulta.pk]))
        self.assertContains(consulta_vista, "greciahuancob@gmail.com")
        self.assertContains(consulta_vista, "barzola@gmail.com")
        self.assertContains(consulta_vista, "¿Está disponible?")

        producto_bajo = ProductoCompartido.objects.create(
            nombre="Kit de geometría", descripcion="Producto con stock bajo",
            precio="8.50", stock=4, categoria="Útiles", estado="DISPONIBLE",
            vendedor=barzola,
        )
        alerta = UmbralStockCompartido.objects.create(
            producto=producto_bajo, umbral=4, alerta_disparada=True,
            alertas_emitidas=2, fecha_actualizacion=fecha,
        )
        alerta_vista = self.client.get(
            reverse("admin:admin_api_umbralstockcompartido_change", args=[alerta.pk])
        )
        self.assertEqual(alerta_vista.status_code, 200)
        self.assertContains(alerta_vista, "Kit de geometría")
        self.assertContains(alerta_vista, "barzola@gmail.com")
        self.assertContains(alerta_vista, "Tienda Barzola")
        self.assertContains(alerta_vista, "Stock bajo")
        self.assertContains(alerta_vista, "Aviso emitido")
        self.assertContains(alerta_vista, "2")

        veliz = UsuarioCompartido.objects.create(correo="veliz@gmail.com", rol="VENDEDOR")
        producto_veliz = ProductoCompartido.objects.create(
            nombre="Mouse de demostración", descripcion="Stock suficiente",
            precio="20.00", stock=9, categoria="Tecnología", estado="DISPONIBLE",
            vendedor=veliz,
        )
        alerta_veliz = UmbralStockCompartido.objects.create(
            producto=producto_veliz, umbral=3, alerta_disparada=False,
            alertas_emitidas=0, fecha_actualizacion=fecha,
        )
        lista_alertas = self.client.get(
            reverse("admin:admin_api_umbralstockcompartido_changelist"),
            {"vendedor": veliz.pk, "estado_stock": "suficiente"},
        )
        self.assertContains(lista_alertas, "Limpiar filtros")
        lista_alertas_sin_filtro = self.client.get(
            reverse("admin:admin_api_umbralstockcompartido_changelist")
        )
        self.assertContains(lista_alertas_sin_filtro, "Limpiar filtros")
        self.assertEqual(
            list(lista_alertas.context["cl"].queryset.values_list("pk", flat=True)),
            [alerta_veliz.pk],
        )
        busqueda_filtrada = self.client.get(
            reverse("admin:admin_api_umbralstockcompartido_changelist"),
            {"q": "Mouse", "vendedor": veliz.pk, "estado_stock": "suficiente"},
        )
        self.assertContains(busqueda_filtrada, 'href="?q=Mouse"')

        pedido_veliz = PedidoCompartido.objects.create(
            cliente=grecia, vendedor=veliz, fecha=fecha, estado="REGISTRADO",
            estado_pago="PENDIENTE_EFECTIVO", metodo_pago="EFECTIVO", total="20.00",
        )
        pedidos_filtrados = self.client.get(
            reverse("admin:admin_api_pedidocompartido_changelist"),
            {"vendedor": veliz.pk, "cliente": grecia.pk},
        )
        self.assertEqual(
            list(pedidos_filtrados.context["cl"].queryset.values_list("pk", flat=True)),
            [pedido_veliz.pk],
        )

        consulta_veliz = ConversacionCompartida.objects.create(
            cliente=grecia, vendedor=veliz, producto=producto_veliz, fecha_creacion=fecha,
        )
        consultas_filtradas = self.client.get(
            reverse("admin:admin_api_conversacioncompartida_changelist"),
            {"cliente": grecia.pk, "vendedor": veliz.pk, "producto": producto_veliz.pk},
        )
        self.assertEqual(
            list(consultas_filtradas.context["cl"].queryset.values_list("pk", flat=True)),
            [consulta_veliz.pk],
        )

        for numero in range(18):
            ProductoCompartido.objects.create(
                nombre=f"Producto de paginación {numero:02}", descripcion="Registro para paginación",
                precio="1.00", stock=1, categoria="Otros", estado="DISPONIBLE",
                vendedor=barzola,
            )
        pagina_uno = self.client.get(reverse("admin:admin_api_productocompartido_changelist"))
        changelist = pagina_uno.context["cl"]
        self.assertEqual(changelist.paginator.per_page, 20)
        self.assertEqual(changelist.paginator.num_pages, 2)
        self.assertEqual(len(changelist.result_list), 20)
        pagina_dos = self.client.get(
            reverse("admin:admin_api_productocompartido_changelist"), {"p": 2}
        )
        self.assertEqual(pagina_dos.context["cl"].page_num, 2)
        self.assertEqual(len(pagina_dos.context["cl"].result_list), 1)
