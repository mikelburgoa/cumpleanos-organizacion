@echo off
REM Arranca el backend (Spring Boot) y el frontend (Vite) en dos ventanas
REM y abre la web en el navegador. Para pararlos, cierra las ventanas o pulsa Ctrl+C en ellas.

set "RAIZ=%~dp0"

echo Arrancando backend...
start "Backend - Spring Boot" cmd /k "cd /d "%RAIZ%backend" && mvnw.cmd spring-boot:run"

echo Arrancando frontend...
if not exist "%RAIZ%frontend\node_modules" (
  start "Frontend - Vite" cmd /k "cd /d "%RAIZ%frontend" && npm install && npm run dev"
) else (
  start "Frontend - Vite" cmd /k "cd /d "%RAIZ%frontend" && npm run dev"
)

echo Esperando a que arranquen...
timeout /t 12 /nobreak >nul
start "" "http://localhost:5173"
