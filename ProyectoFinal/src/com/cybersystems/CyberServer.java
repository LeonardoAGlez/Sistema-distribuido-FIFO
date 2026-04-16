package com.cybersystems;

import org.apache.xmlrpc.server.PropertyHandlerMapping;
import org.apache.xmlrpc.server.XmlRpcServer;
import org.apache.xmlrpc.server.XmlRpcServerConfigImpl;
import org.apache.xmlrpc.webserver.WebServer;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.border.TitledBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.text.DecimalFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Enumeration;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentLinkedQueue;

public class CyberServer extends JFrame {

    private static final Color BG_MAIN = new Color(24, 33, 55);
    private static final Color BG_SIDEBAR = new Color(33, 43, 70);
    private static final Color BG_CARD = new Color(42, 54, 85);
    private static final Color ACCENT_TEAL = new Color(0, 210, 230);
    private static final Color ACCENT_GREEN = new Color(76, 175, 80);
    private static final Color ACCENT_PURPLE = new Color(156, 39, 176);
    private static final Color TEXT_PRIMARY = new Color(240, 240, 255);
    private static final Color TEXT_SECONDARY = new Color(160, 170, 190);

    private static final Font FONT_UI = new Font("SansSerif", Font.PLAIN, 14);
    private static final Font FONT_BOLD = new Font("SansSerif", Font.BOLD, 14);
    private static final Font FONT_MONO = new Font("Monospaced", Font.PLAIN, 12);

    private static final ConcurrentLinkedQueue<CyberJob> jobQueue = new ConcurrentLinkedQueue<>();
    private static CyberJob currentJob = null;
    private static final List<CyberJob> historyLog = Collections.synchronizedList(new ArrayList<>());

    private JPanel mainPanel;
    private CardLayout cardLayout;
    private GanttCanvas ganttPanel;
    private JLabel lblExecName, lblExecTime;
    private JProgressBar progressExec;
    private JLabel lblStatProcs, lblStatClients, lblStatWait, lblStatResp;
    private JLabel lblIpDisplay;

    // Modelos de Tablas (Ahora todos tendrán Dueño e IP)
    private DefaultTableModel metricsTableModel; // Tabla del dashboard principal
    private DefaultTableModel modelCola, modelFin, modelEspera, modelPenal;

    private JPanel recentJobsPanel; // Las tarjetas de abajo
    private JTextArea terminalArea;

    public CyberServer() {
        super("NODO MAESTRO // SERVER vFinal");
        setSize(1400, 900);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLayout(new BorderLayout());
        getContentPane().setBackground(BG_MAIN);

        // BARRA LATERAL
        JPanel sidebar = new JPanel();
        sidebar.setBackground(BG_SIDEBAR);
        sidebar.setPreferredSize(new Dimension(220, 0));
        sidebar.setLayout(new BoxLayout(sidebar, BoxLayout.Y_AXIS));
        sidebar.setBorder(new EmptyBorder(20, 10, 20, 10));

        JLabel logo = new JLabel("SERVER MENU");
        logo.setFont(new Font("SansSerif", Font.BOLD, 18));
        logo.setForeground(ACCENT_TEAL);
        logo.setAlignmentX(CENTER_ALIGNMENT);
        sidebar.add(logo);
        sidebar.add(Box.createRigidArea(new Dimension(0, 40)));

        sidebar.add(createNavButton("Dashboard Principal", "dash"));
        sidebar.add(Box.createRigidArea(new Dimension(0, 10)));
        sidebar.add(createNavButton("Tablas Detalladas", "tables"));
        sidebar.add(Box.createRigidArea(new Dimension(0, 10)));
        sidebar.add(createNavButton("Terminal de Sistema", "term"));

        add(sidebar, BorderLayout.WEST);

        // PANEL PRINCIPAL
        cardLayout = new CardLayout();
        mainPanel = new JPanel(cardLayout);
        mainPanel.setBackground(BG_MAIN);

        mainPanel.add(createDashboardView(), "dash");
        mainPanel.add(createTablesView(), "tables");
        mainPanel.add(createTerminalView(), "term");

        add(mainPanel, BorderLayout.CENTER);

        new Thread(this::schedulerLoop).start();
        new Timer(50, e -> updateGUI()).start();
        detectAndShowIP();
    }

    // --- VISTA 1: DASHBOARD (Mantiene tarjetas abajo y métricas a la derecha) ---
    private JPanel createDashboardView() {
        JPanel dash = new JPanel(new BorderLayout(15, 15));
        dash.setBackground(BG_MAIN);
        dash.setBorder(new EmptyBorder(20, 20, 20, 20));

        // Header
        JPanel header = new JPanel(new BorderLayout()); header.setBackground(BG_MAIN);
        JLabel title = new JLabel("Monitor de Sistema en Tiempo Real");
        title.setFont(new Font("SansSerif", Font.BOLD, 24)); title.setForeground(TEXT_PRIMARY);

        JPanel ipPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT)); ipPanel.setBackground(BG_MAIN);
        JLabel lblIpTitle = new JLabel("IP DEL NODO: "); lblIpTitle.setForeground(TEXT_SECONDARY); lblIpTitle.setFont(FONT_BOLD);
        lblIpDisplay = new JLabel(" Buscando... "); lblIpDisplay.setFont(new Font("Monospaced", Font.BOLD, 18));
        lblIpDisplay.setForeground(BG_MAIN); lblIpDisplay.setOpaque(true); lblIpDisplay.setBackground(ACCENT_TEAL);
        ipPanel.add(lblIpTitle); ipPanel.add(lblIpDisplay);

        header.add(title, BorderLayout.WEST); header.add(ipPanel, BorderLayout.EAST);
        dash.add(header, BorderLayout.NORTH);

        // Split
        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT);
        split.setDividerLocation(850); split.setBackground(BG_MAIN); split.setBorder(null);

        // IZQUIERDA
        JPanel left = new JPanel(new BorderLayout(15, 15)); left.setBackground(BG_MAIN);

        // Gantt
        ganttPanel = new GanttCanvas();
        JPanel ganttCard = createCard("Flujo de Ejecución (Gantt)", ACCENT_TEAL);
        ganttCard.add(ganttPanel); ganttCard.setPreferredSize(new Dimension(0, 320));
        left.add(ganttCard, BorderLayout.NORTH);

        // Ejecución
        left.add(createExecPanel(), BorderLayout.CENTER);

        // Recientes (La cosa de abajo)
        recentJobsPanel = new JPanel(new GridLayout(1, 3, 10, 0));
        recentJobsPanel.setBackground(BG_MAIN);
        recentJobsPanel.setPreferredSize(new Dimension(0, 130));
        left.add(recentJobsPanel, BorderLayout.SOUTH);

        split.setLeftComponent(left);

        // DERECHA
        JPanel right = new JPanel(new BorderLayout(15, 15)); right.setBackground(BG_MAIN);

        // Tabla Métricas Calculadas (Ahora con Dueño e IP)
        String[] cols = {"ID", "Dueño", "IP", "Wait", "Resp", "Penal"};
        metricsTableModel = new DefaultTableModel(cols, 0);
        JPanel tableCard = createCard("Métricas Calculadas", ACCENT_TEAL);
        tableCard.add(new JScrollPane(createStyledTable(metricsTableModel)));
        right.add(tableCard, BorderLayout.CENTER);

        JPanel statsCard = createStatsPanel();
        statsCard.setPreferredSize(new Dimension(0, 250));
        right.add(statsCard, BorderLayout.SOUTH);

        split.setRightComponent(right);
        dash.add(split, BorderLayout.CENTER);

        return dash;
    }

    // --- VISTA 2: TABLAS DETALLADAS (Con Dueño e IP en todas) ---
    private JPanel createTablesView() {
        JPanel panel = new JPanel(new BorderLayout(20, 20));
        panel.setBackground(BG_MAIN); panel.setBorder(new EmptyBorder(20, 20, 20, 20));

        JLabel title = new JLabel("Análisis Detallado (Todas incluyen Propietario e IP)");
        title.setFont(new Font("SansSerif", Font.BOLD, 22)); title.setForeground(TEXT_PRIMARY);
        panel.add(title, BorderLayout.NORTH);

        JTabbedPane tabs = new JTabbedPane();
        tabs.setBackground(BG_MAIN); tabs.setForeground(TEXT_PRIMARY); tabs.setFont(FONT_BOLD);

        // Definición de columnas para cada tabla
        modelCola = new DefaultTableModel(new String[]{"ID", "Dueño", "IP", "Llegada (C)", "Burst (t)"}, 0);
        modelFin = new DefaultTableModel(new String[]{"ID", "Dueño", "IP", "Inicio", "Fin (F)"}, 0);
        modelEspera = new DefaultTableModel(new String[]{"ID", "Dueño", "IP", "Inicio", "Espera (E)"}, 0);
        modelPenal = new DefaultTableModel(new String[]{"ID", "Dueño", "IP", "Burst (t)", "Resp (F)", "Penal (P)"}, 0);

        tabs.addTab("Cola de Entrada", new JScrollPane(createStyledTable(modelCola)));
        tabs.addTab("Tiempos Finalización", new JScrollPane(createStyledTable(modelFin)));
        tabs.addTab("Tiempos de Espera", new JScrollPane(createStyledTable(modelEspera)));
        tabs.addTab("Índice Penalización", new JScrollPane(createStyledTable(modelPenal)));

        panel.add(tabs, BorderLayout.CENTER);
        return panel;
    }

    private JPanel createTerminalView() {
        JPanel panel = new JPanel(new BorderLayout(20, 20));
        panel.setBackground(BG_MAIN); panel.setBorder(new EmptyBorder(20, 20, 20, 20));
        JLabel title = new JLabel("Log del Sistema (Terminal)");
        title.setFont(new Font("SansSerif", Font.BOLD, 22)); title.setForeground(TEXT_PRIMARY);
        panel.add(title, BorderLayout.NORTH);
        terminalArea = new JTextArea();
        terminalArea.setBackground(new Color(10, 12, 18)); terminalArea.setForeground(new Color(0, 255, 100));
        terminalArea.setFont(FONT_MONO); terminalArea.setEditable(false);
        panel.add(new JScrollPane(terminalArea), BorderLayout.CENTER);
        return panel;
    }

    private void schedulerLoop() {
        log("Servidor iniciado. Esperando conexiones en puerto 8080...");
        while (true) {
            try {
                if (currentJob == null && !jobQueue.isEmpty()) {
                    currentJob = jobQueue.poll();
                    if (currentJob != null) {
                        currentJob.setStartTime(System.currentTimeMillis());
                        log(">>> Iniciando: " + currentJob.getId() + " de " + currentJob.getOwner() + " (" + currentJob.getClientIp() + ")");

                        while (currentJob.getRemainingTime() > 0) {
                            Thread.sleep(1000);
                            currentJob.setRemainingTime(currentJob.getRemainingTime() - 1);
                        }

                        currentJob.setFinishTime(System.currentTimeMillis());

                        double t = currentJob.getTotalBurstTime();
                        double F = (currentJob.getFinishTime() - currentJob.getArrivalTime()) / 1000.0;
                        double E = F - t; if(E < 0) E = 0;
                        double P = (t > 0) ? F / t : 0;

                        historyLog.add(currentJob);
                        log("<<< Fin: " + currentJob.getId());

                        updateAllTables(currentJob, t, F, E, P);
                        updateRecents();

                        currentJob = null;
                    }
                }
                Thread.sleep(100);
            } catch (Exception e) { e.printStackTrace(); }
        }
    }

    private void updateAllTables(CyberJob j, double t, double F, double E, double P) {
        SwingUtilities.invokeLater(() -> {
            SimpleDateFormat sdf = new SimpleDateFormat("HH:mm:ss");
            String arr = sdf.format(j.getArrivalTime());
            String sta = sdf.format(j.getStartTime());
            String fin = sdf.format(j.getFinishTime());
            DecimalFormat df = new DecimalFormat("0.00");

            // Tabla Principal Dashboard (Con IP y Dueño)
            metricsTableModel.addRow(new Object[]{
                    j.getId(), j.getOwner(), j.getClientIp(), df.format(E), df.format(F), df.format(P)
            });

            // Tablas Detalladas (Con IP y Dueño)
            modelCola.addRow(new Object[]{j.getId(), j.getOwner(), j.getClientIp(), arr, (int)t});
            modelFin.addRow(new Object[]{j.getId(), j.getOwner(), j.getClientIp(), sta, fin});
            modelEspera.addRow(new Object[]{j.getId(), j.getOwner(), j.getClientIp(), sta, df.format(E)});
            modelPenal.addRow(new Object[]{j.getId(), j.getOwner(), j.getClientIp(), (int)t, df.format(F), df.format(P)});
        });
    }

    private void updateGUI() {
        if (currentJob != null) {
            long now = System.currentTimeMillis();
            long elapsed = now - currentJob.getStartTime();
            double totalMs = currentJob.getTotalBurstTime() * 1000;
            int pct = (int)((elapsed * 100) / totalMs); if(pct>100) pct=100;
            lblExecName.setText(currentJob.getOwner() + " [" + currentJob.getId() + "]");
            lblExecTime.setText(String.format("%.1f / %d s", elapsed/1000.0, currentJob.getTotalBurstTime()));
            progressExec.setValue(pct); progressExec.setString(pct + "%");
        } else {
            lblExecName.setText("Inactivo"); lblExecTime.setText("---");
            progressExec.setValue(0); progressExec.setString("0%");
        }

        int total = historyLog.size();
        Set<String> clients = new HashSet<>();
        double sumWait = 0, sumResp = 0;
        for(CyberJob j : historyLog) {
            clients.add(j.getOwner());
            double F = (j.getFinishTime() - j.getArrivalTime()) / 1000.0;
            double t = j.getTotalBurstTime();
            sumResp += F; sumWait += (F - t);
        }
        lblStatProcs.setText(fmtStat("Total Procesos", total+""));
        lblStatClients.setText(fmtStat("Total Clientes", clients.size()+""));
        lblStatWait.setText(fmtStat("Prom. Espera", String.format("%.2f s", total>0 ? sumWait/total : 0)));
        lblStatResp.setText(fmtStat("Prom. Respuesta", String.format("%.2f s", total>0 ? sumResp/total : 0)));

        ganttPanel.repaint();
    }

    private void updateRecents() {
        SwingUtilities.invokeLater(() -> {
            recentJobsPanel.removeAll();
            int c = 0;
            for(int i=historyLog.size()-1; i>=0 && c<3; i--) {
                recentJobsPanel.add(createRecentCard(historyLog.get(i))); c++;
            }
            while(c < 3) { recentJobsPanel.add(createRecentCard(null)); c++; }
            recentJobsPanel.revalidate(); recentJobsPanel.repaint();
        });
    }

    // COMPONENTES VISUALES
    private JPanel createExecPanel() {
        JPanel p = new JPanel(new BorderLayout()); p.setBackground(BG_CARD);
        p.setBorder(BorderFactory.createTitledBorder(new LineBorder(ACCENT_GREEN, 2), " PROCESO EN EJECUCIÓN ", TitledBorder.LEFT, TitledBorder.TOP, FONT_BOLD, ACCENT_GREEN));
        JPanel content = new JPanel(new GridLayout(3, 1)); content.setOpaque(false); content.setBorder(new EmptyBorder(20,20,20,20));
        lblExecName = new JLabel("Inactivo", SwingConstants.CENTER); lblExecName.setFont(new Font("SansSerif", Font.BOLD, 28)); lblExecName.setForeground(ACCENT_GREEN);
        lblExecTime = new JLabel("---", SwingConstants.CENTER); lblExecTime.setFont(FONT_UI); lblExecTime.setForeground(TEXT_SECONDARY);
        progressExec = new JProgressBar(0, 100); progressExec.setForeground(ACCENT_GREEN); progressExec.setBackground(new Color(30,40,60)); progressExec.setStringPainted(true);
        content.add(lblExecName); content.add(lblExecTime); content.add(progressExec);
        p.add(content); return p;
    }

    private JPanel createStatsPanel() {
        JPanel p = new JPanel(new GridLayout(4, 1, 10, 10)); p.setBackground(BG_CARD);
        p.setBorder(BorderFactory.createTitledBorder(new LineBorder(ACCENT_PURPLE, 2), " ESTADÍSTICAS ", TitledBorder.LEFT, TitledBorder.TOP, FONT_BOLD, ACCENT_PURPLE));
        p.setBorder(BorderFactory.createCompoundBorder(p.getBorder(), new EmptyBorder(20,20,20,20)));
        lblStatProcs = new JLabel(); lblStatClients = new JLabel(); lblStatWait = new JLabel(); lblStatResp = new JLabel();
        p.add(lblStatProcs); p.add(lblStatClients); p.add(lblStatWait); p.add(lblStatResp);
        JPanel w = new JPanel(new BorderLayout()); w.setBackground(BG_CARD); w.add(p); return w;
    }

    private JPanel createRecentCard(CyberJob j) {
        JPanel p = new JPanel(new BorderLayout()); p.setBackground(BG_CARD);
        p.setBorder(BorderFactory.createLineBorder(new Color(255,255,255,20)));
        if(j!=null) {
            JLabel l1 = new JLabel(j.getId()); l1.setFont(FONT_BOLD); l1.setForeground(ACCENT_TEAL);
            JLabel l2 = new JLabel("Burst: "+j.getTotalBurstTime()); l2.setForeground(TEXT_SECONDARY);
            p.add(l1, BorderLayout.NORTH); p.add(l2, BorderLayout.CENTER);
            JPanel col = new JPanel(); col.setBackground(j.getSignatureColor()); col.setPreferredSize(new Dimension(5,0));
            p.add(col, BorderLayout.WEST);
        }
        return p;
    }

    class GanttCanvas extends JPanel {
        public GanttCanvas() { setBackground(BG_CARD); }
        @Override protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g; g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(new Color(255,255,255,10)); for(int i=0; i<getWidth(); i+=50) g2.drawLine(i,0,i,getHeight());
            long now = System.currentTimeMillis(); long window = 60000; double pxMs = (double)getWidth() / window; int y = 20;
            synchronized(historyLog) {
                for(CyberJob j : historyLog) { if(j.getFinishTime() < now-window) continue; drawBar(g2, j, now-window, pxMs, y, false); y+=35; }
            }
            if(currentJob!=null) drawBar(g2, currentJob, now-window, pxMs, y, true);
        }
        private void drawBar(Graphics2D g, CyberJob j, long start, double scale, int y, boolean active) {
            long js = j.getStartTime(); long je = active ? System.currentTimeMillis() : j.getFinishTime();
            int x = (int)((js - start) * scale); int w = (int)((je - js) * scale); if(w<5) w=5;
            g.setColor(j.getSignatureColor()); g.fillRoundRect(x,y,w,25,8,8);
            g.setColor(TEXT_PRIMARY); g.drawString(j.getId(), x+5, y+17);
        }
    }

    private void detectAndShowIP() {
        try {
            Enumeration<NetworkInterface> interfaces = NetworkInterface.getNetworkInterfaces();
            String bestIP = "127.0.0.1";
            while (interfaces.hasMoreElements()) {
                NetworkInterface iface = interfaces.nextElement();
                if (iface.isLoopback() || !iface.isUp()) continue;
                Enumeration<InetAddress> addresses = iface.getInetAddresses();
                while(addresses.hasMoreElements()) {
                    InetAddress addr = addresses.nextElement();
                    if (addr.getAddress().length == 4) bestIP = addr.getHostAddress();
                }
            }
            lblIpDisplay.setText(" " + bestIP + ":8080 ");
        } catch (Exception e) { lblIpDisplay.setText(" 127.0.0.1:8080 "); }
    }

    private void log(String m) { SwingUtilities.invokeLater(() -> terminalArea.append(m + "\n")); }
    private String fmtStat(String t, String v) { return "<html><div style='margin-bottom:5px'><span style='color:#A0AABD; font-size:12px'>"+t+"</span><br/><span style='color:#00D2E6; font-size:24px'>"+v+"</span></div></html>"; }
    private JPanel createCard(String t, Color c) { JPanel p = new JPanel(new BorderLayout()); p.setBackground(BG_CARD); JLabel l = new JLabel(t); l.setFont(FONT_BOLD); l.setForeground(c); l.setBorder(new EmptyBorder(10,10,10,10)); p.add(l, BorderLayout.NORTH); return p; }
    private JTable createStyledTable(DefaultTableModel m) { JTable t = new JTable(m); t.setBackground(BG_MAIN); t.setForeground(TEXT_PRIMARY); t.setRowHeight(30); t.getTableHeader().setBackground(BG_CARD); t.getTableHeader().setForeground(ACCENT_TEAL); DefaultTableCellRenderer c = new DefaultTableCellRenderer(); c.setHorizontalAlignment(JLabel.CENTER); for(int i=0; i<t.getColumnCount(); i++) t.getColumnModel().getColumn(i).setCellRenderer(c); return t; }
    private JButton createNavButton(String txt, String card) { JButton b = new JButton(txt); b.setForeground(TEXT_SECONDARY); b.setBackground(BG_SIDEBAR); b.setFont(FONT_UI); b.setFocusPainted(false); b.setBorderPainted(false); b.setMaximumSize(new Dimension(200, 45)); b.addMouseListener(new MouseAdapter() { public void mouseEntered(MouseEvent e) { b.setForeground(TEXT_PRIMARY); b.setBackground(BG_CARD); } public void mouseExited(MouseEvent e) { b.setForeground(TEXT_SECONDARY); b.setBackground(BG_SIDEBAR); } }); b.addActionListener(e -> cardLayout.show(mainPanel, card)); return b; }

    public static class SchedulerAPI {
        public String submitJob(String id, String owner, int burstTime, String clientIp) {
            if(burstTime<=0 || burstTime>20) return "ERR_RANGO";
            jobQueue.add(new CyberJob(id, owner, burstTime, clientIp));
            return "OK_COLA_"+jobQueue.size();
        }
        public boolean ping() { return true; }
    }

    public static void main(String[] args) {
        System.setProperty("awt.useSystemAAFontSettings", "on");
        SwingUtilities.invokeLater(() -> new CyberServer().setVisible(true));
        try {
            WebServer ws = new WebServer(8080);
            ws.getXmlRpcServer().setHandlerMapping(new PropertyHandlerMapping() {{ addHandler("Scheduler", SchedulerAPI.class); }});
            ((XmlRpcServerConfigImpl) ws.getXmlRpcServer().getConfig()).setEnabledForExtensions(true);
            ws.start();
        } catch(Exception e) { e.printStackTrace(); }
    }
}