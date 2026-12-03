# Contexto del proyecto

Web para una organizadora de cumpleaños infantiles en Menorca, en castellano y catalán. Marca: **Festes Illes**.

Es un proyecto de práctica ya publicado. Los datos de contacto y del titular de producción son inventados (`frontend/src/data/sitio.js`).

## Qué hace

- **Web pública:** portada, página de presupuesto con calendario de disponibilidad, galería, opiniones de familias, preguntas frecuentes y textos legales. Las familias no se registran.
- **Panel `/admin`** (una sola cuenta, la de la organizadora). Menú agrupado:
  - Día a día: solicitudes, calendario y opiniones.
  - Contenido de la web: precios, preguntas y fotos.
  - Control: estadísticas y seguridad.
  - Mi cuenta: contraseña y actividad reciente.
- **Emails** (Resend): aviso de cada solicitud nueva, recordatorio para pedir opiniones, avisos de la cuenta (navegador nuevo, contraseña cambiada) y alertas de errores o de posible ataque.

## Glosario

| Término | Significado |
|---|---|
| Solicitud | Petición de presupuesto de una familia: fecha, franja, mensaje, nombre, contacto, idioma y, opcionalmente, número de niños y servicios. |
| Recibo | Código secreto que recibe el navegador de la familia al enviar su solicitud (en la base de datos solo va su hash). Con él, la página comprueba si su día sigue «pendiente». |
| Estado de la solicitud | NUEVA → CONTACTADA → CONFIRMADA → REALIZADA, o DESCARTADA. Confirmar bloquea el día; REALIZADA se marca sola cuando pasa la fecha. |
| Franja | Mañana, tarde o día completo. Cualquiera ocupa el día entero: una sola fiesta al día. |
| Día bloqueado | Día que no admite solicitudes: fiesta confirmada, cierre manual o festivo. |
| Festivo importado | Festivo oficial de España o Baleares bloqueado automáticamente una sola vez. Si se libera, no se vuelve a bloquear. |
| Presupuesto orientativo | Precio aproximado: base de la franja + servicios fijos + servicios por niño × niños. Lo recalcula siempre el servidor. La web no muestra packs ni precios cerrados. |
| Opinión | Valoración de una familia. Entra solo por invitación y pasa por moderación (INVITADA → PENDIENTE → APROBADA o RECHAZADA). |
| Invitación a opinar | Enlace de un solo uso, válido 30 días, enviado por email o WhatsApp. |
| Foto | Imagen de la galería guardada en Cloudinary, servida optimizada y sin metadatos. |
| Actividad | Registro de lo que hace la organizadora en el panel (12 meses). |
| Evento de seguridad | Intento bloqueado o sospechoso, o error de la aplicación, agrupado por minuto (12 meses). |
| Navegador conocido | Navegador desde el que ya se ha entrado. Entrar desde uno nuevo manda un aviso, y uno conocido puede entrar aunque la cuenta esté bloqueada por fallos. |

## Arquitectura

```
Navegador ──► Cloudflare Pages (Vue, estático)
     │
     └──────► Render (Spring Boot, API /api/**) ──► Neon (PostgreSQL)
                    ├─► Resend (emails)
                    ├─► Cloudinary (fotos)
                    ├─► Nager.Date (festivos)
                    └─► Have I Been Pwned (contraseñas filtradas)
```

### Backend (`backend/`, Spring Boot 4, Java 21)

Un paquete por dominio, en `com.cumples.backend`:

| Paquete | Responsabilidad |
|---|---|
| `solicitud` | Formulario público y entidad `Solicitud`. Publica `SolicitudCreadaEvent` al guardar. |
| `calendario` | Disponibilidad pública, días bloqueados y festivos automáticos. |
| `contenido` | Precios orientativos y preguntas frecuentes, editables desde el panel. |
| `opinion` | Invitaciones, respuestas y moderación de opiniones. |
| `foto` | Galería: validación de la imagen y almacenamiento (interfaz `AlmacenFotos`, implementación Cloudinary). |
| `admin` | Operaciones del panel: solicitudes, días, pedir opinión, recordatorio diario y cuenta inicial. |
| `auth` | Login JWT, cambio y recuperación de contraseña, navegadores conocidos y contraseñas filtradas. |
| `seguridad` | Eventos de seguridad, alertas por email, contexto de logs (IP e id de petición) y rechazos de Spring Security. |
| `auditoria` | Registro de actividad del panel. |
| `tiemporeal` | Avisos en directo (Server-Sent Events): al panel (`GET /api/admin/eventos`, con token) y al calendario público (`GET /api/public/disponibilidad/eventos`, limitado por IP). |
| `comun` | Límite de peticiones por IP, IP real del cliente, errores uniformes, reloj y tareas programadas. |
| `email` | Envío (interfaz `EnvioEmail`, implementación Resend) y avisos. |
| `privacidad` | Limpieza automática de datos personales. |
| `config`, `controller` | Seguridad HTTP y estado del servicio (`/api/ping`, `/api/health`). |

**API.** Hay tres zonas, definidas en `SecurityConfig`:
- `/api/public/**`: abierta. Disponibilidad, precios, preguntas, fotos, opiniones y solicitudes.
- `/api/auth/**`: abierta. Login, recuperar y restablecer.
- `/api/admin/**`: requiere JWT. Todo lo del panel.

Cualquier otra ruta se deniega. Los errores devuelven solo un código (`{"error": "dia_ocupado"}`) que el frontend traduce.

### Frontend (`frontend/`, Vue 3 + Vite + vue-router + vue-i18n)

- `views/`: páginas públicas. La más compleja es `PresupuestoView` (calendario + formulario).
- `views/admin/`: pantallas del panel, con `utilidades.js` compartido (avisos, fechas, estados).
- `components/home`, `components/layout`, `components/admin`: piezas de la portada, cabecera y pie, y el marco del panel (`AdminMarco`), el diálogo de confirmación y el gráfico de barras.
- `services/`: llamadas a la API (`api.js`, `auth.js`, `reservas.js`, `contenido.js`), SEO y exportación a calendario (`calendarioIcs.js`).
- `composables/`: enlaces por idioma, confirmación y contadores del menú del panel.
- `router/`: cada página pública existe una vez por idioma (castellano sin prefijo y catalán bajo `/ca`, con las URL traducidas).
- `i18n/locales/es.json` y `ca.json`: todos los textos públicos. El panel solo está en castellano.

## Flujos principales

**Solicitud de presupuesto**
1. `PresupuestoView` pide los días ocupados del mes (`GET /api/public/disponibilidad?mes=AAAA-MM`).
2. La familia elige un día libre y rellena el formulario (`POST /api/public/solicitudes`).
3. `SolicitudService` hace estas comprobaciones:
   - Si el campo trampa viene relleno (bot), responde como si todo fuera bien pero no guarda nada.
   - Comprueba que la fecha está en rango y libre; si el día ya está ocupado, responde 409.
   - Guarda la solicitud y recalcula el presupuesto con las tarifas del servidor.
4. Al confirmarse la transacción, `AvisoNuevaSolicitud` manda un email en segundo plano y `CanalPanel` avisa en directo a los paneles abiertos (solo el tipo de evento, sin datos personales): el panel recarga la lista y el contador, y muestra un aviso.
5. La solicitud **no** bloquea el día. Lo bloquea la organizadora al pasarla a CONFIRMADA.
6. La respuesta incluye un **recibo**: el navegador lo guarda y pinta el día como «pendiente» solo mientras `POST /api/public/solicitudes/estado` diga que sigue activa (no descartada ni eliminada). Al cambiar o eliminar una solicitud, el canal público avisa («solicitudes») y la página lo vuelve a comprobar.
7. Cada vez que un día se bloquea o se libera (por cualquier camino), `AvisoCambioDia` publica `CalendarioCambiadoEvent` y las páginas de presupuesto abiertas recargan ese mes al momento.

**Opiniones**
1. Cada mañana, `RecordatorioOpiniones` marca como realizadas las fiestas pasadas y recuerda por email las que no tienen opinión pedida.
2. En el panel, "Pedir opinión" crea la invitación. Por email la envía el servidor; por WhatsApp se abre el chat con el mensaje escrito.
3. La familia responde y la opinión queda PENDIENTE hasta que la organizadora la aprueba o la rechaza.

**Acceso al panel**
1. Login con email y contraseña: devuelve un JWT de 8 horas, guardado en `sessionStorage`.
2. Tras 5 fallos seguidos, la cuenta se bloquea 15 minutos, salvo desde un navegador conocido con la contraseña correcta.
3. Cambiar o restablecer la contraseña invalida todos los tokens anteriores. Las contraseñas nuevas se comprueban en Have I Been Pwned (k-anonimato).
4. La recuperación usa un enlace de 30 minutos y un solo uso. En la base de datos solo se guarda su hash.

## Seguridad y registros

- **IP real del cliente:** se toma de `True-Client-IP` (la pone Cloudflare y no se puede falsificar), configurada con `CABECERA_IP_CLIENTE`. Nunca se usa `X-Forwarded-For`.
- **Límite por IP:** 5 envíos cada 15 minutos en login, solicitudes, cambio de contraseña, recuperar, restablecer y responder opiniones. Va en memoria (`LimitadorPeticiones`), lo que vale porque hay un solo servidor.
- **Eventos de seguridad** (`seguridad/`):
  - Qué se anota: límite superado, login fallido con su motivo, tokens falsos o caducados, rutas no permitidas, enlaces de recuperación no válidos y cualquier error (`ERROR` en los logs).
  - Se agrupan por minuto y se guardan 12 meses, con un tope de 300 filas por minuto.
  - Alertas por email a `EMAIL_AVISOS`:
    - Errores: como mucho una cada 15 minutos.
    - Posible ataque: 30 o más eventos sospechosos en 10 minutos, como mucho una por hora.
  - Se ven en el panel, en la pantalla Seguridad.
- **Logs:** cada línea lleva `[id-petición IP]`. En Render se sacan en JSON (formato ECS) con `LOGGING_STRUCTURED_FORMAT_CONSOLE=ecs`. No se registran datos personales.
- **Cabeceras:** CSP `default-src 'none'`, HSTS, `frame-ancestors 'none'`, `no-referrer` y `Permissions-Policy`.
- **Fotos:** el tipo se comprueba por los bytes del archivo (nada de SVG), como mucho 10 MB, y el nombre lo genera el servidor.

## Datos y privacidad

- El esquema se cambia **solo** con migraciones Flyway nuevas (`backend/src/main/resources/db/migration/V<n>__descripcion.sql`, ahora mismo hasta V13). Las ya aplicadas **no se editan, ni siquiera sus comentarios**: Flyway comprueba su huella y el backend no arrancaría.
- **Limpieza automática** (`privacidad/LimpiezaDatos`, poco después de arrancar y luego cada 24 horas):
  - Anonimiza las solicitudes 12 meses después de la fiesta, o 3 meses después si se descartaron.
  - Borra las invitaciones caducadas, las opiniones rechazadas y los días bloqueados de hace más de 12 meses.
- La actividad del panel y los eventos de seguridad se borran a los 12 meses.

## Entornos

| | Preproducción | Producción |
|---|---|---|
| Rama | `develop` | `main` |
| Web | develop.festes-illes.pages.dev | festes-illes.pages.dev |
| Backend | festes-api-pre.onrender.com | festes-api.onrender.com |
| Base de datos | `festes_pre` (datos inventados) | `festes_prod` |

**Flujo de trabajo:**
1. Trabajar en `develop`, hacer push y probar en preproducción.
2. Abrir un pull request de `develop` a `main`, esperar el CI en verde y hacer el merge.

Las credenciales de cada entorno son distintas, y **nunca se usan datos de producción fuera de producción**. Más detalle en `PREPRODUCCION.md`.

Render gratis duerme el backend sin visitas, y arrancarlo tarda unos 2 minutos. Producción se mantiene despierta con UptimeRobot (`/api/ping`, que no toca la base de datos). Preproducción no está en UptimeRobot, para no gastar las horas gratis del mes.

## Desarrollo local

- `arrancar.bat` levanta el backend (puerto 8080, `mvnw spring-boot:run`) y el frontend (puerto 5173, `npm run dev`). `parar.bat` los cierra.
- Los secretos van en `backend/src/main/resources/application-local.properties`. Se crea a partir del `.example` y está en `.gitignore`.
- Tests:
  - Backend: `cd backend` y `.\mvnw.cmd test`.
  - Frontend: `cd frontend` y `npm test`.
- Pruebas de carga contra preproducción: `k6 run pruebas-carga/carga.js` (o `-e PERFIL=estres`). Solo hacen lecturas.

## Operación

- **CI** (`.github/workflows/ci.yml`), en cada push a `main` y `develop`: tests del backend, y tests, build y `npm audit` del frontend. Dependabot propone actualizaciones cada semana.
- **Copia de seguridad:** cada noche, `pg_dump` de producción cifrado y guardado 30 días como artifact de GitHub Actions (`copia-seguridad.yml`). Para una copia manual, `scripts/copia-seguridad.ps1`.
- **Servidor propio:** el laboratorio en una máquina virtual está archivado en `SERVIDOR-PROPIO.md`. No se usa.

## Configuración del backend

| Variable | Para qué |
|---|---|
| `DB_URL`, `DB_USER`, `DB_PASSWORD` | Base de datos de Neon. |
| `JWT_SECRETO` | Clave de firma de los tokens (Base64, mínimo 32 bytes). |
| `ADMIN_EMAIL`, `ADMIN_PASSWORD_INICIAL` | Cuenta inicial; solo se crea si no existe ninguna. |
| `ADMIN_RESET_PASSWORD` | Recuperación de emergencia. Se borra después de usarla. |
| `RESEND_API_KEY`, `EMAIL_REMITENTE`, `EMAIL_AVISOS` | Emails. Sin dominio propio, Resend solo envía a tu propia dirección. |
| `CLOUDINARY_CLOUD_NAME`, `CLOUDINARY_API_KEY`, `CLOUDINARY_API_SECRET`, `CLOUDINARY_CARPETA` | Fotos (`festes` en producción y `festes-pre` en preproducción). |
| `URL_WEB`, `URL_PANEL`, `CORS_ORIGINS` | Enlaces en los emails y orígenes permitidos. |
| `CABECERA_IP_CLIENTE` | `True-Client-IP` en Render; vacía en local. |
| `ENTORNO` | `pre` en preproducción: los emails llevan `[PRE]` en el asunto. |
| `LOGGING_STRUCTURED_FORMAT_CONSOLE` | `ecs` en Render, para los logs en JSON. |

En el frontend: `VITE_API_URL` (la URL del backend) y `VITE_ENTORNO=pre` (muestra la franja de preproducción).

## Convenciones

- Código, textos y commits en castellano.
- **Navegadores:** objetivo *Baseline widely available*. Lo que es Baseline amplio se usa sin parches; lo más nuevo, solo con una alternativa que funcione si el navegador no lo soporta. Para HTML, CSS y JS del navegador se siguen las guías de Modern Web Guidance (`npx modern-web-guidance@latest install`).
- **Comentarios:** solo los que explican el *porqué* (seguridad, RGPD, límites de Render…), nunca lo que el código ya dice. Las clases importantes llevan un Javadoc corto que explica qué hacen. Los comentarios de los tests se mantienen.
- Errores de la API: un código corto en `snake_case`, traducido en el frontend.
- Las fechas viajan como texto `AAAA-MM-DD`, y el reloj del backend es `Europe/Madrid`, inyectable para los tests.
- Nada de datos personales en los logs; en los registros, solo ids.

## Decisiones ya tomadas

- Sin registro de clientes y con presupuesto a medida, sin precios cerrados en la web.
- PostgreSQL y Flyway como única vía para cambiar el esquema.
- Todo en planes gratuitos: Render, Neon, Cloudflare Pages, Resend y Cloudinary.
- Límites de peticiones en memoria, válidos con un solo servidor. Con varios, habría que compartirlos (Redis o la base de datos).
- El token del panel va en `sessionStorage`; la protección real está en el backend.
