package com.syncastra.patterns.strategy.projectile;

import com.syncastra.assets.AssetManager;
import com.syncastra.assets.SpriteAnimation;
import com.syncastra.domain.SmokeParticle;
import com.syncastra.domain.Tank;
import com.syncastra.patterns.composite.GameMap;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.List;

/**
 * Nuevo proyectil: <b>Cohete Perseguidor Automático (Homing Rocket)</b>.
 *
 * <p>Detecta automáticamente al tanque enemigo más cercano, ajusta continuamente su trayectoria
 * para perseguirlo (esquivando muros al vuelo) y emite un rastro de humo difuminado que mezcla
 * el <b>color de la base</b> en un extremo con el <b>color del cañón</b> del tanque perseguido en el otro.
 */
public class HomingRocket extends AbstractProjectile {

    private static final double SPEED_PX_SEC = 215.0;
    private static final double MAX_TURN_RATE_RAD_SEC = 3.2;
    private static final int RENDER_SIZE = 28;
    private static final double SMOKE_INTERVAL_SECONDS = 0.035;

    private final SpriteAnimation animation;
    private Tank lockedTarget;
    private double smokeTimer = 0.0;

    public HomingRocket(double x, double y, double angle, Tank owner) {
        super(x, y, angle, SPEED_PX_SEC, 115, 7.5, 48.0, 6.0, owner);
        this.animation = new SpriteAnimation(
                AssetManager.getInstance().getSpriteSheet(AssetManager.SHEET_ROCKET),
                0.055,
                true
        );
    }

    /**
     * Actualiza la selección del objetivo más cercano y gira el cohete hacia él, generando
     * humo difuminado con los colores del tanque perseguido.
     */
    public void updateHoming(double deltaSeconds, GameMap map, List<Tank> allTanks, List<SmokeParticle> smokeOut) {
        if (expired) {
            return;
        }

        // Adquirir o refrescar el enemigo vivo más cercano
        lockedTarget = findNearestEnemy(allTanks);

        if (lockedTarget != null) {
            double desiredAngle = Math.atan2(lockedTarget.getY() - y, lockedTarget.getX() - x);

            // Evasión ligera de muros frontales para rodear esquinas al perseguir
            double probeX = x + Math.cos(angle) * 34.0;
            double probeY = y + Math.sin(angle) * 34.0;
            if (map != null && map.isWall(probeX, probeY)) {
                boolean leftClear = !map.isWall(x + Math.cos(angle - 0.85) * 34.0, y + Math.sin(angle - 0.85) * 34.0);
                boolean rightClear = !map.isWall(x + Math.cos(angle + 0.85) * 34.0, y + Math.sin(angle + 0.85) * 34.0);
                if (leftClear && !rightClear) {
                    desiredAngle = angle - 1.2;
                } else if (rightClear && !leftClear) {
                    desiredAngle = angle + 1.2;
                }
            }

            double diff = normalizeAngle(desiredAngle - angle);
            double maxTurn = MAX_TURN_RATE_RAD_SEC * deltaSeconds;
            double appliedTurn = Math.max(-maxTurn, Math.min(maxTurn, diff));
            angle += appliedTurn;
            vx = Math.cos(angle) * SPEED_PX_SEC;
            vy = Math.sin(angle) * SPEED_PX_SEC;
        }

        // Emitir humo difuminado bicolor con los colores del tanque perseguido
        smokeTimer += deltaSeconds;
        if (smokeOut != null && smokeTimer >= SMOKE_INTERVAL_SECONDS) {
            smokeTimer = 0.0;
            Color baseCol = lockedTarget != null ? lockedTarget.getBaseColor() : new Color(245, 158, 11);
            Color cannonCol = lockedTarget != null ? lockedTarget.getCannonColor() : new Color(239, 68, 68);
            double tailX = x - Math.cos(angle) * 12.0;
            double tailY = y - Math.sin(angle) * 12.0;
            smokeOut.add(SmokeParticle.createHomingTrail(tailX, tailY, angle, baseCol, cannonCol));
        }
    }

    private Tank findNearestEnemy(List<Tank> allTanks) {
        if (allTanks == null) {
            return null;
        }
        Tank best = null;
        double bestDist = Double.MAX_VALUE;
        for (Tank candidate : allTanks) {
            if (candidate == null || !candidate.isAlive() || candidate == owner) {
                continue;
            }
            if (owner != null && owner.isAllyOf(candidate)) {
                continue;
            }
            double dist = Math.hypot(candidate.getX() - x, candidate.getY() - y);
            if (dist < bestDist) {
                bestDist = dist;
                best = candidate;
            }
        }
        return best;
    }

    private double normalizeAngle(double a) {
        while (a > Math.PI) a -= 2.0 * Math.PI;
        while (a < -Math.PI) a += 2.0 * Math.PI;
        return a;
    }

    @Override
    protected void stepMovement(double deltaSeconds, GameMap map) {
        animation.update(deltaSeconds);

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

    public Tank getLockedTarget() {
        return lockedTarget;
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
