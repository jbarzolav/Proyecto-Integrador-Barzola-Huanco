# Guía de despliegue de PulgaTec

Esta guía describe la instalación reproducible del proyecto. No contiene claves. Mantén credenciales fuera del repositorio y del historial de terminal.

## Componentes y puertos locales

- MariaDB: servicio local `MariaDB-PulgaTec`, puerto 3307; esquema `BD_Pulgatec`.
- Spring API: backend de usuario, puerto 9000.
- Django Admin/DRF: puerto 8001.
- Web de usuario: desarrollo Vite en puerto 3001; compilación estática con `npm run build`.
- Android: aplicación cliente; en emulador la API local usa `10.0.2.2:9000` según README.

## Preparación local en Windows

1. Verificar el servicio MariaDB y el esquema esperado antes de iniciar servicios. No ejecutar `create`, `create-drop` ni restaurar dumps sin revisar qué datos reemplazan.
2. Configurar las variables requeridas en un archivo local ignorado por Git. No pegues sus valores en documentos, capturas o chats.
3. Desde `backend-user-api`, compilar y arrancar Spring:

```powershell
mvn test
mvn spring-boot:run
```

`mvn test` usa el perfil de pruebas con H2; `spring-boot:run` usa la configuración de desarrollo MariaDB. Confirmar el puerto 9000 y revisar los logs sin mostrar secretos.

4. Desde `backend-admin`, activar el entorno Python existente, instalar `requirements.txt` si hace falta, comprobar la configuración y arrancar Django:

```powershell
.\.venv\Scripts\Activate.ps1
python manage.py check
python manage.py migrate
python manage.py runserver 0.0.0.0:8001
```

La ejecución de migraciones de Django debe limitarse a sus tablas de autenticación, sesiones y listas. Las tablas de dominio compartidas son propiedad de Spring y se modelan como no administradas en Django.

5. Desde `frontend-user-web`, instalar dependencias con `npm ci`, compilar y servir el contenido generado. Para desarrollo:

```powershell
npm ci
npm run dev -- --host 0.0.0.0 --port 3001
```

Para producción, publicar `dist/` detrás de un servidor web estático y configurar la URL base del backend por ambiente.

6. Abrir `mobile-android` en Android Studio con JDK 17. Seleccionar el ambiente local/emulador adecuado; no mezclar una configuración de AWS con una de localhost. En un teléfono físico, configurar la IP LAN del equipo y permitir solo el tráfico necesario en la red local.

## Despliegue en un servidor Linux (sin Docker)

1. Crear una instancia Linux con acceso SSH administrativo restringido; mantener MariaDB en una red privada. Abrir públicamente HTTPS 443; abrir HTTP 80 solo si se usa para emitir/renovar certificado. No exponer el puerto de base de datos.
2. Instalar Java 21, Python compatible con Django 5.2, Node.js compatible con Vite 8 solo para compilar la web, Nginx y cliente MariaDB. Crear usuarios de sistema separados para Spring y Django.
3. Crear una base nueva desde un dump revisado o ejecutar el procedimiento de migración aprobado. Antes del cambio: respaldar, restaurar en staging y validar tablas, relaciones y conteos. No borrar el esquema anterior hasta aprobar la nueva versión y la restauración.
4. Compilar Spring desde el código aprobado con Maven. Configurar URL y usuario de DB, configuración de correo/IA si aplica, clave interna de Django y límites CORS mediante secretos de entorno o un gestor de secretos. Nunca guardar esos valores dentro del JAR o Git.
5. Ejecutar Spring como servicio `systemd` con reinicio controlado y `Restart=on-failure`. Nginx termina TLS y enruta `/api/` hacia Spring. Restringir rutas internas para que no sean accesibles desde Internet; el secreto interno no sustituye el control de red.
6. Instalar Django en un virtualenv; ejecutar `check --deploy`, migraciones propias de Django y servirlo con Gunicorn detrás de Nginx. Activar HTTPS, `ALLOWED_HOSTS`, cookies seguras, CSRF y una `SECRET_KEY` única en secretos del servidor.
7. Ejecutar `npm ci` y `npm run build` para la web. Publicar solo `dist/` y configurar rutas de fallback SPA, HTTPS y URL API de producción.
8. Configurar Android para la URL HTTPS pública antes de generar el APK release; revisar que no apunte a `localhost` ni a `10.0.2.2`. Firmar el APK con una clave protegida fuera de Git.
9. Validar login, permisos, catálogo, stock, compra, estados, chat, reseñas, notificaciones y administrador con cuentas de prueba; comprobar comprador y vendedor aislados. Guardar logs saneados y evidencia con versión/fecha.
10. Mantener backups de MariaDB, probar restauración, configurar monitoreo y documentar vuelta atrás. Retirar el servidor/datos de prueba al cerrar la presentación solo después de confirmar que ya no se requieren.

## Comprobaciones de liberación

- Una sola fuente de verdad para reglas de pedidos y stock en Spring.
- Android y web consumen el mismo contrato Spring; Django usa sesiones y operaciones administrativas documentadas.
- CORS solo permite los dominios que deben consumir la API.
- HTTPS activo; credenciales y API keys no están en Git, APK, ZIP, PPT ni logs.
- Respaldo probado antes de sustituir la base anterior.
- Versiones y fechas reales anotadas; no declarar “aprobado” sin evidencia de pruebas.
