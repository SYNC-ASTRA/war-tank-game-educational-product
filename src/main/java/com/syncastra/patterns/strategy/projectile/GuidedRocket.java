package com.syncastra.patterns.strategy.projectile;

import com.syncastra.assets.AssetManager;
import com.syncastra.assets.SpriteAnimation;
import com.syncastra.domain.Tank;
import com.syncastra.patterns.composite.GameMap;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

/**
 * Cohete teledirigido animado que utiliza los 6 fotogramas de {@code rocket_sheet.png}.
 *
 * <p>Al impactar contra muros o enemigos, detona con daño elevado y efecto visual de explosión.
 */
public class GuidedRocket extends AbstractProjectile {

    private static final double SPEED_PX_SEC = 235.0;
    private static final int RENDER_SIZE = 44;

    private final SpriteAnimation animation;

    public GuidedRocket(double x, double y, double angle, Tank owner) {
        super(x, y, angle, SPEED_PX_SEC, 135, 6.5, 52.0, 9.0, owner);
        this.animation = new SpriteAnimation(
                AssetManager.getInstance().getSpriteSheet(AssetManager.SHEET_ROCKET),
                0.06,
                true
        );
    }

    /**
     * Permite al tanque dueño girar la trayectoria del cohete mientras está en vuelo.
     *
     * @param angleDelta Cambio de ángulo en radianes.
     */
    public void steer(double angleDelta) {
        this.angle += angleDelta;
        this.vx = Math.cos(angle) * SPEED_PX_SEC;
        this.vy = Math.sin(angle) * SPEED_PX_SEC;
    }

    @Override
    protected void stepMovement(double deltaSeconds, GameMap map) {
        animation.update(deltaSeconds);

        // Movimiento continuo por sub-pasos para evitar que el cohete atraviese muros delgados
        double totalDist = Math.hypot(vx * deltaSeconds, vy * deltaSeconds);
        int subSteps = Math.max(1, (int) Math.ceil(totalDist / 3.0));
        double subDt = deltaSeconds / subSteps;

        for (int i = 0; i < subSteps; i++) {
            double nextX = x + vx * subDt;
            double nextY = y + vy * subDt;

            if (map.isWall(nextX, nextY)) {
                if (map.damageDestructibleAt(nextX, nextY, damage)) {
                    wallDestroyedThisTick = true;
                }
                expired = true;
                return;
            }
            x = nextX;
            y = nextY;
        }
    }

    @Override
    public void render(Graphics2D g2d) {
        BufferedImage frame = animation.getCurrentFrame();
        if (frame == null) {
            return;
        }
        Graphics2D copy = (Graphics2D) g2d.create();
        copy.translate(x, y);
        copy.rotate(angle);
        copy.drawImage(frame, -RENDER_SIZE / 2, -RENDER_SIZE / 2, RENDER_SIZE, RENDER_SIZE, null);
        copy.dispose();
    }

    @Override
    public double getSplashRadius() {
        return 42.0;
    }

    @Override
    public boolean triggersExplosionEffect() {
        return true;
    }
}
