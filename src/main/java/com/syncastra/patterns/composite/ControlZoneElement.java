package com.syncastra.patterns.composite;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;

/**
 * Hoja (Leaf) no sólida del patrón <b>Composite</b> que representa una zona capturable
 * para el modo <i>Rey de la Colina (King of the Hill)</i>.
 */
public class ControlZoneElement implements MapElement {

    private final double centerX;
    private final double centerY;
    private final double radius;
    private Color ownerColor = new Color(140, 150, 165);
    private double captureProgress = 0.0; // 0.0 a 1.0

    public ControlZoneElement(double centerX, double centerY, double radius) {
        this.centerX = centerX;
        this.centerY = centerY;
        this.radius = radius;
    }

    public boolean containsPoint(double px, double py) {
        double dx = px - centerX;
        double dy = py - centerY;
        return (dx * dx + dy * dy) <= (radius * radius);
    }

    public void setCaptureState(Color ownerColor, double progress) {
        this.ownerColor = ownerColor != null ? ownerColor : new Color(140, 150, 165);
        this.captureProgress = Math.max(0.0, Math.min(1.0, progress));
    }

    @Override
    public void render(Graphics2D g2d) {
        int r = (int) Math.round(radius);
        int x = (int) Math.round(centerX - radius);
        int y = (int) Math.round(centerY - radius);

        // Relleno translúcido
        g2d.setColor(new Color(ownerColor.getRed(), ownerColor.getGreen(), ownerColor.getBlue(), 55));
        g2d.fillOval(x, y, r * 2, r * 2);

        // Borde discontinuo de zona táctica
        g2d.setColor(new Color(ownerColor.getRed(), ownerColor.getGreen(), ownerColor.getBlue(), 210));
        g2d.setStroke(new BasicStroke(3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 0, new float[]{10f, 8f}, 0));
        g2d.drawOval(x, y, r * 2, r * 2);

        // Arco de progreso de captura
        if (captureProgress > 0.0) {
            g2d.setStroke(new BasicStroke(5f));
            int arcAngle = (int) Math.round(-360.0 * captureProgress);
            g2d.drawArc(x - 5, y - 5, r * 2 + 10, r * 2 + 10, 90, arcAngle);
        }
    }

    @Override
    public boolean collidesWithPoint(double x, double y) {
        // La zona es transitable; no bloquea tanques ni balas
        return false;
    }

    @Override
    public boolean collidesWithCircle(double centerX, double centerY, double radius) {
        return false;
    }

    public double getCenterX() {
        return centerX;
    }

    public double getCenterY() {
        return centerY;
    }

    public double getRadius() {
        return radius;
    }
}
