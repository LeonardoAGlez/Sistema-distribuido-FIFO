# ⚡ CyberScheduler: Sistema Distribuido FIFO

![Status](https://img.shields.io/badge/Estado-Terminado-success)
![Java](https://img.shields.io/badge/Java-XMLRPC-blue)

Este proyecto implementa un planificador de procesos distribuidos utilizando el algoritmo **FIFO (First-In, First-Out)** No Apropiativo. Permite que múltiples clientes envíen solicitudes de procesamiento a un nodo maestro central a través de una red LAN.

---

## 📐 Marco Teórico y Fórmulas

El sistema calcula métricas de rendimiento basándose en los siguientes parámetros definidos:

* **$t$ (Burst Time):** Tiempo de CPU solicitado por el proceso (instancias).
* **$C$ (Creation Time):** Momento en que el proceso llega al sistema (Estado *Listo*).
* **$F$ (Finalization Time):** Tiempo total desde la llegada hasta la finalización.
    ```math
    F = t + E
    ```
* **$E$ (Wait Time):** Tiempo que el proceso pasó esperando en la cola antes de ejecutarse.
    ```math
    E = F - t
    ```
* **$P$ (Penalty Ratio):** Índice de penalización del servicio.
    ```math
    P = F / t
    ```

---

## 🚀 Características del Sistema

### 🖥️ Nodo Maestro (Servidor)
* **Dashboard Integral v4:** Interfaz gráfica oscura de alta fidelidad.
* **Panel de Ejecución:** Visualización en tiempo real del proceso actual con barra de progreso (Estilo *Green Monitor*).
* **Estadísticas Globales:** Panel dedicado con métricas acumuladas (Estilo *Purple Stats*).
* **Gantt en Vivo:** Dibuja el flujo de ejecución histórica y actual.
* **Detección de IP:** Muestra automáticamente la IP del servidor en el título para facilitar la conexión.

### 📡 Quantum Launcher (Cliente)
* **Modo LAN:** Campo para ingresar la IP del servidor dinámicamente.
* **Barra Lateral:** Navegación fluida entre Formulario, Historial y Terminal.
* **Heartbeat:** Indicador visual (Punto Rojo/Verde) que muestra el estado de la conexión en tiempo real.

---

## 🛠️ Instalación y Ejecución

### Requisitos
* Java JDK 8+
* Librerías XML-RPC (incluidas en `/lib`)

### Ejecutar en Windows
1.  **Servidor:** Doble clic en `run_server_win.bat`.
2.  **Cliente:** Doble clic en `run_client_win.bat`.

### Ejecutar en Mac/Linux
1.  Dar permisos: `chmod +x *.sh`
2.  **Servidor:** `./run_server_mac_linux.sh`
3.  **Cliente:** `./run_client_mac_linux.sh`

---

## 🧪 Pruebas en Red (LAN)
1.  Inicia el Servidor en una computadora. Anota la IP que aparece en el título de la ventana (ej. `192.168.1.50`).
2.  Inicia el Cliente en otra computadora conectada a la misma red WiFi.
3.  En el campo "IP Servidor", escribe la IP anotada.
4.  Si el punto rojo cambia a **VERDE**, la conexión es exitosa.