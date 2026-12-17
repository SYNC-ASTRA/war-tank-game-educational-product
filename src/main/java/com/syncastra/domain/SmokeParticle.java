package com.syncastra.domain;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Composite;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Paint;

/**
 * Partícula de humo ligera usada tanto para el tubo de escape del motor de los tanques
 * como para el rastro difuminado bicolor del cohete perseguidor ({@code HomingRocket}).
 *
 * <p>Crece ligeramente y se desvanece suavemente con el tiempo usando {@link AlphaComposite}.
 * Cuando recibe dos colores distintos ({@code primaryColor} y {@code secondaryColor}), renderiza
 * un degradado suave ({@link GradientPaint}) entre ambos extremos de la nube de humo.
 */
public class SmokeParticle {

    private double x;
    private double y;
    private final double vx;
    private final double vy;
    private final double angle;
    private final double startRadius;
    private final double endRadius;
    private final double maxLifetimeSeconds;
    private double remainingSeconds;
    private final float initialAlpha;
    private final Color primaryColor;
    private final Color secondaryColor;

    public SmokeParticle(
            double x,
            double y,
            double vx,
            double vy,
            double angle,
            double startRadius,
            double endRadius,
            double lifetimeSeconds,
            float initialAlpha,
            Color primaryColor,
            Color secondaryColor
    ) {
        this.x = x;
        this.y = y;
        this.vx = vx;
        this.vy = vy;
        this.angle = angle;
        this.startRadius = startRadius;
        this.endRadius = endRadius;
        this.maxLifetimeSeconds = Math.max(0.1, lifetimeSeconds);
        this.remainingSeconds = this.maxLifetimeSeconds;
        this.initialAlpha = Math.max(0.05f, Math.min(1.0f, initialAlpha));
        this.primaryColor = primaryColor != null ? primaryColor : new Color(90, 96, 108);
        this.secondaryColor = secondaryColor != null ? secondaryColor : this.primaryColor;
    }

    /**
     * Crea una partícula de humo gris oscuro para el escape trasero del motor del tanque.
     */
    public static SmokeParticle createEngineExhaust(double x, double y, double tankAngle, boolean moving) {
        double speed = moving ? 26.0 : 12.0;
        double jitter = (Math.random() - 0.5) * 0.5;
        double dir = tankAngle + Math.PI + jitter;
        return new SmokeParticle(
                x, y,
                Math.cos(dir) * speed,
                Math.sin(dir) * speed,
                tankAngle,
                moving ? 3.5 : 2.5,
                moving ? 9.5 : 6.5,
                moving ? 0.65 : 0.85,
                moving ? 0.50f : 0.30f,
                new Color(72, 78, 88),
                new Color(148, 156, 168)
        );
    }

    /**
     * Crea una partícula de humo bicolor difuminado con los colores del tanque perseguido
     * (base en un extremo y cañón en el otro extremo).
     */
    public static SmokeParticle createHomingTrail(
            double x,
            double y,
            double rocketAngle,
            Color targetBaseColor,
            Color targetCannonColor
    ) {
        double backDir = rocketAngle + Math.PI + (Math.random() - 0.5) * 0.35;
        double speed = 18.0;
        return new SmokeParticle(
                x, y,
                Math.cos(backDir) * speed,
                Math.sin(backDir) * speed,
                rocketAngle,
                4.5,
                12.0,
                0.75,
                0.82f,
                targetBaseColor,
                targetCannonColor
        );
    }

    public void update(double deltaSeconds) {
        x += vx * deltaSeconds;
        y += vy * deltaSeconds;
        remainingSeconds = Math.max(0.0, remainingSeconds - deltaSeconds);
    }

    public boolean isExpired() {
        return remainingSeconds <= 0.0;
    }

    public Color getPrimaryColor() {
        return primaryColor;
    }

    public Color getSecondaryColor() {
        return secondaryColor;
    }

    public void render(Graphics2D g2d) {
        if (isExpired()) {
            return;
        }
        double lifeRatio = remainingSeconds / maxLifetimeSeconds; // 1.0 -> 0.0
        float alpha = (float) (initialAlpha * lifeRatio);
        if (alpha <= 0.01f) {
            return;
        }

        double radius = startRadius + (endRadius - startRadius) * (1.0 - lifeRatio);
        int diameter = Math.max(2, (int) Math.round(radius * 2.0));
        int half = diameter / 2;

        Graphics2D copy = (Graphics2D) g2d.create();
        Composite prevComp = copy.getComposite();
        Paint prevPaint = copy.getPaint();

        copy.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha));
        copy.translate(x, y);
        copy.rotate(angle);

        // Difuminado de color en un extremo (arriba/-half = color base) al otro (abajo/+half = color cañón)
        if (!primaryColor.equals(secondaryColor)) {
            GradientPaint gradient = new GradientPaint(
                    0, -half, primaryColor,
                    0, half, secondaryColor
            );
            copy.setPaint(gradient);
        } else {
            copy.setColor(primaryColor);
        }

        copy.fillOval(-half, -half, diameter, diameter);

        copy.setPaint(prevPaint);
        copy.setComposite(prevComp);
        copy.dispose();
    }
}
