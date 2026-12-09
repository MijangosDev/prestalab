# PrestaLab: front

Aplicación web (React + Vite) de PrestaLab.

## Desarrollo

Necesita el back corriendo en `http://localhost:8080` (ver `back/`).

```bash
npm install
npm run dev      # http://localhost:5173
```

Vite redirige las llamadas a `/api` hacia el back local, así que no hace falta CORS.

## Compilar para la EC2

El front vive en `https://<dominio>/prestalab/`. El Dockerfile compila con:

```bash
VITE_BASE=/prestalab/ VITE_API_URL=/prestalab/api npm run build
```

`dist/index.html` debe pedir sus archivos como `/prestalab/assets/...`.

## Variables (`.env.example`)

| Variable | Local | EC2 |
|---|---|---|
| `VITE_BASE` | `/` | `/prestalab/` |
| `VITE_API_URL` | `/api` | `/prestalab/api` |
| `VITE_BACK_LOCAL` | `http://localhost:8080` | (no aplica) |
