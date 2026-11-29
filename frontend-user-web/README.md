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
npm run dev -- --host 127.0.0.1 --port 3001
```

La web queda en `http://127.0.0.1:3001/` y canaliza las llamadas a la API local. Para
usar otra URL de Spring, configura `VITE_API_URL`.

## Compilar

```sh
npm run build
```

La base de datos de ejecución es `BD_Pulgatec` en MySQL local, compartida por Spring y Django. H2 se usa solo en pruebas de Spring. Configura claves externas mediante variables de
entorno; no guardes secretos en este repositorio.
