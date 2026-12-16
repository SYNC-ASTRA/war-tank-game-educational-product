package com.syncastra.domain;

import com.syncastra.patterns.factory.SkillEffect;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

/**
 * Representa un objeto coleccionable (power-up) colocado sobre el mapa.
 *
 * <p>Mantiene posición, animación sutil de flotación y envuelve un {@link SkillEffect}
 * creado mediante {@code WeightedSkillFactory}.
 */
public class PickupItem {

    private static final int RENDER_SIZE = 38;
    private static final double PICKUP_RADIUS = 24.0;

    private final double x;
    private final double y;
    private final SkillEffect effect;
    private boolean collected = false;
    private double pulseTime = 0.0;

    public PickupItem(double x, double y, SkillEffect effect) {
        this.x = x;
        this.y = y;
        this.effect = effect;
    }

    public void update(double deltaSeconds) {
        pulseTime += deltaSeconds;
    }

    public boolean collidesWith(Tank tank) {
        if (collected || tank == null || !tank.isAlive()) {
            return false;
        }
        return Math.hypot(x - tank.getX(), y - tank.getY()) <= (PICKUP_RADIUS + tank.getCollisionRadius() * 0.5);
    }

    public void render(Graphics2D g2d) {
        if (collected || effect == null) {
            return;
        }
        BufferedImage icon = effect.getIcon();
        if (icon == null) {
            return;
        }
        // Ligero efecto de pulsación vertical pixel-art para destacar sobre el laberinto
        int bobOffset = (int) Math.round(Math.sin(pulseTime * 4.0) * 2.5);
        int ix = (int) Math.round(x) - RENDER_SIZE / 2;
        int iy = (int) Math.round(y) - RENDER_SIZE / 2 + bobOffset;
        g2d.drawImage(icon, ix, iy, RENDER_SIZE, RENDER_SIZE, null);
    }

    public SkillEffect getEffect() { return effect; }
    public double getX() { return x; }
    public double getY() { return y; }
    public boolean isCollected() { return collected; }
    public void markCollected() { this.collected = true; }
}
