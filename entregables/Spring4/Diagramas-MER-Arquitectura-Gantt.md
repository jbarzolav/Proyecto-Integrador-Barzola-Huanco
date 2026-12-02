# Diagramas PulgaTec

Las imágenes PNG de este directorio son las vistas listas para insertar en el informe. Las fuentes Mermaid son editables.

## Arquitectura
```mermaid
flowchart LR
  A[Android: Kotlin, Compose, Retrofit, Room] --> S[API Spring Boot / Java 21]
  W[Web React / Vite] --> S
  S --> DB[(MariaDB compartida)]
  D[Django Admin / DRF] --> S
  D --> DB
```

## MER conceptual
```mermaid
erDiagram
  USUARIO ||--o{ PRODUCTO : publica
  USUARIO ||--o{ PEDIDO : compra
  PEDIDO ||--|{ LINEA_PEDIDO : contiene
  PRODUCTO ||--o{ LINEA_PEDIDO : vendido_en
  PEDIDO ||--o{ HISTORIAL_ESTADO : registra
  USUARIO ||--o{ CARRITO : posee
  CARRITO ||--|{ LINEA_CARRITO : contiene
  PRODUCTO ||--o{ IMAGEN_PRODUCTO : ilustra
  PEDIDO ||--o{ MENSAJE_COORDINACION : coordina
  USUARIO ||--o{ NOTIFICACION : recibe
  PEDIDO ||--o{ RESENA : califica
```

## Gantt relativo
```mermaid
timeline
  title Secuencia relativa de sprints
  Sprint 1 : Catálogo y carrito
  Sprint 2 : Cuenta y consultas
  Sprint 3 : Pedidos, reseñas, stock y avisos
  Sprint 4 : Ventas, coordinación y cierre
```

Nota: representación relativa, sin fechas de calendario porque el backlog no las especifica. El diagrama MER resume entidades observadas; valida nombres y cardinalidades contra el esquema MariaDB final.
