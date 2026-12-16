package com.syncastra.patterns.strategy.ai;

import com.syncastra.core.GameWorld;
import com.syncastra.domain.PickupItem;
import com.syncastra.domain.Tank;
import com.syncastra.patterns.command.FireCommand;
import com.syncastra.patterns.command.MoveCommand;
import com.syncastra.patterns.command.RotateCommand;
import com.syncastra.patterns.command.TankCommand;
import com.syncastra.patterns.composite.ControlZoneElement;
import com.syncastra.patterns.composite.GameMap;
import com.syncastra.patterns.strategy.projectile.GuidedRocket;
import com.syncastra.patterns.strategy.projectile.Projectile;
import com.syncastra.patterns.strategy.projectile.ProximityMine;

import java.awt.Point;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Estrategia de IA <b>Cazador (Difícil)</b> con navegación <b>A*</b>, evasión de proyectiles/minas,
 * búsqueda táctica de power-ups, guiado activo de cohetes y control de objetivos.
 */
public class HunterBotStrategy implements TankAiStrategy {

    private final GridPathfinder pathfinder = new GridPathfinder();
    private List<Point> currentPath = Collections.emptyList();
    private double repathTimer = 0.0;
    private double stuckTimer = 0.0;
    private double lastX = -1;
    private double lastY = -1;

    @Override
    public String getStrategyName() {
        return "IA Cazador A* (Difícil)";
    }

    @Override
    public List<TankCommand> decideCommands(Tank self, GameWorld world, double deltaSeconds) {
        List<TankCommand> commands = new ArrayList<>();
        if (!self.isAlive()) {
            return commands;
        }

        GameMap map = world.getMap();
        Tank enemy = EasyBotStrategy.findNearestEnemy(self, world.getTanks());

        // 1. Si el bot tiene un cohete teledirigido en vuelo, guiarlo hacia el enemigo
        GuidedRocket activeRocket = findOwnActiveRocket(self);
        if (activeRocket != null && enemy != null) {
            double rocketToEnemy = Math.atan2(enemy.getY() - activeRocket.getY(), enemy.getX() - activeRocket.getX());
            double rocketHeading = Math.atan2(enemy.getY() - self.getY(), enemy.getX() - self.getX());
            double diff = EasyBotStrategy.normalizeAngle(rocketToEnemy - rocketHeading);
            commands.add(new RotateCommand(diff >= 0 ? 1.0 : -1.0));
            return commands;
        }

        // 2. Evasión prioritaria de proyectiles cercanos y minas armadas
        Projectile threat = findNearestThreat(self, world.getProjectiles());
        if (threat != null) {
            double awayAngle = Math.atan2(self.getY() - threat.getY(), self.getX() - threat.getX());
            double evadeAngle = awayAngle + (Math.PI / 3.0);
            double diff = EasyBotStrategy.normalizeAngle(evadeAngle - self.getAngle());
            if (Math.abs(diff) > 0.15) {
                commands.add(new RotateCommand(diff > 0 ? 1.0 : -1.0));
            }
            commands.add(new MoveCommand(Math.abs(diff) < 1.2 ? 1.0 : -1.0));
            return commands;
        }

        // 3. Recuperación rápida si quedó rozando un bloque o esquina
        if (lastX >= 0 && Math.hypot(self.getX() - lastX, self.getY() - lastY) < 0.5) {
            stuckTimer += deltaSeconds;
        } else {
            stuckTimer = 0.0;
        }
        lastX = self.getX();
        lastY = self.getY();

        if (stuckTimer > 0.45) {
            pathfinder.invalidateCache();
            commands.add(new MoveCommand(-1.0));
            commands.add(new RotateCommand(1.0));
            if (stuckTimer > 0.8) {
                stuckTimer = 0.0;
            }
            return commands;
        }

        // 4. Selección táctica de objetivo: Power-up valioso cercano > Zona Rey de la Colina > Enemigo
        Point goal = chooseTacticalGoal(self, enemy, world);
        repathTimer -= deltaSeconds;
        if (goal != null && (repathTimer <= 0.0 || currentPath.isEmpty())) {
            currentPath = new ArrayList<>(pathfinder.findPath(map, self.getX(), self.getY(), goal.x, goal.y));
            repathTimer = 0.28;
        }

        // Saltar waypoints visibles directamente (suavizado de ruta)
        while (currentPath.size() > 1 && map.hasLineOfSight(self.getX(), self.getY(), currentPath.get(1).x, currentPath.get(1).y)) {
            currentPath.remove(0);
        }
        while (!currentPath.isEmpty() && Math.hypot(currentPath.get(0).x - self.getX(), currentPath.get(0).y - self.getY()) < 24.0) {
            currentPath.remove(0);
        }

        boolean hasSightToEnemy = enemy != null && map.hasLineOfSight(self.getX(), self.getY(), enemy.getX(), enemy.getY());
        double distToEnemy = enemy != null ? Math.hypot(enemy.getX() - self.getX(), enemy.getY() - self.getY()) : Double.MAX_VALUE;

        // 5. Combate táctico o persecución por A*
        if (hasSightToEnemy && distToEnemy < 430.0) {
            double aimAngle = Math.atan2(enemy.getY() - self.getY(), enemy.getX() - self.getX());
            double aimDiff = EasyBotStrategy.normalizeAngle(aimAngle - self.getAngle());

            if (Math.abs(aimDiff) > 0.07) {
                commands.add(new RotateCommand(aimDiff > 0 ? 1.0 : -1.0));
            }

            // Mantener distancia óptima según el arma (Escopeta se acerca, Láser/Estándar mantienen rango)
            double idealRange = "SHOTGUN".equals(self.getWeaponStrategy().getWeaponCode()) ? 110.0 : 210.0;
            if (distToEnemy > idealRange + 30.0 && Math.abs(aimDiff) < 0.7) {
                commands.add(new MoveCommand(1.0));
            } else if (distToEnemy < idealRange - 45.0) {
                commands.add(new MoveCommand(-0.85));
            }

            if ("MINE".equals(self.getWeaponStrategy().getWeaponCode())) {
                if (distToEnemy < 200.0) {
                    commands.add(new FireCommand());
                    commands.add(new MoveCommand(1.0));
                }
            } else if (Math.abs(aimDiff) < 0.16 && EasyBotStrategy.isSafeToFire(self, map)) {
                commands.add(new FireCommand());
            }
        } else if (!currentPath.isEmpty()) {
            Point waypoint = currentPath.get(0);
            double desiredAngle = Math.atan2(waypoint.y - self.getY(), waypoint.x - self.getX());
            double diff = EasyBotStrategy.normalizeAngle(desiredAngle - self.getAngle());

            if (Math.abs(diff) > 0.10) {
                commands.add(new RotateCommand(diff > 0 ? 1.0 : -1.0));
            }
            if (Math.abs(diff) < 0.95) {
                commands.add(new MoveCommand(1.0));
            }
        }

        return commands;
    }

    private Point chooseTacticalGoal(Tank self, Tank enemy, GameWorld world) {
        boolean needsUpgrade = "DEFAULT".equals(self.getWeaponStrategy().getWeaponCode())
                || self.getBaseState().getCurrentHealth() < 70;
        if (needsUpgrade) {
            PickupItem bestPickup = findClosePickup(self, world.getPickups(), 320.0);
            if (bestPickup != null) {
                return new Point((int) bestPickup.getX(), (int) bestPickup.getY());
            }
        }

        ControlZoneElement zone = world.getControlZone();
        if (zone != null && !zone.containsPoint(self.getX(), self.getY())) {
            return new Point((int) zone.getCenterX(), (int) zone.getCenterY());
        }

        if (enemy != null) {
            return new Point((int) enemy.getX(), (int) enemy.getY());
        }
        return null;
    }

    private GuidedRocket findOwnActiveRocket(Tank self) {
        for (Projectile p : self.getActiveProjectiles()) {
            if (!p.isExpired() && p instanceof GuidedRocket rocket) {
                return rocket;
            }
        }
        return null;
    }

    private Projectile findNearestThreat(Tank self, List<Projectile> projectiles) {
        Projectile nearest = null;
        double bestDist = Double.MAX_VALUE;
        for (Projectile p : projectiles) {
            if (p.isExpired()) {
                continue;
            }
            double dist = Math.hypot(p.getX() - self.getX(), p.getY() - self.getY());
            if (p instanceof ProximityMine mine) {
                // Juego justo: el bot solo esquiva minas mientras sean visibles (< 5 segundos)
                if (mine.isVisible() && dist < 76.0 && dist < bestDist) {
                    bestDist = dist;
                    nearest = p;
                }
            } else if (p.getOwner() != self && dist < 105.0 && dist < bestDist) {
                bestDist = dist;
                nearest = p;
            }
        }
        return nearest;
    }

    private PickupItem findClosePickup(Tank self, List<PickupItem> pickups, double maxRange) {
        PickupItem best = null;
        double minDist = maxRange;
        for (PickupItem item : pickups) {
            if (!item.isCollected()) {
                double d = Math.hypot(item.getX() - self.getX(), item.getY() - self.getY());
                if (d < minDist) {
                    minDist = d;
                    best = item;
                }
            }
        }
        return best;
    }
}
