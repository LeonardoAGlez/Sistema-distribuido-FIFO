package com.cybersystems;

import java.io.Serializable;
import java.awt.Color;

public class CyberJob implements Serializable {
    private static final long serialVersionUID = 2025L;

    private String id;
    private String owner;
    private String clientIp; // <--- NUEVO CAMPO
    private int totalBurstTime;
    private int remainingTime;
    private String status;

    private long arrivalTime;
    private long startTime;
    private long finishTime;

    private int colorR, colorG, colorB;

    public CyberJob() {}

    // Constructor actualizado para recibir IP
    public CyberJob(String id, String owner, int burstTime, String clientIp) {
        this.id = id;
        this.owner = owner;
        this.totalBurstTime = burstTime;
        this.remainingTime = burstTime;
        this.clientIp = clientIp;
        this.status = "PENDING";
        this.arrivalTime = System.currentTimeMillis();

        int hash = id.hashCode();
        Color c = new Color((hash & 0x000055) >> 16, (hash & 0x0055FF) >> 8, (hash & 0x0000FF));
        float[] hsb = Color.RGBtoHSB(c.getRed(), c.getGreen(), c.getBlue(), null);
        c = Color.getHSBColor(hsb[0], 0.7f, 0.9f);

        this.colorR = c.getRed();
        this.colorG = c.getGreen();
        this.colorB = c.getBlue();
    }

    public String getId() { return id; }
    public String getOwner() { return owner; }
    public String getClientIp() { return clientIp; } // Getter IP
    public int getTotalBurstTime() { return totalBurstTime; }

    public int getRemainingTime() { return remainingTime; }
    public void setRemainingTime(int t) { this.remainingTime = t; }

    public String getStatus() { return status; }
    public void setStatus(String s) { this.status = s; }

    public long getArrivalTime() { return arrivalTime; }

    public long getStartTime() { return startTime; }
    public void setStartTime(long startTime) { this.startTime = startTime; }

    public long getFinishTime() { return finishTime; }
    public void setFinishTime(long finishTime) { this.finishTime = finishTime; }

    public Color getSignatureColor() { return new Color(colorR, colorG, colorB); }
}