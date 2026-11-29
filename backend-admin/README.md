# PulgaTec — backend administrativo

El panel de PulgaTec está en `/admin/`. Permite consultar y filtrar usuarios por correo, rol y estado (25 por página), revisar auditoría con valores anterior y nuevo de los cambios de rol/estado, cambiar roles y gestionar listas de revisión con sus ítems. Django lee la base compartida y delega los cambios de dominio a Spring.

## Ejecutar

```sh
cd /Users/greciahuanco/Desktop/Sustentacion_PulgaTec/Proyecto
set -a; source .env; set +a
cd backend-admin
source .venv/bin/activate
python manage.py migrate
python manage.py runserver 0.0.0.0:8001
```

`DJANGO_DB_ENGINE=mysql` usa el mismo `DB_NAME`, `DB_USER`, `DB_PASSWORD`,
`DB_HOST` y `DB_PORT` que Spring. El esquema activo de presentación es
`BD_Pulgatec` en MySQL local; el archivo SQLite solo se conserva como respaldo
histórico. La cuenta de acceso al panel ya está creada y usa el correo del
administrador de PulgaTec.

Abre [Administración de PulgaTec](http://127.0.0.1:8001/admin/) e ingresa con el superusuario de Django. Para confirmar un cambio de rol, usa una cuenta administradora de PulgaTec. La sesión de Spring abierta para ese cambio se cierra al terminar la solicitud.

Si olvidas la contraseña del superusuario de Django, usa **¿Olvidaste tu contraseña?** en el inicio de sesión. Django enviará un enlace de un solo uso que vence en 15 minutos al correo guardado en la cuenta. En desarrollo, la configuración local del correo se lee desde `.env` (`APP_RECUPERACION_APIKEY`, `APP_RECUPERACION_REMITENTE` y `APP_RECUPERACION_REMITENTENOMBRE`) y se conecta con Brevo; esos valores no se agregan al repositorio. Para que llegue el correo, la cuenta debe tener ese correo configurado y el remitente debe estar habilitado en Brevo. Si no hay credenciales de correo, el backend usa la consola local de Django.

En **Cuentas del panel → Añadir**, el formulario pide usuario, correo único, nombre y contraseña; deja activo y habilitado el acceso al panel por defecto. **Acceso completo** otorga permisos de superusuario. En la edición se ocultan las fechas automáticas y los permisos avanzados quedan plegados para reducir el ruido visual.

## Contrato

- `GET /api/admin/usuarios` lista solo DTOs sin credenciales.
- `PATCH /api/admin/usuarios/{idUsuario}/rol` valida el ADMIN en Spring y delega a `/_internal/admin/usuarios/{idUsuario}/rol`.
- `GET /api/admin/auditoria?page=0&size=20` consulta directamente `registros_auditoria` en MySQL.

Django guarda sus superusuarios, sesiones y listas de revisión en el mismo esquema MySQL de Spring. Las cuentas del marketplace y sus roles pertenecen a Spring. Spring Boot es dueño de las tablas de dominio; Django consulta usuarios, auditoría, perfiles, productos, stock, pedidos y conversaciones con modelos no gestionados. Antes de cada operación de la API administrativa, Django valida el Bearer opaco llamando a `/api/auth/me` y exige ADMINISTRADOR. La escritura de rol usa una ruta interna protegida por `INTERNAL_ADMIN_API_KEY` y por la autorización de Spring sobre el Bearer original.

Las migraciones de Django crean solo sus tablas de autenticación, sesiones y listas; no modifican las tablas de dominio de Spring. En otros entornos pueden usarse usuarios MySQL distintos con permisos acordes a las operaciones requeridas. No guardar tokens, claves internas ni credenciales en logs.

Las sesiones Spring siguen en memoria: al reiniciar Spring los tokens opacos dejan de ser válidos; la información de usuarios, productos, recuperación y auditoría sí queda persistida en MySQL. Spring añade `valor_anterior` y `valor_nuevo` a `registros_auditoria` para cambios de rol y estado mediante la actualización del esquema Hibernate; los eventos previos conservan estos campos vacíos. La vigencia/flujo HU25 no cambia.

El flujo de consulta de usuarios, cambio de rol y auditoría de HU61 está documentado en [`docs/HU61-flujo-admin.md`](../docs/HU61-flujo-admin.md). La auditoría incluye al actor, la cuenta afectada y, para cambios de rol/estado, el valor anterior y nuevo; Django muestra el correo asociado cuando está disponible.
