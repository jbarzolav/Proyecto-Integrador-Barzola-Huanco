# Presentación local de PulgaTec

Esta sustentación se centra en la **web de usuarios** y el **panel de
administración Django**. Spring es la API que sostiene la web y las consultas
administrativas; la aplicación Android queda fuera del recorrido.

## Servicios

Los tres servicios de esta copia usan el MySQL local `BD_Pulgatec` en
`127.0.0.1:3307`. El frontend consume Spring; Django lee las mismas tablas de
dominio y guarda sus propias sesiones y cuentas del panel en ese esquema.

| Servicio | Dirección |
| --- | --- |
| Web de usuarios | http://127.0.0.1:3001/ |
| API Spring | http://localhost:9000/ |
| Panel Django | http://127.0.0.1:8001/admin/ |

Desde la raíz de este proyecto, carga las variables locales con
`set -a; source .env; set +a`. Luego inicia Spring con `cd backend-user-api &&
mvn spring-boot:run`, Django con `cd backend-admin && source .venv/bin/activate
&& python manage.py runserver 0.0.0.0:8001` y la web con `cd
frontend-user-web && npm run dev -- --host 127.0.0.1 --port 3001` en terminales
separadas.

## Recorrido de demostración

1. Ingresa a la web como `greciahuancob@gmail.com`. En **Consultas** aparecen
   las conversaciones 13 (Cuaderno universitario) y 12 (Plumón azul para
   pizarra) con `barzola@gmail.com`.
2. En **Mis compras**, el pedido 5 corresponde al cuaderno. Las publicaciones
   muestran sus imágenes y el stock disponible.
3. Ingresa como `barzola@gmail.com`. **Mi perfil** resume seis publicaciones,
   69 unidades de stock y una alerta de stock bajo; desde allí abre inventario,
   consultas y pedidos recibidos.
4. Ingresa al panel Django como `admin@gmail.com`. **Consultas y conversaciones**
   muestra ambas cuentas y sus mensajes; **Productos y stock**, **Alertas de
   stock**, **Pedidos**, **Perfiles de vendedores** y **Usuarios de PulgaTec**
   consultan el mismo esquema.

Las ocho cuentas de demostración son las cuatro de cliente, las tres de
vendedor y la administradora indicadas para la presentación. La contraseña
se comparte por separado y no se registra en este documento.

## Comprobaciones de esta preparación

- Spring: 441 pruebas Maven correctas.
- Django: 22 pruebas correctas y migraciones aplicadas en MySQL.
- Web: compilación Vite correcta y navegación comprobada en Chrome.
- Galería: diez fotos aceptadas en una solicitud real, diez URLs accesibles y
  exceso rechazado; el producto temporal de prueba fue retirado de MySQL.

El respaldo previo a la unificación está fuera del repositorio, en
`/Users/greciahuanco/Desktop/Sustentacion_PulgaTec/respaldo_pre_unificacion_2026-11-29/`.
