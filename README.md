# Organización de cumpleaños

Web para una organizadora de cumpleaños.

- **backend/** → Spring Boot 4 (Java 21) + Spring Security + JPA + PostgreSQL (Neon)
- **frontend/** → Vue 3 + Vite + Vue Router

## Primera vez

### 1. Configurar la base de datos
1. En `backend/src/main/resources/`, copia `application-local.properties.example`
   como `application-local.properties`.
2. Rellénalo con los datos de Neon (panel de Neon → **Connect**).
   Este archivo está en `.gitignore`: no se sube nunca a GitHub.

### 2. Arrancar el backend (terminal 1)
```
cd backend
.\mvnw.cmd spring-boot:run
```
La primera vez tarda porque descarga Maven y las dependencias.
Queda en http://localhost:8080 → prueba http://localhost:8080/api/health

### 3. Arrancar el frontend (terminal 2)
```
cd frontend
npm install
npm run dev
```
Abre http://localhost:5173 → debería poner "Backend: ok · Base de datos: ok".

## Publicación (más adelante)
- Frontend → Cloudflare Pages (variable `VITE_API_URL`)
- Backend → Render (variables `DB_URL`, `DB_USER`, `DB_PASSWORD`, `CORS_ORIGINS`)
- Base de datos → Neon
