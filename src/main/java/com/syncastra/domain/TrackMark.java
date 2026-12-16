package com.syncastra.domain;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Graphics2D;

/**
 * Huella de orugas dejada sobre el piso cuando un tanque se desplaza.
 *
 * <p>Se desvanece gradualmente mediante transparencia alfa hasta desaparecer por completo,
 * aportando sensación táctil de peso y movimiento sin impactar el rendimiento.
 */
public class TrackMark {

    private static final double DEFAULT_LIFETIME_SECONDS = 4.2;
    private static final float INITIAL_ALPHA = 0.45f;
    private static final int TRACK_OFFSET_Y = 14;
    private static final int TREAD_LENGTH = 5;
    private static final int TREAD_THICKNESS = 4;

    private final double x;
    private final double y;
    private final double angle;
    private final double maxLifetimeSeconds;
    private double remainingSeconds;

    public TrackMark(double x, double y, double angle) {
        this(x, y, angle, DEFAULT_LIFETIME_SECONDS);
    }

    public TrackMark(double x, double y, double angle, double lifetimeSeconds) {
        this.x = x;
        this.y = y;
        this.angle = angle;
        this.maxLifetimeSeconds = Math.max(0.2, lifetimeSeconds);
        this.remainingSeconds = this.maxLifetimeSeconds;
    }

    /**
     * Reduce el tiempo de vida restante de la huella.
     */
    public void update(double deltaSeconds) {
        remainingSeconds = Math.max(0.0, remainingSeconds - deltaSeconds);
    }

    /**
     * Indica si la huella ya se desvaneció por completo.
     */
    public boolean isExpired() {
        return remainingSeconds <= 0.0;
    }

    /**
     * Calcula la opacidad actual entre {@code 0.0} y {@value #INITIAL_ALPHA}.
     */
    public float getAlpha() {
        return (float) (INITIAL_ALPHA * (remainingSeconds / maxLifetimeSeconds));
    }

    /**
     * Dibuja el par de marcas oscuras de las orugas izquierda y derecha con opacidad decreciente.
     */
    public void render(Graphics2D g2d) {
        float alpha = getAlpha();
        if (alpha <= 0.01f) {
            return;
        }
        Graphics2D copy = (Graphics2D) g2d.create();
        Composite previous = copy.getComposite();
        copy.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha));
        copy.translate(x, y);
        copy.rotate(angle);

        copy.setColor(new Color(24, 28, 34));
        // Oruga superior (izquierda relativa) y oruga inferior (derecha relativa)
        copy.fillRect(-TREAD_LENGTH / 2, -TRACK_OFFSET_Y - TREAD_THICKNESS / 2, TREAD_LENGTH, TREAD_THICKNESS);
        copy.fillRect(-TREAD_LENGTH / 2, TRACK_OFFSET_Y - TREAD_THICKNESS / 2, TREAD_LENGTH, TREAD_THICKNESS);

        copy.setComposite(previous);
        copy.dispose();
    }
}
