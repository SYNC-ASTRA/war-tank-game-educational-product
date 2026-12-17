package com.syncastra.patterns.strategy.projectile;

import com.syncastra.domain.Tank;
import com.syncastra.patterns.composite.GameMap;

/**
 * Clase base abstracta que centraliza la lógica común de todos los proyectiles.
 *
 * <p><b>Patrón aplicado: Template Method.</b>
 * Elimina la duplicación masiva que existía en las 4 clases {@code Bullet_*} originales,
 * compartiendo tiempo de vida, detección de colisión contra tanques, protección inicial contra
 * autodisparo y daño a muros destructibles del mapa Composite.
 */
public abstract class AbstractProjectile implements Projectile {

    protected double x;
    protected double y;
    protected double vx;
    protected double vy;
    protected double angle;

    protected final Tank owner;
    protected final int damage;
    protected final double maxLifetimeSeconds;
    protected final double selfArmDistance;
    protected final double collisionRadius;

    protected double ageSeconds = 0.0;
    protected boolean armedForOwner = false;
    protected boolean expired = false;
    protected boolean wallDestroyedThisTick = false;

    protected AbstractProjectile(
            double x,
            double y,
            double angle,
            double speedPxPerSec,
            int damage,
            double maxLifetimeSeconds,
            double selfArmDistance,
            double collisionRadius,
            Tank owner
    ) {
        this.x = x;
        this.y = y;
        this.angle = angle;
        this.vx = Math.cos(angle) * speedPxPerSec;
        this.vy = Math.sin(angle) * speedPxPerSec;
        this.damage = damage;
        this.maxLifetimeSeconds = maxLifetimeSeconds;
        this.selfArmDistance = selfArmDistance;
        this.collisionRadius = collisionRadius;
        this.owner = owner;
    }

    @Override
    public void update(double deltaSeconds, GameMap map) {
        if (expired) {
            return;
        }
        ageSeconds += deltaSeconds;
        if (ageSeconds >= maxLifetimeSeconds) {
            expired = true;
            return;
        }

        stepMovement(deltaSeconds, map);

        if (!armedForOwner && owner != null) {
            double dist = Math.hypot(x - owner.getX(), y - owner.getY());
            if (dist > selfArmDistance) {
                armedForOwner = true;
            }
        }
    }

    /**
     * Movimiento continuo por sub-pasos (max 3 px por paso) con rebote elástico en muros.
     * Evita que proyectiles rápidos (como el Láser) atraviesen muros delgados de 6 px.
     */
    protected void stepMovement(double deltaSeconds, GameMap map) {
        double totalDx = vx * deltaSeconds;
        double totalDy = vy * deltaSeconds;
        double totalDist = Math.hypot(totalDx, totalDy);
        int subSteps = Math.max(1, (int) Math.ceil(totalDist / 3.0));
        double subDt = deltaSeconds / subSteps;

        for (int i = 0; i < subSteps; i++) {
            double nextX = x + vx * subDt;
            double nextY = y + vy * subDt;

            if (map.isWall(nextX, y)) {
                if (map.damageDestructibleAt(nextX, y, damage)) {
                    wallDestroyedThisTick = true;
                }
                vx = -vx;
                angle = Math.atan2(vy, vx);
            } else {
                x = nextX;
            }

            if (map.isWall(x, nextY)) {
                if (map.damageDestructibleAt(x, nextY, damage)) {
                    wallDestroyedThisTick = true;
                }
                vy = -vy;
                angle = Math.atan2(vy, vx);
            } else {
                y = nextY;
            }
        }
    }

    @Override
    public boolean collidesWith(Tank tank) {
        if (expired || tank == null || !tank.isAlive()) {
            return false;
        }
        if (tank == owner && !armedForOwner) {
            return false;
        }
        // Sin fuego amigo entre compañeros de un mismo equipo (teamId > 0)
        if (owner != null && tank != owner && owner.isAllyOf(tank)) {
            return false;
        }
        // Colisión precisa contra la silueta orientada completa del tanque (chasis + cañón)
        return tank.containsPoint(x, y, collisionRadius);
    }

    @Override
    public boolean isExpired() {
        return expired;
    }

    @Override
    public void markExpired() {
        this.expired = true;
    }

    @Override
    public int getDamage() {
        return damage;
    }

    @Override
    public double getX() {
        return x;
    }

    @Override
    public double getY() {
        return y;
    }

    @Override
    public Tank getOwner() {
        return owner;
    }

    @Override
    public boolean consumeWallDestroyedFlag() {
        boolean flag = wallDestroyedThisTick;
        wallDestroyedThisTick = false;
        return flag;
    }
}
