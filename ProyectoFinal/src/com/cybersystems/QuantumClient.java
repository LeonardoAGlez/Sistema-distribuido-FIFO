package com.cybersystems;

import org.apache.xmlrpc.client.XmlRpcClient;
import org.apache.xmlrpc.client.XmlRpcClientConfigImpl;

import javax.swing.*;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.net.InetAddress;
import java.net.URL;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;

/**
 * QUANTUM CLIENT v5.0 (Enterprise Edition)
 * Cliente de alto rendimiento para el sistema CyberScheduler.
 * Soporta conexión LAN, monitoreo en tiempo real y gestión de historial.
 */
public class QuantumClient extends JFrame {

    // --- CONSTANTES DE DISEÑO (PALETA "DEEP SPACE") ---
    private static final Color COLOR_BG_MAIN    = new Color(24, 33, 55);   // Fondo Principal
    private static final Color COLOR_BG_SIDEBAR = new Color(33, 43, 70);   // Fondo Barra Lateral
    private static final Color COLOR_BG_CARD    = new Color(42, 54, 85);   // Fondo Tarjetas
    private static final Color COLOR_ACCENT     = new Color(0, 210, 230);  // Cyan Neón
    private static final Color COLOR_SUCCESS    = new Color(76, 175, 80);  // Verde Éxito
    private static final Color COLOR_ERROR      = new Color(244, 67, 54);  // Rojo Error
    private static final Color COLOR_TEXT_PRI   = new Color(240, 240, 255); // Blanco Texto
    private static final Color COLOR_TEXT_SEC   = new Color(160, 170, 190); // Gris Texto

    private static final Font FONT_TITLE = new Font("SansSerif", Font.BOLD, 22);
    private static final Font FONT_HEADER = new Font("SansSerif", Font.BOLD, 16);
    private static final Font FONT_NORMAL = new Font("SansSerif", Font.PLAIN, 14);
    private static final Font FONT_MONO   = new Font("Monospaced", Font.PLAIN, 12);

    // --- VARIABLES DE LÓGICA ---
    private XmlRpcClient xmlRpcClient;
    private boolean isServerOnline = false;
    private final SimpleDateFormat timeFormat = new SimpleDateFormat("HH:mm:ss");

    // --- COMPONENTES DE GUI (GLOBALES) ---
    private JPanel mainContentPanel;
    private CardLayout cardLayout;

    // Referencias a componentes para actualización dinámica
    private JTextField txtServerIp;
    private JTextField txtProcessId;
    private JTextField txtOwnerName;
    private JSpinner spnBurstTime;
    private JButton btnSendProcess;
    private JProgressBar progressBar;
    private JLabel lblStatusMessage;
    private JPanel pnlStatusDot; // El punto indicador de conexión

    private DefaultTableModel historyTableModel;
    private JLabel lblTotalSentValue;
    private JTextArea txtTerminalLog;

    /**
     * Constructor Principal
     */
    public QuantumClient() {
        super("QUANTUM LAUNCHER // LAN EDITION");
        setSize(1000, 650);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLayout(new BorderLayout());
        // Inicializar cliente XML-RPC
        xmlRpcClient = new XmlRpcClient();

        // Construir la Interfaz
        initComponents();

        // Iniciar Hilo de Monitoreo (Heartbeat)
        startHeartbeatService();

        // Centrar en pantalla
        setLocationRelativeTo(null);

        // Log inicial
        logToTerminal("Sistema cliente inicializado.");
        logToTerminal("Esperando configuración de IP...");
    }

    /**
     * Inicialización de todos los componentes visuales
     */
    private void initComponents() {
        // 1. Crear Barra Lateral (Sidebar)
        JPanel sidebarPanel = createSidebar();
        add(sidebarPanel, BorderLayout.WEST);

        // 2. Crear Panel Principal con CardLayout
        cardLayout = new CardLayout();
        mainContentPanel = new JPanel(cardLayout);
        mainContentPanel.setBackground(COLOR_BG_MAIN);

        // 3. Agregar las Vistas (Tarjetas)
        mainContentPanel.add(createSendView(), "VIEW_SEND");
        mainContentPanel.add(createHistoryView(), "VIEW_HISTORY");
        mainContentPanel.add(createTerminalView(), "VIEW_TERMINAL");

        add(mainContentPanel, BorderLayout.CENTER);
    }

    // ========================================================================================
    // SECCIÓN 1: CONSTRUCCIÓN DE LA BARRA LATERAL
    // ========================================================================================

    private JPanel createSidebar() {
        JPanel sidebar = new JPanel();
        sidebar.setBackground(COLOR_BG_SIDEBAR);
        sidebar.setPreferredSize(new Dimension(240, 0));
        sidebar.setLayout(new BoxLayout(sidebar, BoxLayout.Y_AXIS));
        sidebar.setBorder(new EmptyBorder(30, 15, 30, 15));

        // Logo / Título del Menú
        JLabel lblLogo = new JLabel("MENU PRINCIPAL");
        lblLogo.setFont(FONT_HEADER);
        lblLogo.setForeground(COLOR_ACCENT);
        lblLogo.setAlignmentX(Component.CENTER_ALIGNMENT);

        sidebar.add(lblLogo);
        sidebar.add(Box.createRigidArea(new Dimension(0, 50))); // Espacio

        // Botones de Navegación
        sidebar.add(createSidebarButton("Enviar Proceso", "VIEW_SEND"));
        sidebar.add(Box.createRigidArea(new Dimension(0, 15)));

        sidebar.add(createSidebarButton("Mis Estadísticas", "VIEW_HISTORY"));
        sidebar.add(Box.createRigidArea(new Dimension(0, 15)));

        sidebar.add(createSidebarButton("Terminal / Logs", "VIEW_TERMINAL"));

        // Relleno para empujar contenido arriba
        sidebar.add(Box.createVerticalGlue());

        // Versión al pie
        JLabel lblVersion = new JLabel("v5.2.0 Stable");
        lblVersion.setForeground(COLOR_TEXT_SEC);
        lblVersion.setFont(new Font("SansSerif", Font.PLAIN, 10));
        lblVersion.setAlignmentX(Component.CENTER_ALIGNMENT);
        sidebar.add(lblVersion);

        return sidebar;
    }

    private JButton createSidebarButton(String text, String viewName) {
        JButton btn = new JButton(text);
        btn.setFont(FONT_NORMAL);
        btn.setForeground(COLOR_TEXT_SEC);
        btn.setBackground(COLOR_BG_SIDEBAR);
        btn.setBorder(new CompoundBorder(
                new LineBorder(new Color(255, 255, 255, 20), 1),
                new EmptyBorder(15, 20, 15, 20)
        ));
        btn.setFocusPainted(false);
        btn.setMaximumSize(new Dimension(210, 50));
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));

        // Efectos Hover
        btn.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                btn.setBackground(COLOR_BG_CARD);
                btn.setForeground(COLOR_TEXT_PRI);
                btn.setBorder(new CompoundBorder(
                        new LineBorder(COLOR_ACCENT, 1),
                        new EmptyBorder(15, 20, 15, 20)
                ));
            }
            @Override
            public void mouseExited(MouseEvent e) {
                btn.setBackground(COLOR_BG_SIDEBAR);
                btn.setForeground(COLOR_TEXT_SEC);
                btn.setBorder(new CompoundBorder(
                        new LineBorder(new Color(255, 255, 255, 20), 1),
                        new EmptyBorder(15, 20, 15, 20)
                ));
            }
        });

        btn.addActionListener(e -> cardLayout.show(mainContentPanel, viewName));
        return btn;
    }

    // ========================================================================================
    // SECCIÓN 2: VISTA "ENVIAR PROCESO" (FORMULARIO)
    // ========================================================================================

    private JPanel createSendView() {
        JPanel panel = new JPanel(null); // Absolute Layout para control total
        panel.setBackground(COLOR_BG_MAIN);

        // --- Encabezado ---
        JLabel lblTitle = new JLabel("Nuevo Ticket de Proceso");
        lblTitle.setFont(FONT_TITLE);
        lblTitle.setForeground(COLOR_TEXT_PRI);
        lblTitle.setBounds(50, 40, 400, 30);
        panel.add(lblTitle);

        // Indicador de Conexión (Punto)
        pnlStatusDot = new JPanel();
        pnlStatusDot.setBounds(400, 48, 16, 16);
        pnlStatusDot.setBackground(COLOR_ERROR); // Inicia rojo
        pnlStatusDot.setBorder(new LineBorder(Color.WHITE, 1, true)); // Redondeado simulado
        pnlStatusDot.setToolTipText("Estado del Servidor: Desconectado");
        panel.add(pnlStatusDot);

        // --- Formulario ---
        int yPos = 110;
        int fieldWidth = 400;
        int labelHeight = 20;
        int fieldHeight = 40;
        int gap = 80;

        // 1. Campo IP Servidor
        panel.add(createFormLabel("DIRECCIÓN IP DEL SERVIDOR:", 50, yPos));
        txtServerIp = createModernTextField("localhost");
        txtServerIp.setBounds(50, yPos + 25, fieldWidth, fieldHeight);
        panel.add(txtServerIp);

        yPos += gap;

        // 2. Campo ID Proceso
        panel.add(createFormLabel("ID DEL PROCESO:", 50, yPos));
        txtProcessId = createModernTextField("");
        txtProcessId.setBounds(50, yPos + 25, fieldWidth, fieldHeight);
        panel.add(txtProcessId);

        yPos += gap;

        // 3. Campo Dueño
        panel.add(createFormLabel("PROPIETARIO / DUEÑO:", 50, yPos));
        txtOwnerName = createModernTextField("");
        txtOwnerName.setBounds(50, yPos + 25, fieldWidth, fieldHeight);
        panel.add(txtOwnerName);

        yPos += gap;

        // 4. Campo Tiempo CPU (Spinner)
        panel.add(createFormLabel("BURST TIME (INSTANCIAS):", 50, yPos));
        spnBurstTime = new JSpinner(new SpinnerNumberModel(5, 1, 20, 1));
        spnBurstTime.setBounds(50, yPos + 25, fieldWidth, fieldHeight);
        styleSpinner(spnBurstTime);
        panel.add(spnBurstTime);

        // --- Barra de Progreso ---
        yPos += 80;
        progressBar = new JProgressBar(0, 100);
        progressBar.setBounds(50, yPos, fieldWidth, 6);
        progressBar.setForeground(COLOR_ACCENT);
        progressBar.setBackground(COLOR_BG_CARD);
        progressBar.setBorderPainted(false);
        progressBar.setVisible(false); // Oculta al inicio
        panel.add(progressBar);

        // Etiqueta de Estado (Debajo de la barra)
        lblStatusMessage = new JLabel("Listo para transmitir.");
        lblStatusMessage.setFont(new Font("SansSerif", Font.ITALIC, 12));
        lblStatusMessage.setForeground(COLOR_TEXT_SEC);
        lblStatusMessage.setBounds(50, yPos + 10, fieldWidth, 20);
        panel.add(lblStatusMessage);

        // --- Botón de Acción ---
        btnSendProcess = new JButton("TRANSMITIR AHORA");
        btnSendProcess.setBounds(50, 520, fieldWidth, 50);
        btnSendProcess.setFont(new Font("SansSerif", Font.BOLD, 16));
        btnSendProcess.setBackground(COLOR_ACCENT);
        btnSendProcess.setForeground(COLOR_BG_MAIN);
        btnSendProcess.setFocusPainted(false);
        btnSendProcess.setBorderPainted(false);
        btnSendProcess.setOpaque(true); // Fix para Mac
        btnSendProcess.setCursor(new Cursor(Cursor.HAND_CURSOR));

        btnSendProcess.addActionListener(e -> initiateSendSequence());

        panel.add(btnSendProcess);

        return panel;
    }

    // Auxiliares para crear campos bonitos
    private JLabel createFormLabel(String text, int x, int y) {
        JLabel lbl = new JLabel(text);
        lbl.setFont(new Font("SansSerif", Font.BOLD, 12));
        lbl.setForeground(COLOR_TEXT_SEC);
        lbl.setBounds(x, y, 300, 20);
        return lbl;
    }

    private JTextField createModernTextField(String defaultText) {
        JTextField tf = new JTextField(defaultText);
        tf.setBackground(COLOR_BG_MAIN);
        tf.setForeground(COLOR_TEXT_PRI);
        tf.setFont(FONT_NORMAL);
        tf.setCaretColor(COLOR_ACCENT);
        // Borde solo abajo
        tf.setBorder(BorderFactory.createMatteBorder(0, 0, 2, 0, COLOR_ACCENT));
        return tf;
    }

    private void styleSpinner(JSpinner spinner) {
        spinner.setOpaque(false);
        // Borde inferior
        spinner.setBorder(BorderFactory.createMatteBorder(0, 0, 2, 0, COLOR_ACCENT));

        // Estilizar el editor de texto interno
        JComponent editor = spinner.getEditor();
        if (editor instanceof JSpinner.DefaultEditor) {
            JTextField tf = ((JSpinner.DefaultEditor) editor).getTextField();
            tf.setOpaque(true);
            tf.setBackground(COLOR_BG_MAIN);
            tf.setForeground(COLOR_TEXT_PRI);
            tf.setFont(FONT_NORMAL);
        }
    }

    // ========================================================================================
    // SECCIÓN 3: VISTA "HISTORIAL" (TABLA)
    // ========================================================================================

    private JPanel createHistoryView() {
        JPanel panel = new JPanel(new BorderLayout(20, 20));
        panel.setBackground(COLOR_BG_MAIN);
        panel.setBorder(new EmptyBorder(40, 40, 40, 40));

        // Cabecera
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(COLOR_BG_MAIN);

        JLabel lblTitle = new JLabel("Historial de Transacciones");
        lblTitle.setFont(FONT_TITLE);
        lblTitle.setForeground(COLOR_TEXT_PRI);

        lblTotalSentValue = new JLabel("Total Enviados: 0");
        lblTotalSentValue.setFont(FONT_HEADER);
        lblTotalSentValue.setForeground(COLOR_ACCENT);

        header.add(lblTitle, BorderLayout.WEST);
        header.add(lblTotalSentValue, BorderLayout.EAST);

        panel.add(header, BorderLayout.NORTH);

        // Configuración de Tabla
        String[] columns = {"Hora", "ID Proceso", "Propietario", "Burst (t)", "Estado", "IP Origen"};
        historyTableModel = new DefaultTableModel(columns, 0);

        JTable table = new JTable(historyTableModel);
        styleTable(table); // Aplicar estilos oscuros

        JScrollPane scrollPane = new JScrollPane(table);
        scrollPane.getViewport().setBackground(COLOR_BG_MAIN);
        scrollPane.setBorder(new LineBorder(COLOR_BG_CARD, 1));

        panel.add(scrollPane, BorderLayout.CENTER);

        return panel;
    }

    private void styleTable(JTable table) {
        table.setBackground(COLOR_BG_MAIN);
        table.setForeground(COLOR_TEXT_PRI);
        table.setGridColor(new Color(255, 255, 255, 20));
        table.setRowHeight(35);
        table.setFont(FONT_NORMAL);
        table.setShowVerticalLines(false);

        // Header
        JTableHeader header = table.getTableHeader();
        header.setBackground(COLOR_BG_CARD);
        header.setForeground(COLOR_ACCENT);
        header.setFont(new Font("SansSerif", Font.BOLD, 14));
        header.setBorder(null);

        // Centrar celdas
        DefaultTableCellRenderer centerRenderer = new DefaultTableCellRenderer();
        centerRenderer.setHorizontalAlignment(JLabel.CENTER);
        for (int i = 0; i < table.getColumnCount(); i++) {
            table.getColumnModel().getColumn(i).setCellRenderer(centerRenderer);
        }
    }

    // ========================================================================================
    // SECCIÓN 4: VISTA "TERMINAL" (LOGS)
    // ========================================================================================

    private JPanel createTerminalView() {
        JPanel panel = new JPanel(new BorderLayout(20, 20));
        panel.setBackground(COLOR_BG_MAIN);
        panel.setBorder(new EmptyBorder(40, 40, 40, 40));

        JLabel lblTitle = new JLabel("Registro del Sistema (Terminal Output)");
        lblTitle.setFont(FONT_TITLE);
        lblTitle.setForeground(COLOR_TEXT_PRI);
        panel.add(lblTitle, BorderLayout.NORTH);

        txtTerminalLog = new JTextArea();
        txtTerminalLog.setBackground(new Color(10, 12, 18)); // Casi negro
        txtTerminalLog.setForeground(new Color(0, 255, 100)); // Verde Matrix
        txtTerminalLog.setFont(FONT_MONO);
        txtTerminalLog.setEditable(false);
        txtTerminalLog.setMargin(new Insets(10, 10, 10, 10));

        JScrollPane scrollPane = new JScrollPane(txtTerminalLog);
        scrollPane.setBorder(new LineBorder(COLOR_TEXT_SEC));

        panel.add(scrollPane, BorderLayout.CENTER);

        // Botón Limpiar
        JButton btnClear = new JButton("Limpiar Consola");
        btnClear.setBackground(COLOR_BG_CARD);
        btnClear.setForeground(COLOR_TEXT_SEC);
        btnClear.addActionListener(e -> txtTerminalLog.setText(""));
        panel.add(btnClear, BorderLayout.SOUTH);

        return panel;
    }

    // ========================================================================================
    // SECCIÓN 5: LÓGICA DE NEGOCIO Y RED (SwingWorker & XML-RPC)
    // ========================================================================================

    /**
     * Método principal para enviar el proceso.
     * Usa SwingWorker para no congelar la interfaz gráfica.
     */
    private void initiateSendSequence() {
        // 1. Validación Previa
        if (!isServerOnline) {
            JOptionPane.showMessageDialog(this,
                    "El servidor no responde. Verifique la IP.",
                    "Error de Conexión", JOptionPane.ERROR_MESSAGE);
            return;
        }

        String id = txtProcessId.getText().trim();
        String owner = txtOwnerName.getText().trim();
        int burstTime = (Integer) spnBurstTime.getValue();

        if (id.isEmpty() || owner.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Todos los campos son obligatorios.", "Validación", JOptionPane.WARNING_MESSAGE);
            return;
        }

        // 2. Bloquear UI
        setUiEnabled(false);
        progressBar.setVisible(true);
        progressBar.setValue(0);

        // 3. Iniciar Worker en Segundo Plano
        new SwingWorker<String, Integer>() {
            @Override
            protected String doInBackground() throws Exception {
                // Paso A: Configurar cliente con la IP actual del campo
                configureNetworkClient();

                // Paso B: Simular Encriptado (Feedback Visual)
                publish(10); Thread.sleep(150);
                updateStatus("Empaquetando datos...");
                publish(30); Thread.sleep(150);
                updateStatus("Resolviendo host...");
                publish(50);

                // Paso C: Obtener mi propia IP para enviarla al servidor
                String myIpAddress = InetAddress.getLocalHost().getHostAddress();

                // Paso D: Llamada XML-RPC
                updateStatus("Transmitiendo a " + txtServerIp.getText() + "...");

                // Parámetros: ID, Dueño, Tiempo, IP Cliente
                Object[] params = new Object[]{id, owner, burstTime, myIpAddress};
                String response = (String) xmlRpcClient.execute("Scheduler.submitJob", params);

                publish(90); Thread.sleep(100);
                publish(100);

                return response;
            }

            @Override
            protected void process(List<Integer> chunks) {
                // Actualizar barra de progreso desde el hilo EDT
                progressBar.setValue(chunks.get(chunks.size() - 1));
            }

            @Override
            protected void done() {
                try {
                    String result = get(); // Obtener respuesta del servidor

                    if (result.startsWith("OK")) {
                        handleSuccess(result, id, owner, burstTime);
                    } else {
                        handleRejection(result);
                    }
                } catch (Exception e) {
                    handleNetworkError(e);
                } finally {
                    // Restaurar UI
                    setUiEnabled(true);
                    progressBar.setVisible(false);
                    lblStatusMessage.setText("Listo.");
                }
            }
        }.execute();
    }

    // --- Manejadores de Respuesta ---

    private void handleSuccess(String result, String id, String owner, int burst) {
        lblStatusMessage.setText("¡Envío Exitoso!");
        lblStatusMessage.setForeground(COLOR_SUCCESS);
        logToTerminal("SUCCESS: Proceso [" + id + "] aceptado. Respuesta: " + result);

        // Agregar a tabla historial
        String time = timeFormat.format(new Date());
        String myIp = "127.0.0.1";
        try { myIp = InetAddress.getLocalHost().getHostAddress(); } catch(Exception e){}

        historyTableModel.addRow(new Object[]{time, id, owner, burst, "ENVIADO", myIp});
        lblTotalSentValue.setText("Total Enviados: " + historyTableModel.getRowCount());

        // Limpiar ID para siguiente captura
        txtProcessId.setText("");
        JOptionPane.showMessageDialog(QuantumClient.this, "Ticket generado correctamente.\nPosición: " + result);
    }

    private void handleRejection(String result) {
        lblStatusMessage.setText("Rechazado por servidor.");
        lblStatusMessage.setForeground(COLOR_ERROR);
        logToTerminal("REJECTED: Servidor denegó la solicitud. Razón: " + result);
        JOptionPane.showMessageDialog(QuantumClient.this, "Error del Servidor:\n" + result, "Solicitud Rechazada", JOptionPane.ERROR_MESSAGE);
    }

    private void handleNetworkError(Exception e) {
        lblStatusMessage.setText("Error de Red.");
        lblStatusMessage.setForeground(COLOR_ERROR);
        logToTerminal("EXCEPTION: " + e.getMessage());
        e.printStackTrace();
        JOptionPane.showMessageDialog(QuantumClient.this, "No se pudo conectar.\nVerifique la IP y que el servidor esté corriendo.", "Error Fatal", JOptionPane.ERROR_MESSAGE);
    }

    // --- Configuración de Red ---

    private void configureNetworkClient() throws Exception {
        String ipInput = txtServerIp.getText().trim();
        // Si está vacío usa localhost
        String targetIp = ipInput.isEmpty() ? "localhost" : ipInput;

        XmlRpcClientConfigImpl config = new XmlRpcClientConfigImpl();
        // URL estándar XML-RPC
        config.setServerURL(new URL("http://" + targetIp + ":8080/xmlrpc"));
        // Timeouts cortos para que no se congele si falla
        config.setConnectionTimeout(2000);
        config.setReplyTimeout(3000);

        xmlRpcClient.setConfig(config);
    }

    // --- Servicio de Heartbeat (Latido) ---

    private void startHeartbeatService() {
        Thread heartbeatThread = new Thread(() -> {
            while (true) {
                try {
                    // Intentar configurar con la IP actual del campo de texto
                    configureNetworkClient();

                    // Ping al servidor (método ligero)
                    xmlRpcClient.execute("Scheduler.ping", new Object[]{});

                    // Si pasa, está online
                    if (!isServerOnline) {
                        isServerOnline = true;
                        SwingUtilities.invokeLater(() -> {
                            pnlStatusDot.setBackground(COLOR_SUCCESS);
                            pnlStatusDot.setToolTipText("Servidor: EN LÍNEA (Conectado)");
                        });
                        logToTerminal("INFO: Conexión con servidor restablecida.");
                    }
                } catch (Exception e) {
                    // Si falla, está offline
                    if (isServerOnline) {
                        isServerOnline = false;
                        SwingUtilities.invokeLater(() -> {
                            pnlStatusDot.setBackground(COLOR_ERROR);
                            pnlStatusDot.setToolTipText("Servidor: FUERA DE LÍNEA");
                        });
                        logToTerminal("WARN: Se perdió la conexión con el servidor.");
                    }
                }

                // Esperar 2.5 segundos antes del siguiente ping
                try { Thread.sleep(2500); } catch (InterruptedException ie) {}
            }
        });
        heartbeatThread.setDaemon(true); // Terminar hilo si se cierra la app
        heartbeatThread.start();
    }

    // --- Utilidades de UI ---

    private void setUiEnabled(boolean enabled) {
        btnSendProcess.setEnabled(enabled);
        txtProcessId.setEnabled(enabled);
        txtOwnerName.setEnabled(enabled);
        txtServerIp.setEnabled(enabled);
        spnBurstTime.setEnabled(enabled);

        if(enabled) {
            btnSendProcess.setBackground(COLOR_ACCENT);
        } else {
            btnSendProcess.setBackground(COLOR_BG_SIDEBAR);
        }
    }

    private void updateStatus(String msg) {
        // Ejecutar actualización en el hilo de eventos de Swing
        SwingUtilities.invokeLater(() -> lblStatusMessage.setText(msg));
    }

    private void logToTerminal(String message) {
        SwingUtilities.invokeLater(() -> {
            String timestamp = timeFormat.format(new Date());
            txtTerminalLog.append("[" + timestamp + "] " + message + "\n");
            // Auto-scroll al final
            txtTerminalLog.setCaretPosition(txtTerminalLog.getDocument().getLength());
        });
    }

    // ========================================================================================
    // MAIN ENTRY POINT
    // ========================================================================================

    public static void main(String[] args) {
        // Optimización de renderizado de texto para pantallas HD/Retina
        System.setProperty("awt.useSystemAAFontSettings", "on");
        System.setProperty("swing.aatext", "true");

        SwingUtilities.invokeLater(() -> {
            new QuantumClient().setVisible(true);
        });
    }
}