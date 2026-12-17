package com.syncastra.patterns.composite;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Font;
import java.awt.Graphics2D;

/**
 * Hoja (Leaf) del patrón <b>Composite</b> que representa una <b>Franja Lateral Segura de Equipo</b>
 * en el modo <b>Batalla por Equipos 5 vs 5</b>.
 *
 * <p><b>Comportamiento dual:</b>
 * <ul>
 *   <li><b>Durante la cuenta regresiva inicial (5s):</b> La línea vertical que delimita la franja
 *       actúa como barrera sólida, impidiendo salir hasta que el contador llega a 0 y la línea se desvanece.</li>
 *   <li><b>Durante toda la partida:</b> La franja coloreada (Roja o Azul) permanece como zona segura
 *       donde los tanques aliados regeneran salud y las balas no generan daño.</li>
 * </ul>
 */
public class TeamSafeZoneElement implements MapElement {

    private static final double GATE_HALF_THICKNESS = 5.0;
    private static final double GATE_FADE_SECONDS = 1.0;
    private static final Font LABEL_FONT = new Font("SansSerif", Font.BOLD, 12);

    private final int teamId;
    private final Color teamColor;
    private final double minX;
    private final double maxX;
    private final double minY;
    private final double maxY;
    private final double gateLineX;
    private final boolean blocksCombat;

    private double gateSecondsRemaining;

    public TeamSafeZoneElement(
            int teamId,
            Color teamColor,
            double minX,
            double maxX,
            double minY,
            double maxY,
            double gateLineX,
            double initialCountdownSeconds
    ) {
        this(teamId, teamColor, minX, maxX, minY, maxY, gateLineX, initialCountdownSeconds, true);
    }

    public TeamSafeZoneElement(
            int teamId,
            Color teamColor,
            double minX,
            double maxX,
            double minY,
            double maxY,
            double gateLineX,
            double initialCountdownSeconds,
            boolean blocksCombat
    ) {
        this.teamId = teamId;
        this.teamColor = teamColor;
        this.minX = minX;
        this.maxX = maxX;
        this.minY = minY;
        this.maxY = maxY;
        this.gateLineX = gateLineX;
        this.gateSecondsRemaining = Math.max(0.0, initialCountdownSeconds);
        this.blocksCombat = blocksCombat;
    }

    /**
     * Avanza el temporizador de la barrera vertical de inicio.
     */
    public void update(double deltaSeconds) {
        if (gateSecondsRemaining > 0.0) {
            gateSecondsRemaining = Math.max(0.0, gateSecondsRemaining - deltaSeconds);
        }
    }

    public boolean isGateClosed() {
        return gateSecondsRemaining > 0.0;
    }

    public double getGateSecondsRemaining() {
        return gateSecondsRemaining;
    }

    public boolean containsPoint(double px, double py) {
        return px >= minX && px <= maxX && py >= minY && py <= maxY;
    }

    @Override
    public void render(Graphics2D g2d) {
        int ix = (int) Math.round(minX);
        int iy = (int) Math.round(minY);
        int iw = (int) Math.round(maxX - minX);
        int ih = (int) Math.round(maxY - minY);

        // Franja vertical translúcida permanente (zona de curación y protección)
        g2d.setColor(new Color(teamColor.getRed(), teamColor.getGreen(), teamColor.getBlue(), 48));
        g2d.fillRect(ix, iy, iw, ih);

        // Borde sutil discontinuo permanente delimitando la zona segura
        g2d.setColor(new Color(teamColor.getRed(), teamColor.getGreen(), teamColor.getBlue(), 135));
        g2d.setStroke(new BasicStroke(2f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_BEVEL, 0, new float[]{8f, 8f}, 0));
        g2d.drawLine((int) Math.round(gateLineX), iy, (int) Math.round(gateLineX), iy + ih);

        // Etiqueta discreta "ZONA SEGURA +"
        g2d.setFont(LABEL_FONT);
        g2d.setColor(new Color(teamColor.getRed(), teamColor.getGreen(), teamColor.getBlue(), 220));
        String label = (teamId == 1 ? "ROJO +" : "AZUL +");
        int lw = g2d.getFontMetrics().stringWidth(label);
        g2d.drawString(label, ix + (iw - lw) / 2, iy + 22);
        g2d.drawString(label, ix + (iw - lw) / 2, iy + ih - 12);

        // Barrera vertical sólida de cuenta regresiva que se desvanece al abrirse
        if (isGateClosed()) {
            float alpha = gateSecondsRemaining <= GATE_FADE_SECONDS
                    ? (float) (gateSecondsRemaining / GATE_FADE_SECONDS)
                    : 1.0f;
            Graphics2D gateG = (Graphics2D) g2d.create();
            Composite prev = gateG.getComposite();
            gateG.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, Math.max(0.05f, alpha)));

            int gx = (int) Math.round(gateLineX);
            // Halo exterior
            gateG.setColor(new Color(teamColor.getRed(), teamColor.getGreen(), teamColor.getBlue(), 140));
            gateG.setStroke(new BasicStroke(10f));
            gateG.drawLine(gx, iy, gx, iy + ih);
            // Núcleo brillante de la barrera
            gateG.setColor(Color.WHITE);
            gateG.setStroke(new BasicStroke(3f));
            gateG.drawLine(gx, iy, gx, iy + ih);

            gateG.setComposite(prev);
            gateG.dispose();
        }
    }

    @Override
    public boolean collidesWithPoint(double x, double y) {
        if (!isGateClosed()) {
            return false;
        }
        return y >= minY && y <= maxY && Math.abs(x - gateLineX) <= GATE_HALF_THICKNESS;
    }

    @Override
    public boolean collidesWithCircle(double centerX, double centerY, double radius) {
        if (!isGateClosed()) {
            return false;
        }
        return centerY + radius >= minY && centerY - radius <= maxY
                && Math.abs(centerX - gateLineX) <= (radius + GATE_HALF_THICKNESS);
    }

    public int getTeamId() { return teamId; }
    public boolean isBlocksCombat() { return blocksCombat; }
    public double getMinX() { return minX; }
    public double getMaxX() { return maxX; }
    public double getMinY() { return minY; }
    public double getMaxY() { return maxY; }
    public double getCenterX() { return (minX + maxX) * 0.5; }
    public double getCenterY() { return (minY + maxY) * 0.5; }
}
