package com.syncastra.patterns.strategy.projectile;

import com.syncastra.assets.AssetManager;
import com.syncastra.assets.SpriteAnimation;
import com.syncastra.domain.Tank;
import com.syncastra.patterns.composite.GameMap;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

/**
 * Nueva mecánica de proyectil estático: <b>Mina de Proximidad</b> animada con {@code mine_sheet.png}.
 *
 * <p>Permanece en el suelo tras ser desplegada, tarda 1.0 segundo en armarse para permitir que el
 * tanque dueño se aleje, parpadea visualmente y detona con daño de área al detectar cualquier tanque cerca.
 */
public class ProximityMine extends AbstractProjectile {

    private static final double ARM_DELAY_SECONDS = 1.0;
    private static final double TRIGGER_RADIUS = 30.0;
    private static final int RENDER_SIZE = 32;

    private final SpriteAnimation blinkAnimation;

    public ProximityMine(double x, double y, Tank owner) {
        super(x, y, 0.0, 0.0, 115, 22.0, 0.0, TRIGGER_RADIUS, owner);
        this.blinkAnimation = new SpriteAnimation(
                AssetManager.getInstance().getSpriteSheet(AssetManager.SHEET_MINE),
                0.35,
                true
        );
    }

    @Override
    protected void stepMovement(double deltaSeconds, GameMap map) {
        // La mina no se desplaza; solo anima su LED de advertencia y se arma tras ARM_DELAY_SECONDS
        blinkAnimation.update(deltaSeconds);
        if (ageSeconds >= ARM_DELAY_SECONDS) {
            armedForOwner = true;
        }
    }

    @Override
    public boolean collidesWith(Tank tank) {
        if (expired || tank == null || !tank.isAlive()) {
            return false;
        }
        // Durante el segundo de armado no detona contra nadie para evitar explosión instantánea
        if (ageSeconds < ARM_DELAY_SECONDS) {
            return false;
        }
        double dist = Math.hypot(x - tank.getX(), y - tank.getY());
        return dist <= (tank.getCollisionRadius() + 14.0);
    }

    @Override
    public void render(Graphics2D g2d) {
        BufferedImage frame = blinkAnimation.getCurrentFrame();
        int ix = (int) Math.round(x);
        int iy = (int) Math.round(y);

        // Anillo sutil de radio de detonación cuando ya está armada
        if (ageSeconds >= ARM_DELAY_SECONDS) {
            g2d.setColor(new Color(239, 68, 68, 55));
            g2d.drawOval(ix - (int) TRIGGER_RADIUS, iy - (int) TRIGGER_RADIUS,
                    (int) (TRIGGER_RADIUS * 2), (int) (TRIGGER_RADIUS * 2));
        }

        if (frame != null) {
            g2d.drawImage(frame, ix - RENDER_SIZE / 2, iy - RENDER_SIZE / 2, RENDER_SIZE, RENDER_SIZE, null);
        }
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
