@echo off
REM Cierra lo que abre arrancar.bat: las ventanas del backend y del frontend
REM (con todo lo que corre dentro: Java y Node). Si algo sigue ocupando
REM los puertos 8080 o 5173, lo cierra tambien.

echo Cerrando backend...
taskkill /FI "WINDOWTITLE eq Backend - Spring Boot*" /T /F >nul 2>&1

echo Cerrando frontend...
taskkill /FI "WINDOWTITLE eq Frontend - Vite*" /T /F >nul 2>&1

REM Por si quedo algun proceso suelto escuchando en los puertos
for %%P in (8080 5173) do (
  for /f "tokens=5" %%I in ('netstat -ano ^| findstr /R /C:":%%P .*LISTENING"') do (
    taskkill /PID %%I /T /F >nul 2>&1
  )
)

echo Listo, todo cerrado.
timeout /t 2 /nobreak >nul
