# PulgaTec · Frontend de usuarios

Aplicación React + Vite para clientes y vendedores. Consume la API Spring del proyecto.

## Desarrollo local

Desde la raíz del repositorio, inicia Spring y la web en terminales separadas:

```sh
python3 scripts/iniciar_local.py spring
python3 scripts/iniciar_local.py web
```

La web queda en `http://127.0.0.1:3000/` y la API en `http://127.0.0.1:9000/`.
El iniciador lee las variables locales desde `.env`; no copies valores secretos a este archivo.

También puedes ejecutar `npm install` y `npm run dev` dentro de esta carpeta. La URL de
Spring se configura con `VITE_API_URL` y por defecto usa `http://localhost:9000`.

## Compilar

```sh
npm run build
```

Para los puertos, la base local, la API administrativa y las variables del entorno compartido,
consulta [`docs/SPRINT-4-entorno-local.md`](../docs/SPRINT-4-entorno-local.md).
