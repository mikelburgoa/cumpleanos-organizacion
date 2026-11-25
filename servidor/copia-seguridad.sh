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
