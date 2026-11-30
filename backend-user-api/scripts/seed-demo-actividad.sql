-- Datos de demostración locales para coordinación, métricas y avisos de stock.
-- Idempotente: usa códigos DEMO únicos y claves de evento propias.
-- No cambia el stock ni elimina/modifica pedidos existentes.

START TRANSACTION;

INSERT INTO pedidos (cliente_id, fecha, estado, fecha_actualizacion_estado, total, codigo_pedido,
                     estado_pago, fecha_pago, metodo_pago, vendedor_id, comentario_pago)
SELECT c.id, DATE_SUB(NOW(), INTERVAL 5 DAY), 'EN_PROCESO', DATE_SUB(NOW(), INTERVAL 5 DAY),
       p.precio, 'DEMO-METRICA-JOSE-A', 'PAGADO', DATE_SUB(NOW(), INTERVAL 5 DAY), 'EFECTIVO', v.id,
       'DEMO: registro agregado para mostrar métricas y coordinación.'
FROM usuarios c JOIN usuarios v ON v.correo='jose@gmail.com' AND v.rol='VENDEDOR'
JOIN productos p ON p.vendedor_id=v.id AND p.nombre='Laptop para estudio'
WHERE c.correo='grecia@gmail.com' AND c.rol='CLIENTE'
  AND NOT EXISTS (SELECT 1 FROM pedidos WHERE codigo_pedido='DEMO-METRICA-JOSE-A');

INSERT INTO pedidos (cliente_id, fecha, estado, fecha_actualizacion_estado, total, codigo_pedido,
                     estado_pago, fecha_pago, metodo_pago, vendedor_id, comentario_pago)
SELECT c.id, DATE_SUB(NOW(), INTERVAL 35 DAY), 'ENTREGADO', DATE_SUB(NOW(), INTERVAL 35 DAY),
       p.precio, 'DEMO-METRICA-JOSE-B', 'PAGADO', DATE_SUB(NOW(), INTERVAL 35 DAY), 'EFECTIVO', v.id,
       'DEMO: registro agregado para mostrar métricas y coordinación.'
FROM usuarios c JOIN usuarios v ON v.correo='jose@gmail.com' AND v.rol='VENDEDOR'
JOIN productos p ON p.vendedor_id=v.id AND p.nombre='Mochila para instituto'
WHERE c.correo='huanco@gmail.com' AND c.rol='CLIENTE'
  AND NOT EXISTS (SELECT 1 FROM pedidos WHERE codigo_pedido='DEMO-METRICA-JOSE-B');

INSERT INTO pedidos (cliente_id, fecha, estado, fecha_actualizacion_estado, total, codigo_pedido,
                     estado_pago, fecha_pago, metodo_pago, vendedor_id, comentario_pago)
SELECT c.id, DATE_SUB(NOW(), INTERVAL 4 DAY), 'EN_PROCESO', DATE_SUB(NOW(), INTERVAL 4 DAY),
       p.precio, 'DEMO-METRICA-BARZOLA-A', 'PAGADO', DATE_SUB(NOW(), INTERVAL 4 DAY), 'EFECTIVO', v.id,
       'DEMO: registro agregado para mostrar métricas y coordinación.'
FROM usuarios c JOIN usuarios v ON v.correo='barzola@gmail.com' AND v.rol='VENDEDOR'
JOIN productos p ON p.vendedor_id=v.id AND p.nombre='Kit de geometría'
WHERE c.correo='ticona@gmail.com' AND c.rol='CLIENTE'
  AND NOT EXISTS (SELECT 1 FROM pedidos WHERE codigo_pedido='DEMO-METRICA-BARZOLA-A');

INSERT INTO pedidos (cliente_id, fecha, estado, fecha_actualizacion_estado, total, codigo_pedido,
                     estado_pago, fecha_pago, metodo_pago, vendedor_id, comentario_pago)
SELECT c.id, DATE_SUB(NOW(), INTERVAL 34 DAY), 'ENTREGADO', DATE_SUB(NOW(), INTERVAL 34 DAY),
       p.precio, 'DEMO-METRICA-BARZOLA-B', 'PAGADO', DATE_SUB(NOW(), INTERVAL 34 DAY), 'EFECTIVO', v.id,
       'DEMO: registro agregado para mostrar métricas y coordinación.'
FROM usuarios c JOIN usuarios v ON v.correo='barzola@gmail.com' AND v.rol='VENDEDOR'
JOIN productos p ON p.vendedor_id=v.id AND p.nombre='Libreta de apuntes A5 cuadriculada'
WHERE c.correo='greciahuancob@gmail.com' AND c.rol='CLIENTE'
  AND NOT EXISTS (SELECT 1 FROM pedidos WHERE codigo_pedido='DEMO-METRICA-BARZOLA-B');

INSERT INTO pedidos (cliente_id, fecha, estado, fecha_actualizacion_estado, total, codigo_pedido,
                     estado_pago, fecha_pago, metodo_pago, vendedor_id, comentario_pago)
SELECT c.id, DATE_SUB(NOW(), INTERVAL 6 DAY), 'EN_PROCESO', DATE_SUB(NOW(), INTERVAL 6 DAY),
       p.precio, 'DEMO-METRICA-VELIZ-A', 'PAGADO', DATE_SUB(NOW(), INTERVAL 6 DAY), 'EFECTIVO', v.id,
       'DEMO: registro agregado para mostrar métricas y coordinación.'
FROM usuarios c JOIN usuarios v ON v.correo='veliz@gmail.com' AND v.rol='VENDEDOR'
JOIN productos p ON p.vendedor_id=v.id AND p.nombre='Multímetro digital'
WHERE c.correo='grecia@gmail.com' AND c.rol='CLIENTE'
  AND NOT EXISTS (SELECT 1 FROM pedidos WHERE codigo_pedido='DEMO-METRICA-VELIZ-A');

INSERT INTO pedidos (cliente_id, fecha, estado, fecha_actualizacion_estado, total, codigo_pedido,
                     estado_pago, fecha_pago, metodo_pago, vendedor_id, comentario_pago)
SELECT c.id, DATE_SUB(NOW(), INTERVAL 36 DAY), 'ENTREGADO', DATE_SUB(NOW(), INTERVAL 36 DAY),
       p.precio, 'DEMO-METRICA-VELIZ-B', 'PAGADO', DATE_SUB(NOW(), INTERVAL 36 DAY), 'EFECTIVO', v.id,
       'DEMO: registro agregado para mostrar métricas y coordinación.'
FROM usuarios c JOIN usuarios v ON v.correo='veliz@gmail.com' AND v.rol='VENDEDOR'
JOIN productos p ON p.vendedor_id=v.id AND p.nombre='Kit electrónico educativo con circuito básico'
WHERE c.correo='huanco@gmail.com' AND c.rol='CLIENTE'
  AND NOT EXISTS (SELECT 1 FROM pedidos WHERE codigo_pedido='DEMO-METRICA-VELIZ-B');

INSERT INTO detalles_pedido (pedido_id, producto_id, cantidad, precio_unitario)
SELECT pedido.id, producto.id, 1, producto.precio
FROM pedidos pedido JOIN productos producto ON producto.vendedor_id=pedido.vendedor_id
WHERE ((pedido.codigo_pedido='DEMO-METRICA-JOSE-A' AND producto.nombre='Laptop para estudio')
   OR (pedido.codigo_pedido='DEMO-METRICA-JOSE-B' AND producto.nombre='Mochila para instituto')
   OR (pedido.codigo_pedido='DEMO-METRICA-BARZOLA-A' AND producto.nombre='Kit de geometría')
   OR (pedido.codigo_pedido='DEMO-METRICA-BARZOLA-B' AND producto.nombre='Libreta de apuntes A5 cuadriculada')
   OR (pedido.codigo_pedido='DEMO-METRICA-VELIZ-A' AND producto.nombre='Multímetro digital')
   OR (pedido.codigo_pedido='DEMO-METRICA-VELIZ-B' AND producto.nombre='Kit electrónico educativo con circuito básico'))
AND NOT EXISTS (SELECT 1 FROM detalles_pedido d WHERE d.pedido_id=pedido.id AND d.producto_id=producto.id);

INSERT INTO mensajes_entrega (pedido_id, autor_id, texto, fecha)
SELECT pedido.id, autor.id, d.texto, DATE_ADD(pedido.fecha, INTERVAL d.minutos MINUTE)
FROM (
    SELECT 'DEMO-METRICA-JOSE-A' codigo, 'grecia@gmail.com' correo, 'Hola, ¿podemos coordinar la entrega de la laptop en el campus?' texto, 5 AS minutos
    UNION ALL SELECT 'DEMO-METRICA-JOSE-A', 'jose@gmail.com', 'Sí, puedo entregarla mañana a las 11:00 junto a la biblioteca.', 25
    UNION ALL SELECT 'DEMO-METRICA-JOSE-B', 'huanco@gmail.com', '¿La mochila está lista para recoger?', 5
    UNION ALL SELECT 'DEMO-METRICA-JOSE-B', 'jose@gmail.com', 'Sí, quedó coordinado el recojo en la entrada principal.', 25
    UNION ALL SELECT 'DEMO-METRICA-BARZOLA-A', 'ticona@gmail.com', 'Hola, quisiera confirmar el punto de entrega del kit.', 5
    UNION ALL SELECT 'DEMO-METRICA-BARZOLA-A', 'barzola@gmail.com', 'Podemos encontrarnos hoy por la tarde en la cafetería.', 25
    UNION ALL SELECT 'DEMO-METRICA-BARZOLA-B', 'greciahuancob@gmail.com', '¿La libreta se puede recoger en el campus?', 5
    UNION ALL SELECT 'DEMO-METRICA-BARZOLA-B', 'barzola@gmail.com', 'Sí, coordinamos el recojo en la entrada de Tecsup.', 25
    UNION ALL SELECT 'DEMO-METRICA-VELIZ-A', 'grecia@gmail.com', 'Buenas, ¿a qué hora podemos coordinar la entrega del multímetro?', 5
    UNION ALL SELECT 'DEMO-METRICA-VELIZ-A', 'veliz@gmail.com', 'Estoy disponible mañana al mediodía cerca del laboratorio.', 25
    UNION ALL SELECT 'DEMO-METRICA-VELIZ-B', 'huanco@gmail.com', '¿Podemos confirmar la entrega del kit de electrónica?', 5
    UNION ALL SELECT 'DEMO-METRICA-VELIZ-B', 'veliz@gmail.com', 'Claro, te espero mañana en la entrada principal.', 25
) d
JOIN pedidos pedido ON pedido.codigo_pedido=d.codigo
JOIN usuarios autor ON autor.correo=d.correo
WHERE NOT EXISTS (SELECT 1 FROM mensajes_entrega m WHERE m.pedido_id=pedido.id AND m.texto=d.texto);

INSERT INTO notificaciones (tipo, resumen, fecha, estado, destinatario_id, pedido_id, clave_evento)
SELECT 'NUEVO_ENCUENTRO',
       CONCAT(COALESCE(NULLIF(autor.nombre, ''), autor.correo), ' te escribió para coordinar la entrega del pedido N.º ', pedido.id, '.'),
       mensaje.fecha, 'PENDIENTE',
       IF(autor.id=pedido.cliente_id, pedido.vendedor_id, pedido.cliente_id),
       pedido.id, CONCAT('demo:encuentro:', mensaje.id)
FROM mensajes_entrega mensaje
JOIN pedidos pedido ON pedido.id=mensaje.pedido_id AND pedido.codigo_pedido LIKE 'DEMO-METRICA-%'
JOIN usuarios autor ON autor.id=mensaje.autor_id
WHERE NOT EXISTS (SELECT 1 FROM notificaciones n WHERE n.clave_evento=CONCAT('demo:encuentro:', mensaje.id));

-- Alertas demo para José y Veliz; Barzola ya tiene alertas de stock activas.
INSERT INTO umbrales_stock (producto_id, umbral, alerta_disparada, alertas_emitidas, fecha_actualizacion)
SELECT producto.id, producto.stock, TRUE, 1, NOW()
FROM usuarios vendedor JOIN productos producto ON producto.vendedor_id=vendedor.id
WHERE ((vendedor.correo='jose@gmail.com' AND producto.nombre='Mochila para instituto')
   OR (vendedor.correo='veliz@gmail.com' AND producto.nombre='Kit electrónico educativo con circuito básico'))
AND NOT EXISTS (SELECT 1 FROM umbrales_stock u WHERE u.producto_id=producto.id);

INSERT INTO notificaciones (tipo, resumen, fecha, estado, destinatario_id, producto_id, clave_evento)
SELECT 'STOCK_BAJO',
       CONCAT('Stock bajo en "', producto.nombre, '": quedan ', producto.stock,
              ' unidades y el umbral configurado es ', umbral.umbral, '.'),
       NOW(), 'PENDIENTE', vendedor.id, producto.id, CONCAT('demo:stock:', producto.id, ':1')
FROM usuarios vendedor
JOIN productos producto ON producto.vendedor_id=vendedor.id
JOIN umbrales_stock umbral ON umbral.producto_id=producto.id
WHERE ((vendedor.correo='jose@gmail.com' AND producto.nombre='Mochila para instituto')
   OR (vendedor.correo='veliz@gmail.com' AND producto.nombre='Kit electrónico educativo con circuito básico'))
AND producto.stock <= umbral.umbral
AND NOT EXISTS (SELECT 1 FROM notificaciones n WHERE n.tipo='STOCK_BAJO' AND n.producto_id=producto.id);

-- Código simulado para que el pedido Yape pendiente permita probar la revisión.
-- No confirma el cobro: el vendedor aún debe revisar y confirmar el pedido.
UPDATE pedidos pedido
JOIN usuarios cliente ON cliente.id=pedido.cliente_id
JOIN usuarios vendedor ON vendedor.id=pedido.vendedor_id
SET pedido.codigo_operacion='123',
    pedido.comentario_pago='DEMO: código simulado para presentación; no es un pago real.',
    pedido.reserva_hasta=DATE_ADD(NOW(), INTERVAL 48 HOUR)
WHERE pedido.codigo_pedido='a2457bac-e7de-4732-a615-a8402dd1d284'
  AND cliente.correo='greciahuancob@gmail.com'
  AND vendedor.correo='veliz@gmail.com'
  AND pedido.metodo_pago='YAPE'
  AND pedido.estado_pago='PENDIENTE_YAPE'
  AND pedido.codigo_operacion IS NULL;

INSERT INTO notificaciones (tipo, resumen, fecha, estado, destinatario_id, pedido_id, clave_evento)
SELECT 'NUEVA_COMPRA',
       CONCAT('Comprobante Yape recibido para el pedido N.º ', pedido.id, '. Revisa y confirma el pago.'),
       NOW(), 'PENDIENTE', vendedor.id, pedido.id,
       CONCAT('yape:', pedido.id, ':', vendedor.id, ':123')
FROM pedidos pedido
JOIN usuarios vendedor ON vendedor.id=pedido.vendedor_id
WHERE pedido.codigo_pedido='a2457bac-e7de-4732-a615-a8402dd1d284'
  AND pedido.codigo_operacion='123'
  AND NOT EXISTS (
      SELECT 1 FROM notificaciones n
      WHERE n.clave_evento=CONCAT('yape:', pedido.id, ':', vendedor.id, ':123')
  );

-- Pedido demo de efectivo con reserva amplia para presentar la aceptación y
-- la confirmación del cobro después de entregar. No reduce el stock al crearlo.
INSERT INTO pedidos (cliente_id, fecha, estado, fecha_actualizacion_estado, total, codigo_pedido,
                     estado_pago, metodo_pago, reserva_hasta, vendedor_id, comentario_pago)
SELECT cliente.id, NOW(), 'REGISTRADO', NOW(), producto.precio,
       'DEMO-PAGO-EFECTIVO-01', 'PENDIENTE_EFECTIVO', 'EFECTIVO',
       DATE_ADD(NOW(), INTERVAL 48 HOUR), vendedor.id,
       'DEMO: pedido para probar efectivo; confirmar solo después de la entrega.'
FROM usuarios cliente
JOIN usuarios vendedor ON vendedor.correo='barzola@gmail.com' AND vendedor.rol='VENDEDOR'
JOIN productos producto ON producto.vendedor_id=vendedor.id
  AND producto.nombre='Libreta de apuntes A5 cuadriculada'
WHERE cliente.correo='huanco@gmail.com' AND cliente.rol='CLIENTE'
  AND NOT EXISTS (SELECT 1 FROM pedidos WHERE codigo_pedido='DEMO-PAGO-EFECTIVO-01');

INSERT INTO detalles_pedido (pedido_id, producto_id, cantidad, precio_unitario)
SELECT pedido.id, producto.id, 1, producto.precio
FROM pedidos pedido
JOIN productos producto ON producto.vendedor_id=pedido.vendedor_id
  AND producto.nombre='Libreta de apuntes A5 cuadriculada'
WHERE pedido.codigo_pedido='DEMO-PAGO-EFECTIVO-01'
  AND NOT EXISTS (SELECT 1 FROM detalles_pedido d WHERE d.pedido_id=pedido.id AND d.producto_id=producto.id);

INSERT INTO notificaciones (tipo, resumen, fecha, estado, destinatario_id, pedido_id, clave_evento)
SELECT 'NUEVA_COMPRA',
       CONCAT('¡Compra recibida! ', producto.nombre, ' × 1. Revisa Ventas para ver el pedido.'),
       pedido.fecha, 'PENDIENTE', vendedor.id, pedido.id, CONCAT('compra:', pedido.id, ':', vendedor.id)
FROM pedidos pedido
JOIN usuarios vendedor ON vendedor.id=pedido.vendedor_id
JOIN detalles_pedido detalle ON detalle.pedido_id=pedido.id
JOIN productos producto ON producto.id=detalle.producto_id
WHERE pedido.codigo_pedido='DEMO-PAGO-EFECTIVO-01'
  AND NOT EXISTS (
      SELECT 1 FROM notificaciones n WHERE n.clave_evento=CONCAT('compra:', pedido.id, ':', vendedor.id)
  );

COMMIT;
