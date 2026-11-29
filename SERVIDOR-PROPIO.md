# Servidor propio en una máquina virtual (archivado)

> **Estado: archivado.** El laboratorio se montó, se blindó, se auditó y después se borró la VM.
> La web real **no** depende de esto: funciona en Cloudflare Pages + Render + Neon.
> Este documento guarda todo lo necesario para volver a montarlo algún día: la guía y,
> en el **Anexo**, el contenido completo de los archivos de configuración.

**Para volver a montarlo:** crea la carpeta `servidor/` en la raíz del repositorio con los
archivos del Anexo (mismos nombres) y sigue la guía desde el paso 1.
`servidor/.env` (copia de `.env.example` con tus secretos) **nunca** se sube a GitHub: añádelo al `.gitignore`.
El `Caddyfile` debe tener saltos de línea LF (en `.gitattributes`: `servidor/Caddyfile text eol=lf`).

## Lo que se aprendió (léelo antes de empezar)

- **Disco:** el instalador de Ubuntu Server solo usa la mitad del disco. Al terminar, amplíalo:
  `sudo vgs` (mira *VFree*) y `sudo lvextend -r -l +100%FREE /dev/ubuntu-vg/ubuntu-lv`.
- **Memoria:** 2 GB bastan para la web; para herramientas de pentest dentro de la VM, 6–8 GB.
- **IP:** con DHCP la IP de la VM cambia. Si no conecta, mírala en la consola de la VM (`ip -4 a`)
  y actualiza el archivo `hosts` de Windows y el comando `ssh`.
- **Entrar por IP (pentest):** el navegador y muchas herramientas no mandan el nombre del sitio (SNI)
  al conectar por IP; por eso el `Caddyfile` lleva `default_sni`. Para atacar desde contenedores Docker,
  pon `SITIO=<IP>` en el `.env` mientras dure la prueba (los contenedores no conocen `festes.lab`).
- **Contraseña olvidada sin email:** `ADMIN_RESET_PASSWORD` en el `.env`, reinicia el backend, entra y bórrala.
- **Auditoría (nov. 2026):** revisión de código con Claude Code (`/security-review` solo mira los
  cambios pendientes: para todo el proyecto, pídelo explícitamente). Encontró dos fallos medios que se
  corrigieron con tests (límite de peticiones saltable codificando la ruta; bloqueo de cuenta como
  denegación de servicio). Se comprobó además que en Render la cabecera `True-Client-IP` no se puede falsear.
- **Al borrar la VM:** revoca su *deploy key* en GitHub (Settings → Deploy keys) y quita `festes.lab` del `hosts`.

---

# Guía de montaje

Guía para montar **Festes Illes** en un servidor Linux propio dentro de VirtualBox,
blindarlo y ponerlo a prueba. Es un entorno de **prácticas**: la web real sigue en
Cloudflare + Render + Neon y esto no la toca.

> 📋 ¿Ya está montado y solo quieres usarlo? → apartado **Uso diario**, más abajo.

```
Tu PC (Windows) ──► VM Ubuntu Server
                     ├─ ufw (cortafuegos): solo 22, 80, 443
                     ├─ fail2ban: banea a quien falla el SSH
                     └─ Docker Compose
                          ├─ web      Caddy: HTTPS, web compilada, cabeceras de seguridad, /api ─┐
                          ├─ backend  Spring Boot (mismo Dockerfile que Render)  ◄───────────────┘
                          └─ db       PostgreSQL 18 (solo accesible desde la red interna)
```

> **Nunca uses aquí datos reales de producción** (las copias de `festes_prod` contienen datos
> de familias). La base de datos del servidor empieza vacía y Flyway crea las tablas sola.

---

### 1. Crear la máquina virtual

1. Descarga **Ubuntu Server 24.04 LTS** desde ubuntu.com/download/server (archivo `.iso`).
2. En VirtualBox → **Nueva**:
   - Nombre: `festes-servidor` · Tipo: Linux · Versión: Ubuntu (64-bit)
   - Marca **"Omitir instalación desatendida"** (así controlas tú cada paso)
   - Memoria: **2048 MB** · Procesadores: **2** · Disco: **20 GB**
3. **Configuración → Red → Adaptador 1 → "Adaptador puente"** (bridged): la VM tendrá una IP
   de tu red y podrás entrar desde Windows.
   *Si tu laboratorio usa una "Red NAT" o "Solo anfitrión" para que Kali la vea, usa esa.*

### 2. Instalar Ubuntu Server

Arranca la VM con la ISO y en el instalador:

- Idioma: English (los mensajes de error en inglés se buscan mejor) · Teclado: **Spanish**
- Tipo: **Ubuntu Server** (no el *minimized*)
- Red: deja DHCP y **apunta la IP** que muestra (ej. `192.168.1.50`)
- Disco: usar el disco entero (opciones por defecto)
- Usuario: el tuyo (ej. `mikel`) y una contraseña fuerte
- **Marca "Install OpenSSH server"** · No marques ningún *snap* adicional

Al terminar: *Reboot Now* (si se queja del CD, pulsa Enter). Entra con tu usuario y comprueba la IP:

```bash
ip -4 addr show | grep inet
```

### 3. Entrar por SSH desde Windows y crear tu clave

A partir de aquí trabajas desde **PowerShell en Windows** (copiar y pegar es mucho más cómodo).

```powershell
## Crea tu par de claves (si ya tienes ~/.ssh/id_ed25519, sáltate esto). Ponle frase de paso.
ssh-keygen -t ed25519 -C "festes-lab"

## Copia la clave pública al servidor (te pide la contraseña del usuario una última vez)
type $env:USERPROFILE\.ssh\id_ed25519.pub | ssh mikel@192.168.1.50 "mkdir -p ~/.ssh && chmod 700 ~/.ssh && cat >> ~/.ssh/authorized_keys && chmod 600 ~/.ssh/authorized_keys"

## Entra: ya no debería pedir contraseña del servidor (solo la frase de tu clave)
ssh mikel@192.168.1.50
```

### 4. Blindar el servidor

Todo esto se ejecuta **dentro del servidor** (por SSH).

#### 4.1 Actualizar y activar las actualizaciones de seguridad automáticas

```bash
sudo apt update && sudo apt full-upgrade -y
sudo apt install -y unattended-upgrades
sudo dpkg-reconfigure -plow unattended-upgrades   # responde "Yes"
```

#### 4.2 SSH: solo con clave, sin root

> ⚠️ **Antes de este paso, comprueba que entras con la clave** (paso 3). Y **no cierres la sesión
> actual** hasta probar en otra ventana que puedes volver a entrar: si te equivocas, te quedas fuera
> (en una VM se arregla desde la consola de VirtualBox, pero acostúmbrate a hacerlo bien).

```bash
sudo tee /etc/ssh/sshd_config.d/10-endurecido.conf > /dev/null <<'CONF'
PasswordAuthentication no
KbdInteractiveAuthentication no
PermitRootLogin no
MaxAuthTries 3
LoginGraceTime 30
X11Forwarding no
AllowUsers mikel
CONF
sudo sshd -t && sudo systemctl restart ssh
```
(Cambia `mikel` por tu usuario.) Abre **otra** PowerShell y comprueba que `ssh mikel@IP` sigue funcionando.

#### 4.3 Cortafuegos

```bash
sudo ufw default deny incoming
sudo ufw default allow outgoing
sudo ufw allow OpenSSH
sudo ufw allow 80/tcp
sudo ufw allow 443/tcp
sudo ufw enable
sudo ufw status verbose
```

> 📚 **Para tu curso:** los puertos que *publica* Docker se saltan las reglas de `ufw` (Docker
> escribe sus propias reglas de iptables). Por eso en el `docker-compose.yml` **solo** Caddy publica
> puertos (80 y 443, que ya están permitidos) y la base de datos y el backend no publican ninguno.

#### 4.4 fail2ban (contra la fuerza bruta en SSH)

```bash
sudo apt install -y fail2ban
sudo tee /etc/fail2ban/jail.local > /dev/null <<'CONF'
[DEFAULT]
bantime  = 1h
findtime = 10m
maxretry = 5

[sshd]
enabled = true
backend = systemd
CONF
sudo systemctl enable --now fail2ban
sudo fail2ban-client status sshd
```

### 5. Instalar Docker

Desde el repositorio oficial de Docker (no el paquete de Ubuntu, que va atrasado):

```bash
sudo apt install -y ca-certificates curl
sudo install -m 0755 -d /etc/apt/keyrings
sudo curl -fsSL https://download.docker.com/linux/ubuntu/gpg -o /etc/apt/keyrings/docker.asc
sudo chmod a+r /etc/apt/keyrings/docker.asc
echo "deb [arch=$(dpkg --print-architecture) signed-by=/etc/apt/keyrings/docker.asc] https://download.docker.com/linux/ubuntu $(. /etc/os-release && echo "$VERSION_CODENAME") stable" | sudo tee /etc/apt/sources.list.d/docker.list > /dev/null
sudo apt update
sudo apt install -y docker-ce docker-ce-cli containerd.io docker-buildx-plugin docker-compose-plugin
sudo docker run --rm hello-world
```

Para no escribir `sudo` en cada comando de Docker:
```bash
sudo usermod -aG docker $USER   # y sal y vuelve a entrar por SSH
```
> 📚 Estar en el grupo `docker` **equivale a ser root** (puedes montar todo el disco en un
> contenedor). En un servidor de verdad, valóralo; en el laboratorio es aceptable.

### 6. Traer el código

El repositorio es privado. Lo más seguro es una **deploy key**: una clave que solo sirve para
**leer este repositorio** (si alguien la roba, no puede tocar el resto de tu GitHub).

```bash
ssh-keygen -t ed25519 -f ~/.ssh/festes_deploy -N "" -C "festes-servidor"
cat ~/.ssh/festes_deploy.pub
```
En GitHub → repo → **Settings → Deploy keys → Add deploy key**: pega la clave, título
`servidor-lab`, **sin** marcar *Allow write access*. Luego:

```bash
cat >> ~/.ssh/config <<'CONF'
Host github-festes
  HostName github.com
  User git
  IdentityFile ~/.ssh/festes_deploy
  IdentitiesOnly yes
CONF
git clone github-festes:mikelburgoa/cumpleanos-organizacion.git
cd cumpleanos-organizacion
```

### 7. Configurar los secretos

```bash
cp servidor/.env.example servidor/.env
chmod 600 servidor/.env       # solo tu usuario puede leerlo
openssl rand -base64 48       # ejecútalo 2 veces: uno para DB_PASSWORD y otro para JWT_SECRETO
nano servidor/.env            # rellena los valores (Ctrl+O guardar, Ctrl+X salir)
```

### 8. Arrancar la web

```bash
docker compose -f servidor/docker-compose.yml --env-file servidor/.env up -d --build
```
La primera vez tarda varios minutos (descarga imágenes y compila Java y la web). Para ver cómo va:
```bash
docker compose -f servidor/docker-compose.yml ps
docker compose -f servidor/docker-compose.yml logs -f backend   # Ctrl+C para salir
```
Cuando el backend diga `Started BackendApplication`, está lista.

### 9. Entrar desde tu PC

1. En Windows abre el **Bloc de notas como administrador** y edita
   `C:\Windows\System32\drivers\etc\hosts`. Añade al final (con la IP de tu VM):
   ```
   192.168.1.50   festes.lab
   ```
2. Abre `https://festes.lab`. El navegador avisará de que el certificado no es de confianza:
   es normal, lo firma la autoridad interna de Caddy. Pulsa *Avanzado → Continuar*.
3. Entra en `https://festes.lab/admin` con `ADMIN_EMAIL` y `ADMIN_PASSWORD_INICIAL`.
   Después, **borra `ADMIN_PASSWORD_INICIAL` del `.env`** y reinicia el backend:
   ```bash
   docker compose -f servidor/docker-compose.yml --env-file servidor/.env up -d backend
   ```

### 10. Comprobar que está bien cerrado

```bash
sudo ss -tulpn            # escuchando hacia fuera: solo 22, 80 y 443
sudo ufw status
docker compose -f servidor/docker-compose.yml ps   # db y backend SIN puertos publicados
curl -skI --resolve festes.lab:443:127.0.0.1 https://festes.lab   # cabeceras de seguridad
```

### 11. Copias y actualizaciones

```bash
./servidor/copia-seguridad.sh                   # copia en ~/copias
git pull && docker compose -f servidor/docker-compose.yml --env-file servidor/.env up -d --build   # actualizar
```

### 12. Ponlo a prueba (desde tu máquina Kali)

`--resolve festes.lab:443:IP` le dice a `curl` a qué IP ir sin tocar el archivo hosts (el certificado es para `festes.lab`, no para la IP).

> Solo contra **tus** máquinas. Atacar sistemas ajenos sin permiso es delito.

| Prueba | Comando (desde Kali) | Qué deberías ver |
|---|---|---|
| Puertos abiertos | `nmap -sV -p- 192.168.1.50` | Solo 22, 80 y 443. Ni 5432 (PostgreSQL) ni 8080 (backend) |
| SSH con contraseña | `ssh -o PubkeyAuthentication=no mikel@192.168.1.50` | `Permission denied (publickey)` |
| Fuerza bruta SSH | `hydra -l mikel -P /usr/share/wordlists/rockyou.txt ssh://192.168.1.50 -t 4` | A los pocos intentos, tu IP baneada: en el servidor `sudo fail2ban-client status sshd` |
| Cabeceras | `curl -skI --resolve festes.lab:443:192.168.1.50 https://festes.lab` | CSP, HSTS, X-Frame-Options… y **sin** cabecera `Server` |
| Fuerza bruta al panel | 6 logins fallidos en `/admin` | El 6.º responde "demasiados intentos" (límite por IP real, vía `X-Real-IP`) |
| Falsificar la IP | `curl -sk --resolve festes.lab:443:192.168.1.50 -X POST https://festes.lab/api/auth/login -H "X-Real-IP: 1.2.3.4" -H "Content-Type: application/json" -d '{"email":"a@b.c","password":"x"}'` repetido 6 veces | Sigue bloqueando: Caddy machaca esa cabecera con tu IP de verdad |

Y luego, el lado de **incidentes**: ¿dónde ha quedado rastro?
```bash
sudo journalctl -u ssh --since "1 hour ago"                 # intentos de SSH
sudo fail2ban-client status sshd                            # IPs baneadas
docker compose -f servidor/docker-compose.yml logs web | tail -50       # accesos HTTP (JSON)
docker compose -f servidor/docker-compose.yml logs backend | grep -i "incorrecta\|bloqueada"
```
Para desbanear tu Kali: `sudo fail2ban-client set sshd unbanip IP_DE_KALI`.

### Problemas frecuentes

- **`permission denied` con docker** → no saliste y volviste a entrar tras `usermod -aG docker`.
- **El backend se reinicia en bucle** → `logs backend`: casi siempre falta o está mal un valor del `.env` (ej. `JWT_SECRETO` demasiado corto).
- **La web carga pero el calendario no** → mira la consola del navegador (F12); comprueba que entras por `https://festes.lab` (el `SITIO` del `.env`) y no por la IP.
- **Te has quedado fuera por SSH** → entra por la consola de VirtualBox y revisa `/etc/ssh/sshd_config.d/10-endurecido.conf`.
- **Empezar de cero la base de datos** → `docker compose -f servidor/docker-compose.yml down -v` (⚠️ borra los datos).

---

# Uso diario

Para cuando ya está montado (la instalación completa está en [README.md](README.md)).

| Dato | Valor |
|---|---|
| Máquina virtual | `festes-servidor` (VirtualBox) |
| Usuario | `mikel` (solo entra con tu clave SSH, no con contraseña) |
| IP (puede cambiar) | `192.168.1.41` |
| Web | `https://festes.lab` · panel en `https://festes.lab/admin` |
| Proyecto en el servidor | `~/cumpleanos-organizacion` |

> **¿Dónde estoy?** Mira el prompt: `mikel@festes-servidor:~$` = el servidor Ubuntu ·
> `PS C:\...>` o `C:\...>` = tu Windows. Los `git commit`/`git push` se hacen **siempre en Windows**.

---

### Encender y entrar

1. **VirtualBox** → selecciona `festes-servidor` → flecha junto a *Iniciar* → **"Inicio sin interfaz"**
   (arranca en segundo plano, sin ventana; no la necesitas). Espera ~30 segundos.
2. En **Windows** (PowerShell o Terminal):
   ```
   ssh mikel@192.168.1.41
   ```
   Te pedirá la **frase de paso de tu clave** (la de `ssh-keygen`), no la contraseña de Ubuntu.
3. **La web arranca sola** con el servidor (los contenedores tienen `restart: unless-stopped`).
   Abre `https://festes.lab`.

#### Si no conecta: la IP ha cambiado
El router reparte las IP (DHCP) y otro día puede darle otra. Abre la ventana de la VM en VirtualBox
(*Mostrar*), entra con tu usuario y contraseña y mira la IP:
```
hostname -I
```
Usa la nueva en el `ssh` **y actualízala en** `C:\Windows\System32\drivers\etc\hosts`
(Bloc de notas como administrador), o `festes.lab` no cargará.

### Comandos del día a día (dentro del servidor)

Primero: `cd ~/cumpleanos-organizacion`. Para no escribir tanto, crea un alias (solo una vez):
```
echo "alias festes='docker compose -f ~/cumpleanos-organizacion/servidor/docker-compose.yml --env-file ~/cumpleanos-organizacion/servidor/.env'" >> ~/.bashrc && source ~/.bashrc
```
Con el alias:

| Qué quiero | Comando |
|---|---|
| Ver si todo está en marcha | `festes ps` |
| Ver los logs (Ctrl+C para salir) | `festes logs -f` · solo uno: `festes logs -f backend` |
| Parar la web | `festes stop` |
| Arrancarla | `festes start` |
| Reiniciar solo el backend | `festes restart backend` |
| **Actualizar** tras un `git push` desde Windows | `git pull && festes up -d --build` |
| Copia de seguridad (queda en `~/copias`) | `./servidor/copia-seguridad.sh` |
| Espacio en disco | `df -h /` · limpiar imágenes viejas: `docker image prune -f` |
| Apagar el servidor | `sudo poweroff` |

### Seguridad: comprobar y vigilar

| Qué | Comando |
|---|---|
| Cortafuegos (deben salir solo 22, 80, 443) | `sudo ufw status` |
| Puertos escuchando hacia fuera | `sudo ss -tulpn \| grep LISTEN` |
| IPs baneadas por fail2ban | `sudo fail2ban-client status sshd` |
| Desbanear una IP (ej. tu Kali) | `sudo fail2ban-client set sshd unbanip 192.168.1.X` |
| Intentos de SSH de la última hora | `sudo journalctl -u ssh --since "1 hour ago"` |
| Accesos a la web | `festes logs web \| tail -50` |
| Logins fallidos al panel | `festes logs backend \| grep -i "incorrecta\|bloqueada"` |
| Actualizaciones pendientes | `sudo apt update && apt list --upgradable` |

### Problemas típicos

- **`Permission denied (publickey)`** → estás en otro ordenador o sin tu clave. Solo entra
  `C:\Users\Mikel\.ssh\id_ed25519` (es a propósito). Si la pierdes: entra por la ventana de
  VirtualBox y añade otra clave a `~/.ssh/authorized_keys`.
- **`Connection timed out`** → la VM está apagada, o cambió la IP (ver arriba), o fail2ban te ha
  baneado (espera 1 hora o desbanéate desde la ventana de VirtualBox).
- **Aviso de certificado en el navegador** → normal: lo firma la autoridad interna de Caddy.
- **La web carga pero sin datos** → `festes ps` y `festes logs backend`.
- **Olvidé la contraseña del panel** → `P=$(openssl rand -hex 12); echo "ADMIN_RESET_PASSWORD=$P" >> servidor/.env; echo $P`,
  añade `ADMIN_RESET_PASSWORD: ${ADMIN_RESET_PASSWORD:-}` a `environment` del `backend` en
  `docker-compose.yml`, `festes up -d backend`, entra, cámbiala en *Mi cuenta* y borra la línea del `.env`.
- **Empezar de cero** (⚠️ borra la base de datos) → `festes down -v && festes up -d --build`.

---

# Anexo: archivos de configuración

### `servidor/docker-compose.yml`

```yaml
# Festes Illes en un servidor propio (laboratorio en máquina virtual).
#
#   Internet / tu PC ──► Caddy (:80, :443) ──┬──► archivos de la web (Vue compilado)
#                                             └──► /api ──► backend (Spring Boot) ──► db (PostgreSQL)
#
# Solo Caddy publica puertos. El backend y la base de datos viven en una red interna
# de Docker: desde fuera no se puede llegar a ellos directamente.
#
# Arrancar (desde la raíz del repositorio):
#   docker compose -f servidor/docker-compose.yml --env-file servidor/.env up -d --build

name: festes

services:
  db:
    image: postgres:18-alpine
    restart: unless-stopped
    environment:
      POSTGRES_DB: ${DB_NOMBRE}
      POSTGRES_USER: ${DB_USUARIO}
      POSTGRES_PASSWORD: ${DB_PASSWORD}
    volumes:
      - datos-db:/var/lib/postgresql   # los datos sobreviven a reinicios y actualizaciones
    healthcheck:
      test: ["CMD-SHELL", "pg_isready -U ${DB_USUARIO} -d ${DB_NOMBRE}"]
      interval: 10s
      timeout: 5s
      retries: 10
    networks: [interna]

  backend:
    build: ../backend            # el mismo Dockerfile que usa Render
    restart: unless-stopped
    depends_on:
      db:
        condition: service_healthy
    environment:
      DB_URL: jdbc:postgresql://db:5432/${DB_NOMBRE}
      DB_USER: ${DB_USUARIO}
      DB_PASSWORD: ${DB_PASSWORD}
      JWT_SECRETO: ${JWT_SECRETO}
      ADMIN_EMAIL: ${ADMIN_EMAIL}
      ADMIN_NOMBRE: ${ADMIN_NOMBRE}
      ADMIN_PASSWORD_INICIAL: ${ADMIN_PASSWORD_INICIAL}
      # Plan B si se olvida la contraseña del panel (sin email): pon una nueva, reinicia el backend, entra y bórrala
      ADMIN_RESET_PASSWORD: ${ADMIN_RESET_PASSWORD:-}
      CORS_ORIGINS: https://${SITIO}
      URL_WEB: https://${SITIO}
      URL_PANEL: https://${SITIO}/admin
      # Caddy pone esta cabecera con la IP real (y machaca la que mande el cliente)
      CABECERA_IP_CLIENTE: X-Real-IP
      # Opcionales: sin ellos no se mandan emails ni se pueden subir fotos (el resto funciona)
      RESEND_API_KEY: ${RESEND_API_KEY:-}
      EMAIL_AVISOS: ${EMAIL_AVISOS:-}
      CLOUDINARY_CLOUD_NAME: ${CLOUDINARY_CLOUD_NAME:-}
      CLOUDINARY_API_KEY: ${CLOUDINARY_API_KEY:-}
      CLOUDINARY_API_SECRET: ${CLOUDINARY_API_SECRET:-}
    networks: [interna]

  web:
    build:
      context: ..                # necesita frontend/ y servidor/Caddyfile
      dockerfile: servidor/Dockerfile.web
    restart: unless-stopped
    depends_on: [backend]
    environment:
      SITIO: ${SITIO}
    ports:
      - "80:80"
      - "443:443"
    volumes:
      - datos-caddy:/data        # certificados de Caddy
    networks: [interna]

volumes:
  datos-db:
  datos-caddy:

networks:
  interna:
```

### `servidor/Caddyfile`

```caddyfile
# Opciones globales.
# default_sni: si el cliente no dice a qué nombre se conecta (pasa al entrar por IP, por ejemplo
# https://192.168.1.39 o las herramientas de pentest), se usa el certificado de SITIO.
{
	default_sni {$SITIO}
}

# SITIO viene del archivo .env (por ejemplo festes.lab).
# "tls internal": Caddy crea su propia autoridad de certificados. En un laboratorio sin
# dominio real es lo que toca; el navegador avisará la primera vez (ver la guía).
{$SITIO} {
	tls internal

	# La API: Caddy pone la IP real del visitante en X-Real-IP, sobrescribiendo cualquier
	# valor que mande el cliente, así el límite antispam del backend no se puede engañar
	handle /api/* {
		reverse_proxy backend:8080 {
			header_up X-Real-IP {remote_host}
		}
	}

	# La web: si la ruta no es un archivo, se sirve index.html (Vue decide qué página es)
	handle {
		root * /srv
		@cloudflare path /_headers
		respond @cloudflare 404
		try_files {path} /index.html
		file_server
	}

	# Mismas cabeceras de seguridad que en Cloudflare (sin Web Analytics, que aquí no hay)
	header {
		Content-Security-Policy "default-src 'self'; script-src 'self'; style-src 'self' 'unsafe-inline'; img-src 'self' data: https://res.cloudinary.com https://images.unsplash.com; font-src 'self'; connect-src 'self'; object-src 'none'; base-uri 'self'; form-action 'self'; frame-ancestors 'none'; upgrade-insecure-requests"
		Strict-Transport-Security "max-age=31536000; includeSubDomains"
		X-Content-Type-Options "nosniff"
		X-Frame-Options "DENY"
		Referrer-Policy "strict-origin-when-cross-origin"
		Permissions-Policy "camera=(), microphone=(), geolocation=(), payment=()"
		Cross-Origin-Opener-Policy "same-origin"
		-Server
	}

	@admin path /admin* /opinion/*
	header @admin X-Robots-Tag "noindex, nofollow"

	@assets path /assets/*
	header @assets Cache-Control "public, max-age=31536000, immutable"

	# Registro de accesos (útil para la parte de incidentes: ver quién intenta qué)
	log {
		output stdout
		format json
	}
}
```

### `servidor/Dockerfile.web`

```dockerfile
# 1) Compilar la web (Vue + Vite). Sin VITE_API_URL, la web llama a /api en el mismo dominio.
FROM node:22-alpine AS compilacion
WORKDIR /app
COPY frontend/package.json frontend/package-lock.json ./
RUN npm ci
COPY frontend/ ./
RUN npm run build

# 2) Servirla con Caddy (HTTPS automático, proxy hacia la API y cabeceras de seguridad)
FROM caddy:2-alpine
COPY servidor/Caddyfile /etc/caddy/Caddyfile
COPY --from=compilacion /app/dist /srv
```

### `servidor/.env.example`

```bash
# Copia este archivo a servidor/.env y rellénalo:   cp servidor/.env.example servidor/.env
# servidor/.env está en .gitignore: NUNCA se sube a GitHub.
# Para generar secretos aleatorios:   openssl rand -base64 48

# Nombre con el que entrarás desde tu PC (lo añadirás al archivo hosts de Windows)
SITIO=festes.lab

# Base de datos (PostgreSQL dentro del servidor)
DB_NOMBRE=festes
DB_USUARIO=festes
DB_PASSWORD=CAMBIAR_por_openssl_rand

# Firma de las sesiones del panel (mínimo 32 bytes en Base64)
JWT_SECRETO=CAMBIAR_por_openssl_rand

# Primera administradora (borra ADMIN_PASSWORD_INICIAL después del primer acceso)
ADMIN_EMAIL=tu@email.com
ADMIN_NOMBRE=Mikel
ADMIN_PASSWORD_INICIAL=CAMBIAR_minimo_12_caracteres
# Si olvidas la contraseña: pon aquí una nueva (12+ caracteres), reinicia el backend, entra y vacíala
ADMIN_RESET_PASSWORD=

# Opcionales (déjalos vacíos en el laboratorio)
RESEND_API_KEY=
EMAIL_AVISOS=
CLOUDINARY_CLOUD_NAME=
CLOUDINARY_API_KEY=
CLOUDINARY_API_SECRET=
```

### `servidor/copia-seguridad.sh`

```bash
#!/usr/bin/env bash
# Copia de seguridad de la base de datos del servidor. Uso (desde la raíz del repo):
#   ./servidor/copia-seguridad.sh
# Deja el archivo en ~/copias con permisos solo para tu usuario.
set -euo pipefail
cd "$(dirname "$0")"
set -a; source .env; set +a
umask 077
mkdir -p ~/copias
archivo=~/copias/festes-$(date +%Y-%m-%d_%H%M).dump
docker compose --env-file .env exec -T db pg_dump -U "$DB_USUARIO" -d "$DB_NOMBRE" -Fc > "$archivo"
echo "Copia guardada en $archivo ($(du -h "$archivo" | cut -f1))"
```
