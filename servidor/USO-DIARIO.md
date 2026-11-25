# Chuleta: usar el servidor del laboratorio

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

## Encender y entrar

1. **VirtualBox** → selecciona `festes-servidor` → flecha junto a *Iniciar* → **"Inicio sin interfaz"**
   (arranca en segundo plano, sin ventana; no la necesitas). Espera ~30 segundos.
2. En **Windows** (PowerShell o Terminal):
   ```
   ssh mikel@192.168.1.41
   ```
   Te pedirá la **frase de paso de tu clave** (la de `ssh-keygen`), no la contraseña de Ubuntu.
3. **La web arranca sola** con el servidor (los contenedores tienen `restart: unless-stopped`).
   Abre `https://festes.lab`.

### Si no conecta: la IP ha cambiado
El router reparte las IP (DHCP) y otro día puede darle otra. Abre la ventana de la VM en VirtualBox
(*Mostrar*), entra con tu usuario y contraseña y mira la IP:
```
hostname -I
```
Usa la nueva en el `ssh` **y actualízala en** `C:\Windows\System32\drivers\etc\hosts`
(Bloc de notas como administrador), o `festes.lab` no cargará.

## Comandos del día a día (dentro del servidor)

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

## Seguridad: comprobar y vigilar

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

## Problemas típicos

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
