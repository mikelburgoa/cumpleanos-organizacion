<#
  Copia de seguridad de la base de datos de Neon con pg_dump.

  Requisitos: tener instalado el cliente de PostgreSQL (pg_dump) de la misma versión
  principal que el servidor (Neon usa la 18) -> https://www.postgresql.org/download/windows/
  (en el instalador basta con marcar "Command Line Tools").

  Uso (desde la raíz del proyecto):
     .\scripts\copia-seguridad.ps1

  Lee la conexión de backend\src\main\resources\application-local.properties y guarda
  la copia en la carpeta copias\ (que está en .gitignore: contiene datos personales).
#>
$ErrorActionPreference = 'Stop'
$raiz = Split-Path -Parent $PSScriptRoot
$config = Join-Path $raiz 'backend\src\main\resources\application-local.properties'

if (-not (Get-Command pg_dump -ErrorAction SilentlyContinue)) {
  Write-Error 'No encuentro pg_dump. Instala las "Command Line Tools" de PostgreSQL y vuelve a abrir la terminal.'
}

# Leer DB_URL, DB_USER y DB_PASSWORD del archivo local (sin mostrarlos)
$valores = @{}
Get-Content $config | Where-Object { $_ -match '^\s*(DB_URL|DB_USER|DB_PASSWORD)\s*=' } | ForEach-Object {
  $clave, $valor = $_ -split '=', 2
  $valores[$clave.Trim()] = $valor.Trim()
}
if ($valores['DB_URL'] -notmatch '^jdbc:postgresql://([^/:]+)(?::(\d+))?/([^?]+)') {
  Write-Error 'DB_URL no tiene el formato esperado (jdbc:postgresql://host/base?...)'
}
$servidor = $Matches[1]; $puerto = if ($Matches[2]) { $Matches[2] } else { '5432' }; $base = $Matches[3]

$carpeta = Join-Path $raiz 'copias'
New-Item -ItemType Directory -Force -Path $carpeta | Out-Null
$archivo = Join-Path $carpeta ("neon-{0}.dump" -f (Get-Date -Format 'yyyy-MM-dd_HHmm'))

# La contraseña va por variable de entorno, no en la línea de comandos (ahí la vería cualquier
# programa que liste procesos) y se borra al terminar
$env:PGPASSWORD = $valores['DB_PASSWORD']
$env:PGSSLMODE = 'require'
try {
  # Formato "custom" (-Fc): comprimido y se restaura con pg_restore
  pg_dump -h $servidor -p $puerto -U $valores['DB_USER'] -d $base -Fc --no-owner -f $archivo
  Write-Host "Copia guardada en $archivo"
} finally {
  Remove-Item Env:PGPASSWORD -ErrorAction SilentlyContinue
}

# Restaurar en otra base de datos (¡nunca sobre la buena sin pensarlo!):
#   pg_restore -h SERVIDOR -U USUARIO -d BASE_DESTINO --no-owner --clean copias\neon-XXXX.dump
