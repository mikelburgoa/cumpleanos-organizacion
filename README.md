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

## Copias de seguridad

- **Producción (automática)**: el workflow `.github/workflows/copia-seguridad.yml` hace cada noche un `pg_dump` de `festes_prod`, lo **cifra** con AES-256 y lo guarda 30 días en GitHub (Actions → "Copia de seguridad" → la ejecución → *Artifacts*). Necesita los secretos `BACKUP_DATABASE_URL` y `BACKUP_PASSPHRASE`.
- **Local (manual)**: `.\scripts\copia-seguridad.ps1` (necesita `pg_dump`). Las copias van a `copias/`, fuera de Git.
- **Neon** además permite volver a un momento reciente (*Restore*) durante un margen corto que depende del plan.

### Restaurar una copia de producción

1. Descarga el *artifact* (un `.zip`) y descomprímelo.
2. Descífralo en **Git Bash** (Git para Windows ya trae `gpg`); te pedirá la contraseña:
   `gpg -o copia.dump -d festes_prod-AAAA-MM-DD_HHMM.dump.gpg`
3. Restaura **en una base de datos vacía** (por ejemplo, una nueva en Neon), nunca encima de la buena sin pensarlo:
   `pg_restore -d "postgresql://usuario:contraseña@host/base_vacia?sslmode=require" --no-owner copia.dump`
4. Borra `copia.dump` al terminar: contiene datos personales.

## Limpieza automática de datos personales

`privacidad/LimpiezaDatos.java` se ejecuta al arrancar y luego cada 24 h:
- Anonimiza las solicitudes 12 meses después de la fiesta (3 meses si se descartaron).
- Borra invitaciones a opinar caducadas sin responder y opiniones rechazadas antiguas.
- Borra días bloqueados de hace más de 12 meses.

Plazos configurables con `app.limpieza.meses-tras-fiesta` y `app.limpieza.meses-descartadas`.

## Tests e integración continua

- Backend: `cd backend && .\mvnw.cmd test`
- En cada push, GitHub Actions pasa los tests del backend, compila el frontend y busca vulnerabilidades en las dependencias.
- Dependabot propone actualizaciones de dependencias cada semana.
