@echo off
title QUANTUM CLIENT - LAN EDITION
cls
echo ==========================================
echo      INICIANDO CLIENTE (WINDOWS)
echo ==========================================

:: 1. Configurar las librerias
set LIBS=lib\xmlrpc-server-3.1.3.jar;lib\xmlrpc-client-3.1.3.jar;lib\xmlrpc-common-3.1.3.jar;lib\commons-logging-1.2.jar;lib\ws-commons-util-1.0.2.jar

:: 2. Ejecutar (Asumimos que ya se compilo con el servidor, pero por seguridad...)
if not exist "bin" (
    echo [+] Compilando primero...
    mkdir bin
    javac -d bin -cp "%LIBS%;src" src\com\cybersystems\*.java
)

echo [+] Ejecutando QuantumClient...
java -cp "%LIBS%;bin" com.cybersystems.QuantumClient

pause