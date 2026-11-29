# PulgaTec · Frontend de usuarios

Aplicación React + Vite para clientes y vendedores. Consume la API Spring del proyecto.

## Desarrollo local

Inicia Spring y la web en terminales separadas:

```sh
cd backend-user-api
mvn spring-boot:run
```

La API queda en `http://localhost:9000/`. En otra terminal:

```sh
cd frontend-user-web
npm install
npm run dev
```

La web queda en `http://localhost:3000/` y canaliza las llamadas a la API local. Para
usar otra URL de Spring, configura `VITE_API_URL`.

## Compilar

```sh
npm run build
```

La base de datos local usa H2 en memoria. Configura claves externas mediante variables de
entorno; no guardes secretos en este repositorio.
