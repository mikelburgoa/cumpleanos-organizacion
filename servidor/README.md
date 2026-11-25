# Servidor propio en una máquina virtual (laboratorio)

Guía para montar **Festes amb Marta** en un servidor Linux propio dentro de VirtualBox,
blindarlo y ponerlo a prueba. Es un entorno de **prácticas**: la web real sigue en
Cloudflare + Render + Neon y esto no la toca.

> 📋 **¿Ya está montado y solo quieres usarlo?** → [USO-DIARIO.md](USO-DIARIO.md)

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

## 1. Crear la máquina virtual

1. Descarga **Ubuntu Server 24.04 LTS** desde ubuntu.com/download/server (archivo `.iso`).
2. En VirtualBox → **Nueva**:
   - Nombre: `festes-servidor` · Tipo: Linux · Versión: Ubuntu (64-bit)
   - Marca **"Omitir instalación desatendida"** (así controlas tú cada paso)
   - Memoria: **2048 MB** · Procesadores: **2** · Disco: **20 GB**
3. **Configuración → Red → Adaptador 1 → "Adaptador puente"** (bridged): la VM tendrá una IP
   de tu red y podrás entrar desde Windows.
   *Si tu laboratorio usa una "Red NAT" o "Solo anfitrión" para que Kali la vea, usa esa.*

## 2. Instalar Ubuntu Server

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

## 3. Entrar por SSH desde Windows y crear tu clave

A partir de aquí trabajas desde **PowerShell en Windows** (copiar y pegar es mucho más cómodo).

```powershell
# Crea tu par de claves (si ya tienes ~/.ssh/id_ed25519, sáltate esto). Ponle frase de paso.
ssh-keygen -t ed25519 -C "festes-lab"

# Copia la clave pública al servidor (te pide la contraseña del usuario una última vez)
type $env:USERPROFILE\.ssh\id_ed25519.pub | ssh mikel@192.168.1.50 "mkdir -p ~/.ssh && chmod 700 ~/.ssh && cat >> ~/.ssh/authorized_keys && chmod 600 ~/.ssh/authorized_keys"

# Entra: ya no debería pedir contraseña del servidor (solo la frase de tu clave)
ssh mikel@192.168.1.50
```

## 4. Blindar el servidor

Todo esto se ejecuta **dentro del servidor** (por SSH).

### 4.1 Actualizar y activar las actualizaciones de seguridad automáticas

```bash
sudo apt update && sudo apt full-upgrade -y
sudo apt install -y unattended-upgrades
sudo dpkg-reconfigure -plow unattended-upgrades   # responde "Yes"
```

### 4.2 SSH: solo con clave, sin root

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

### 4.3 Cortafuegos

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

### 4.4 fail2ban (contra la fuerza bruta en SSH)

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

## 5. Instalar Docker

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

## 6. Traer el código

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

## 7. Configurar los secretos

```bash
cp servidor/.env.example servidor/.env
chmod 600 servidor/.env       # solo tu usuario puede leerlo
openssl rand -base64 48       # ejecútalo 2 veces: uno para DB_PASSWORD y otro para JWT_SECRETO
nano servidor/.env            # rellena los valores (Ctrl+O guardar, Ctrl+X salir)
```

## 8. Arrancar la web

```bash
docker compose -f servidor/docker-compose.yml --env-file servidor/.env up -d --build
```
La primera vez tarda varios minutos (descarga imágenes y compila Java y la web). Para ver cómo va:
```bash
docker compose -f servidor/docker-compose.yml ps
docker compose -f servidor/docker-compose.yml logs -f backend   # Ctrl+C para salir
```
Cuando el backend diga `Started BackendApplication`, está lista.

## 9. Entrar desde tu PC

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

## 10. Comprobar que está bien cerrado

```bash
sudo ss -tulpn            # escuchando hacia fuera: solo 22, 80 y 443
sudo ufw status
docker compose -f servidor/docker-compose.yml ps   # db y backend SIN puertos publicados
curl -skI --resolve festes.lab:443:127.0.0.1 https://festes.lab   # cabeceras de seguridad
```

## 11. Copias y actualizaciones

```bash
./servidor/copia-seguridad.sh                   # copia en ~/copias
git pull && docker compose -f servidor/docker-compose.yml --env-file servidor/.env up -d --build   # actualizar
```

## 12. Ponlo a prueba (desde tu máquina Kali)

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

## Problemas frecuentes

- **`permission denied` con docker** → no saliste y volviste a entrar tras `usermod -aG docker`.
- **El backend se reinicia en bucle** → `logs backend`: casi siempre falta o está mal un valor del `.env` (ej. `JWT_SECRETO` demasiado corto).
- **La web carga pero el calendario no** → mira la consola del navegador (F12); comprueba que entras por `https://festes.lab` (el `SITIO` del `.env`) y no por la IP.
- **Te has quedado fuera por SSH** → entra por la consola de VirtualBox y revisa `/etc/ssh/sshd_config.d/10-endurecido.conf`.
- **Empezar de cero la base de datos** → `docker compose -f servidor/docker-compose.yml down -v` (⚠️ borra los datos).
