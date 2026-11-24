# Festes amb Marta

Web para una organizadora de cumpleaños infantiles en Menorca (castellano y catalán).

- **backend/** → Spring Boot 4 (Java 21) · Spring Security (JWT) · JPA · Flyway · PostgreSQL (Neon)
- **frontend/** → Vue 3 · Vite · Vue Router · vue-i18n

## Funcionalidades

- Portada, página de presupuesto con calendario de disponibilidad y política de privacidad (ES/CA)
- Solicitudes de presupuesto sin registro, con validación en servidor y antispam (campo trampa + límite por IP)
- Aviso por email a la organizadora con cada solicitud (Resend)
- Panel de administración (`/admin`): solicitudes, días bloqueados, opiniones y fotos
- Opiniones de familias con enlace de un solo uso y moderación
- Galería de fotos en Cloudinary (optimizadas y sin metadatos)

## Arrancar en local

1. Copia `backend/src/main/resources/application-local.properties.example` como
   `application-local.properties` y rellénalo (está en `.gitignore`).
2. Doble clic en `arrancar.bat` (backend + frontend + navegador).

O a mano: `cd backend && .\mvnw.cmd spring-boot:run` y `cd frontend && npm install && npm run dev`.

## Configuración (variables de entorno)

| Variable | Para qué |
|---|---|
| `DB_URL`, `DB_USER`, `DB_PASSWORD` | Base de datos PostgreSQL (Neon) |
| `JWT_SECRETO` | Firma de los tokens del panel (≥ 32 bytes en Base64) |
| `ADMIN_EMAIL`, `ADMIN_PASSWORD_INICIAL` | Crea la primera administradora si no hay ninguna |
| `RESEND_API_KEY`, `EMAIL_AVISOS` | Avisos por email (opcional) |
| `CLOUDINARY_CLOUD_NAME`, `CLOUDINARY_API_KEY`, `CLOUDINARY_API_SECRET` | Galería de fotos (opcional) |
| `URL_WEB`, `URL_PANEL`, `CORS_ORIGINS` | Direcciones públicas en producción |

## Base de datos

Las tablas se crean y modifican con **Flyway** (`backend/src/main/resources/db/migration`).
Para cambiar el esquema se añade un archivo nuevo `V<n>__descripcion.sql`; **nunca** se editan los ya aplicados.

Copia de seguridad: `.\scripts\copia-seguridad.ps1` (necesita `pg_dump`). Las copias van a `copias/`, fuera de Git.

## Tests e integración continua

- Backend: `cd backend && .\mvnw.cmd test`
- En cada push, GitHub Actions pasa los tests del backend, compila el frontend y busca vulnerabilidades en las dependencias.
- Dependabot propone actualizaciones de dependencias cada semana.
