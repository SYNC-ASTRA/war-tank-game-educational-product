package com.syncastra.patterns.strategy.projectile;

import com.syncastra.assets.AssetManager;
import com.syncastra.assets.SpriteAnimation;
import com.syncastra.domain.SmokeParticle;
import com.syncastra.domain.Tank;
import com.syncastra.patterns.composite.GameMap;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.image.BufferedImage;
import java.util.Collections;
import java.util.List;

/**
 * Nuevo proyectil: <b>Cohete Perseguidor Automático (Homing Rocket)</b> con navegación <b>A*</b>.
 *
 * <p>Usa el {@code TerrainAnalyzer} pre-calculado del laberinto para <b>esquivar muros y doblar
 * esquinas</b> persiguiendo al enemigo más cercano, mientras emite un rastro de humo difuminado
 * que mezcla el <b>color de la base</b> y el <b>color del cañón</b> del tanque perseguido.
 */
public class HomingRocket extends AbstractProjectile {

    private static final double SPEED_PX_SEC = 215.0;
    private static final double MAX_TURN_RATE_RAD_SEC = 5.6;
    private static final int RENDER_SIZE = 28;
    private static final double SMOKE_INTERVAL_SECONDS = 0.032;

    private final SpriteAnimation animation;
    private Tank lockedTarget;
    private List<Point> navPath = Collections.emptyList();
    private double repathTimer = 0.0;
    private double smokeTimer = 0.0;

    public HomingRocket(double x, double y, double angle, Tank owner) {
        super(x, y, angle, SPEED_PX_SEC, 115, 8.5, 48.0, 6.0, owner);
        this.animation = new SpriteAnimation(
                AssetManager.getInstance().getSpriteSheet(AssetManager.SHEET_ROCKET),
                0.055,
                true
        );
    }

    /**
     * Actualiza la fijación del objetivo más cercano, calcula ruta A* esquivando muros
     * y genera humo difuminado con los colores del tanque perseguido.
     */
    public void updateHoming(double deltaSeconds, GameMap map, List<Tank> allTanks, List<SmokeParticle> smokeOut) {
        if (expired) {
            return;
        }

        lockedTarget = findNearestEnemy(allTanks);

        if (lockedTarget != null) {
            double aimX = lockedTarget.getX();
            double aimY = lockedTarget.getY();

            // Si no hay línea de visión directa, seguir el camino A* pre-analizado para esquivar muros
            if (map != null && !map.hasLineOfSight(x, y, aimX, aimY)) {
                repathTimer -= deltaSeconds;
                if (repathTimer <= 0.0 || navPath.isEmpty()) {
                    navPath = new java.util.ArrayList<>(
                            map.getTerrainAnalyzer().findRocketPath(x, y, aimX, aimY)
                    );
                    repathTimer = 0.16;
                }
                while (navPath.size() > 1 && map.hasLineOfSight(x, y, navPath.get(1).x, navPath.get(1).y)) {
                    navPath.remove(0);
                }
                while (!navPath.isEmpty() && Math.hypot(navPath.get(0).x - x, navPath.get(0).y - y) < 20.0) {
                    navPath.remove(0);
                }
                if (!navPath.isEmpty()) {
                    aimX = navPath.get(0).x;
                    aimY = navPath.get(0).y;
                }
            } else {
                navPath = Collections.emptyList();
            }

            double desiredAngle = Math.atan2(aimY - y, aimX - x);

            // Evasión reactiva extra si un muro queda muy cerca del morro durante un giro cerrado
            if (map != null && map.isWall(x + Math.cos(angle) * 26.0, y + Math.sin(angle) * 26.0)) {
                boolean leftClear = !map.isWall(x + Math.cos(angle - 0.9) * 32.0, y + Math.sin(angle - 0.9) * 32.0);
                boolean rightClear = !map.isWall(x + Math.cos(angle + 0.9) * 32.0, y + Math.sin(angle + 0.9) * 32.0);
                if (leftClear && !rightClear) {
                    desiredAngle = angle - 1.3;
                } else if (rightClear && !leftClear) {
                    desiredAngle = angle + 1.3;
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
