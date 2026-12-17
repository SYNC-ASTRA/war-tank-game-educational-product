package com.syncastra.patterns.composite;

import com.syncastra.domain.Tank;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Polygon;

/**
 * Hoja (Leaf) no sólida del patrón <b>Composite</b> que representa una base y su bandera
 * para el modo <b>Captura la Bandera (CTF)</b>.
 *
 * <p>Gestiona los estados de la bandera: en base ({@code atHome}), transportada por un tanque
 * ({@code carrier != null}) o caída en el suelo tras eliminar al portador.
 */
public class FlagElement implements MapElement {

    private static final double BASE_RADIUS = 44.0;

    private final int teamId;
    private final Color teamColor;
    private final double homeX;
    private final double homeY;

    private double currentX;
    private double currentY;
    private Tank carrier;
    private boolean atHome = true;

    public FlagElement(int teamId, Color teamColor, double homeX, double homeY) {
        this.teamId = teamId;
        this.teamColor = teamColor;
        this.homeX = homeX;
        this.homeY = homeY;
        this.currentX = homeX;
        this.currentY = homeY;
    }

    /**
     * Sincroniza la posición de la bandera con el tanque que la transporta; si muere, la deja caer.
     */
    public void update() {
        if (carrier != null) {
            if (carrier.isAlive()) {
                currentX = carrier.getX();
                currentY = carrier.getY();
            } else {
                drop();
            }
        }
    }

    public void pickUp(Tank tank) {
        this.carrier = tank;
        this.atHome = false;
        if (tank != null) {
            this.currentX = tank.getX();
            this.currentY = tank.getY();
        }
    }

    public void drop() {
        this.carrier = null;
        this.atHome = false;
    }

    public void returnHome() {
        this.carrier = null;
        this.atHome = true;
        this.currentX = homeX;
        this.currentY = homeY;
    }

    public boolean isTankNearFlag(Tank tank) {
        if (tank == null || !tank.isAlive()) {
            return false;
        }
        return Math.hypot(tank.getX() - currentX, tank.getY() - currentY) <= 32.0;
    }

    public boolean isTankInHomeBase(Tank tank) {
        if (tank == null || !tank.isAlive()) {
            return false;
        }
        return Math.hypot(tank.getX() - homeX, tank.getY() - homeY) <= BASE_RADIUS;
    }

    @Override
    public void render(Graphics2D g2d) {
        int hx = (int) Math.round(homeX);
        int hy = (int) Math.round(homeY);
        int r = (int) Math.round(BASE_RADIUS);

        // Base del equipo en el suelo
        g2d.setColor(new Color(teamColor.getRed(), teamColor.getGreen(), teamColor.getBlue(), 55));
        g2d.fillOval(hx - r, hy - r, r * 2, r * 2);
        g2d.setColor(new Color(teamColor.getRed(), teamColor.getGreen(), teamColor.getBlue(), 210));
        g2d.setStroke(new BasicStroke(3f));
        g2d.drawOval(hx - r, hy - r, r * 2, r * 2);

        // Bandera (en base, caída o montada encima del portador)
        int fx = (int) Math.round(currentX);
        int fy = (int) Math.round(currentY) - (carrier != null ? 18 : 0);

        // Mástil
        g2d.setColor(new Color(241, 245, 249));
        g2d.setStroke(new BasicStroke(3f));
        g2d.drawLine(fx, fy + 10, fx, fy - 24);

        // Banderín triangular del color del equipo
        Polygon pennant = new Polygon(
                new int[]{fx + 1, fx + 24, fx + 1},
                new int[]{fy - 24, fy - 16, fy - 8},
                3
        );
        g2d.setColor(teamColor);
        g2d.fillPolygon(pennant);
        g2d.setColor(new Color(15, 23, 42));
        g2d.setStroke(new BasicStroke(1.5f));
        g2d.drawPolygon(pennant);
    }

    @Override
    public boolean collidesWithPoint(double x, double y) { return false; }

    @Override
    public boolean collidesWithCircle(double centerX, double centerY, double radius) { return false; }

    public int getTeamId() { return teamId; }
    public double getHomeX() { return homeX; }
    public double getHomeY() { return homeY; }
    public double getCurrentX() { return currentX; }
    public double getCurrentY() { return currentY; }
    public Tank getCarrier() { return carrier; }
    public boolean isCarried() { return carrier != null; }
    public boolean isAtHome() { return atHome; }
}
