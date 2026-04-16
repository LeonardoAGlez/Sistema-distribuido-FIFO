@echo off
title NODO MAESTRO - CYBER SCHEDULER
cls
echo ==========================================
echo      INICIANDO SERVIDOR (WINDOWS)
echo ==========================================

:: 1. Configurar las librerias (Usando ; como separador)
set LIBS=lib\xmlrpc-server-3.1.3.jar;lib\xmlrpc-client-3.1.3.jar;lib\xmlrpc-common-3.1.3.jar;lib\commons-logging-1.2.jar;lib\ws-commons-util-1.0.2.jar

:: 2. Compilar (Recompilamos por si traes los .class de Mac)
echo [+] Compilando codigo fuente...
if not exist "bin" mkdir bin
javac -d bin -cp "%LIBS%;src" src\com\cybersystems\*.java

if %errorlevel% neq 0 (
    echo [X] ERROR DE COMPILACION. Revisa tu codigo.
    pause
    exit /b
)

:: 3. Ejecutar
echo [+] Ejecutando CyberServer...
echo ------------------------------------------
java -cp "%LIBS%;bin" com.cybersystems.CyberServer

pause