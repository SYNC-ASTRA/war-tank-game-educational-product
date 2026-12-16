package com.syncastra.patterns.strategy.projectile;

import com.syncastra.assets.AssetManager;
import com.syncastra.assets.SpriteAnimation;
import com.syncastra.domain.Tank;
import com.syncastra.patterns.composite.GameMap;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

/**
 * <b>Mina de Proximidad con Camuflaje</b> animada con {@code mine_sheet.png}.
 *
 * <p><b>Ciclo de vida táctico:</b>
 * <ol>
 *   <li><b>0.0s – 1.0s:</b> Fase de armado (parpadea visible, no detona todavía para dejar salir al dueño).</li>
 *   <li><b>1.0s – 5.0s:</b> Armada y visible en el mapa (se desvanece suavemente entre 4.2s y 5.0s).</li>
 *   <li><b>&gt;= 5.0s:</b> Se camufla volviéndose <b>invisible</b> en el suelo, pero sigue completamente
 *       armada en el mapa esperando que un tanque pase por encima para detonar.</li>
 * </ol>
 */
public class ProximityMine extends AbstractProjectile {

    public static final double ARM_DELAY_SECONDS = 1.0;
    public static final double VISIBLE_DURATION_SECONDS = 5.0;
    private static final double FADE_START_SECONDS = 4.2;
    private static final double TRIGGER_RADIUS = 28.0;
    private static final int RENDER_SIZE = 30;

    private final SpriteAnimation blinkAnimation;

    public ProximityMine(double x, double y, Tank owner) {
        super(x, y, 0.0, 0.0, 115, 38.0, 0.0, TRIGGER_RADIUS, owner);
        this.blinkAnimation = new SpriteAnimation(
                AssetManager.getInstance().getSpriteSheet(AssetManager.SHEET_MINE),
                0.35,
                true
        );
    }

    @Override
    protected void stepMovement(double deltaSeconds, GameMap map) {
        blinkAnimation.update(deltaSeconds);
        if (ageSeconds >= ARM_DELAY_SECONDS) {
            armedForOwner = true;
        }
    }

    /**
     * Indica si la mina ya superó los 5 segundos y está camuflada (invisible) sobre el mapa.
     */
    public boolean isCloaked() {
        return ageSeconds >= VISIBLE_DURATION_SECONDS;
    }

    /**
     * Indica si la mina es actualmente visible para jugadores y bots (juego justo).
     */
    public boolean isVisible() {
        return !expired && !isCloaked();
    }

    @Override
    public boolean collidesWith(Tank tank) {
        if (expired || tank == null || !tank.isAlive()) {
            return false;
        }
        if (ageSeconds < ARM_DELAY_SECONDS) {
            return false;
        }
        double dist = Math.hypot(x - tank.getX(), y - tank.getY());
        return dist <= (tank.getCollisionRadius() + 14.0);
    }

    @Override
    public void render(Graphics2D g2d) {
        if (isCloaked()) {
            // Después de 5 segundos la mina permanece oculta en el mapa, pero sigue armada
            return;
        }

        float alpha = 1.0f;
        if (ageSeconds > FADE_START_SECONDS) {
            double progress = (ageSeconds - FADE_START_SECONDS) / (VISIBLE_DURATION_SECONDS - FADE_START_SECONDS);
            alpha = (float) Math.max(0.0, 1.0 - progress);
        }

        Graphics2D copy = (Graphics2D) g2d.create();
        Composite prev = copy.getComposite();
        copy.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha));

        BufferedImage frame = blinkAnimation.getCurrentFrame();
        int ix = (int) Math.round(x);
        int iy = (int) Math.round(y);

        if (ageSeconds >= ARM_DELAY_SECONDS) {
            copy.setColor(new Color(239, 68, 68, 65));
            copy.drawOval(ix - (int) TRIGGER_RADIUS, iy - (int) TRIGGER_RADIUS,
                    (int) (TRIGGER_RADIUS * 2), (int) (TRIGGER_RADIUS * 2));
        }

        if (frame != null) {
            copy.drawImage(frame, ix - RENDER_SIZE / 2, iy - RENDER_SIZE / 2, RENDER_SIZE, RENDER_SIZE, null);
        }

        copy.setComposite(prev);
        copy.dispose();
    }

    /**
     * Dibuja un contorno de depuración (solo visible cuando se activa F1) para inspeccionar minas ocultas.
     */
    public void renderDebug(Graphics2D g2d) {
        int ix = (int) Math.round(x);
        int iy = (int) Math.round(y);
        int r = (int) Math.round(TRIGGER_RADIUS);
        g2d.setColor(isCloaked() ? new Color(168, 85, 247, 190) : new Color(239, 68, 68, 190));
        g2d.drawOval(ix - r, iy - r, r * 2, r * 2);
    }

    @Override
    public double getSplashRadius() {
        return 58.0;
    }

    @Override
    public boolean triggersExplosionEffect() {
        return true;
    }
}
