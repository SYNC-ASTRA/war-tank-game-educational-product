package com.syncastra.patterns.composite;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;

/**
 * Hoja (Leaf) del patrón <b>Composite</b> que representa un bloque/barricada destructible.
 *
 * <p>Bloquea tanques y balas mientras tiene vida, muestra grietas al dañarse y desaparece
 * al llegar a 0 HP abriendo nuevos caminos tácticos en el laberinto.
 */
public class DestructibleWallElement implements MapElement {

    private final double x;
    private final double y;
    private final double size;
    private final int maxHealth;
    private int currentHealth;

    public DestructibleWallElement(double centerX, double centerY, double size, int maxHealth) {
        this.x = centerX - size / 2.0;
        this.y = centerY - size / 2.0;
        this.size = size;
        this.maxHealth = Math.max(1, maxHealth);
        this.currentHealth = this.maxHealth;
    }

    @Override
    public void render(Graphics2D g2d) {
        if (!isActive()) {
            return;
        }
        int ix = (int) Math.round(x);
        int iy = (int) Math.round(y);
        int is = (int) Math.round(size);

        double ratio = (double) currentHealth / maxHealth;

        // Color tipo caja/barricada metálica-madera que se oscurece al recibir daño
        Color fill = ratio > 0.5 ? new Color(168, 114, 58) : new Color(128, 76, 42);
        g2d.setColor(fill);
        g2d.fillRect(ix, iy, is, is);

        // Marco pixel-art
        g2d.setColor(new Color(52, 34, 18));
        g2d.setStroke(new BasicStroke(2f));
        g2d.drawRect(ix, iy, is, is);

        // Cruz estructural interna
        g2d.setColor(new Color(98, 62, 30));
        g2d.drawLine(ix + 3, iy + 3, ix + is - 3, iy + is - 3);
        g2d.drawLine(ix + is - 3, iy + 3, ix + 3, iy + is - 3);

        // Grietas visuales cuando tiene menos del 75% de vida
        if (ratio < 0.75) {
            g2d.setColor(new Color(30, 20, 14));
            g2d.drawLine(ix + is / 2, iy + 2, ix + is / 3, iy + is / 2);
            g2d.drawLine(ix + is / 3, iy + is / 2, ix + (2 * is) / 3, iy + is - 4);
        }
    }

    @Override
    public boolean collidesWithPoint(double px, double py) {
        return isActive() && px >= x && px <= x + size && py >= y && py <= y + size;
    }

    @Override
    public boolean collidesWithCircle(double centerX, double centerY, double radius) {
        if (!isActive()) {
            return false;
        }
        double closestX = Math.max(x, Math.min(centerX, x + size));
        double closestY = Math.max(y, Math.min(centerY, y + size));
        double dx = centerX - closestX;
        double dy = centerY - closestY;
        return (dx * dx + dy * dy) <= (radius * radius);
    }

    @Override
    public boolean damageAt(double px, double py, int damage) {
        // Tolerancia de 6 px para impactos en el borde del bloque
        if (!isActive()) {
            return false;
        }
        if (px >= x - 6 && px <= x + size + 6 && py >= y - 6 && py <= y + size + 6) {
            currentHealth = Math.max(0, currentHealth - Math.max(0, damage));
            return true;
        }
        return false;
    }

    @Override
    public boolean isActive() {
        return currentHealth > 0;
    }

    public int getCurrentHealth() {
        return currentHealth;
    }

    public double getCenterX() {
        return x + size / 2.0;
    }

    public double getCenterY() {
        return y + size / 2.0;
    }
}
