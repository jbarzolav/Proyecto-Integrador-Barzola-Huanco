# PulgaTec

Marketplace de productos tecnológicos de segunda mano con aplicaciones Android y web para compradores y vendedores, una API de negocio y un panel administrativo.

## Accesos desplegados

- **Web de usuarios:** [PulgaTec](https://18.224.165.185/#/login)
- **Panel Django:** [Administración](https://18.224.165.185/admin/login/?next=/admin/)
- **API Spring:** [https://18.224.165.185/](https://18.224.165.185/)

## Arquitectura

~~~mermaid
flowchart LR
  A[Android<br/>Kotlin + Jetpack Compose] -->|Retrofit / HTTPS| S[API Spring Boot<br/>Java]
  A <--> R[(Room<br/>SQLite local)]
  W[Web<br/>React + Vite] -->|REST / HTTPS| S
  D[Django Admin<br/>Django + DRF] -->|Autenticación y operaciones de dominio| S
  D -->|Consultas administrativas| DB[(MariaDB)]
  S -->|JPA / Hibernate| DB
~~~

Spring es dueño de las reglas de negocio y de las tablas del marketplace. Django ofrece administración y usa la API Spring para las operaciones protegidas; ambos acceden a la misma MariaDB para las funciones que les corresponden. Android conserva datos locales con Room y sincroniza con Spring mediante Retrofit. Web y Android comparten el contrato REST de Spring.

## Componentes

| Módulo | Tecnologías | Función |
|---|---|---|
| mobile-android/ | Kotlin, Jetpack Compose, ViewModel, Retrofit/OkHttp, Room, WorkManager | App para comprador y vendedor |
| backend-user-api/ | Java 21, Spring Boot 3.5, Spring Web, JPA/Hibernate | API REST, autenticación y reglas de negocio |
| frontend-user-web/ | React 18, React Router, Vite | Web de comprador y vendedor |
| backend-admin/ | Python, Django 5, Django REST Framework | Panel administrativo y API de administración |
| MariaDB | Esquema BD_Pulgatec | Persistencia compartida de datos de negocio |

## Datos y persistencia

La base central es **MariaDB**, esquema BD_Pulgatec. El backend Spring gestiona usuarios, productos e imágenes, carritos, pedidos y detalles, historial de estados, conversaciones y mensajes, notificaciones, reseñas/calificaciones, favoritos, perfiles de vendedor, stock, recuperación y auditoría.

Android tiene además una base **Room/SQLite local** para almacenamiento y sincronización en el dispositivo; no reemplaza a MariaDB.

## Modelo entidad-relación conceptual

~~~mermaid
erDiagram
  USUARIO ||--o{ PRODUCTO : publica
  USUARIO ||--o{ CARRITO : posee
  CARRITO ||--o{ ITEM_CARRITO : contiene
  PRODUCTO ||--o{ ITEM_CARRITO : se_agrega
  USUARIO ||--o{ PEDIDO : compra
  PEDIDO ||--|{ DETALLE_PEDIDO : incluye
  PRODUCTO ||--o{ DETALLE_PEDIDO : vendido
  PEDIDO ||--o{ HISTORIAL_ESTADO_PEDIDO : registra
  PRODUCTO ||--o{ IMAGEN_PRODUCTO : tiene
  PEDIDO ||--o{ MENSAJE_ENTREGA : coordina
  USUARIO ||--o{ NOTIFICACION : recibe
  PRODUCTO ||--o{ RESENA : recibe
  USUARIO ||--o{ RESENA : escribe
~~~

Es una vista conceptual de las entidades del backend Spring; las claves y restricciones exactas se definen en las entidades JPA y el esquema MariaDB.

## Roadmap por sprints

~~~mermaid
timeline
  title Secuencia del proyecto
  Sprint 1 : Catálogo y carrito
  Sprint 2 : Cuentas y consultas
  Sprint 3 : Pedidos, reseñas, stock y notificaciones
  Sprint 4 : Ventas, coordinación y cierre de compra
~~~

Django usa la misma MariaDB. Las tablas de negocio pertenecen a Spring; Django mantiene sus tablas propias de autenticación, sesiones y funciones del panel. Las credenciales y claves API se configuran como variables de entorno y no se guardan en el repositorio.

## Ejecutar en local

Configura primero las variables de entorno de conexión a MariaDB (DB_HOST, DB_PORT, DB_NAME, DB_USER, DB_PASSWORD) y define DJANGO_DB_ENGINE=mysql para que Django use la base compartida. No publiques el archivo .env.

1. **API Spring** — puerto 9000:

   ~~~powershell
   cd backend-user-api
   mvn spring-boot:run
   ~~~

2. **Web** — puerto 3001, en otra terminal:

   ~~~powershell
   cd frontend-user-web
   npm install
   npm run dev -- --host 127.0.0.1 --port 3001
   ~~~

3. **Panel Django** — puerto 8001, en otra terminal:

   ~~~powershell
   cd backend-admin
   python -m venv .venv
   .\.venv\Scripts\Activate.ps1
   pip install -r requirements.txt
   python manage.py migrate
   python manage.py runserver 127.0.0.1:8001
   ~~~

4. **Android**: abre mobile-android/ en Android Studio. El build local apunta al emulador (10.0.2.2). El APK AWS incluido apunta a https://18.224.165.185/ tanto para Spring como para Django.

## APK Android para AWS

[Descargar PulgaTec Android (APK)](mobile-android/apk/PulgaTec-Android-AWS-debug.apk)

APK instalable de depuración para pruebas/demo; no es un paquete firmado para publicación en Google Play. Se compiló desde el proyecto Android con las URLs AWS anteriores.

## Documentación por módulo

- [Android](mobile-android/README.md)
- [API Spring](backend-user-api/README.md)
- [Web de usuarios](frontend-user-web/README.md)
- [Panel administrativo Django](backend-admin/README.md)

## Puertos locales

| Servicio | Puerto | Uso |
|---|---:|---|
| MariaDB | 3307 | Base local |
| Spring Boot | 9000 | API de usuarios/negocio |
| Django | 8001 | Administración |
| Vite | 3001 | Web de desarrollo |
