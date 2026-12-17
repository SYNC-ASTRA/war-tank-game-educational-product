package com.syncastra.patterns.strategy.ai;

import com.syncastra.core.GameWorld;
import com.syncastra.domain.Tank;
import com.syncastra.patterns.command.FireCommand;
import com.syncastra.patterns.command.MoveCommand;
import com.syncastra.patterns.command.RotateCommand;
import com.syncastra.patterns.command.TankCommand;
import com.syncastra.patterns.composite.DestructibleWallElement;
import com.syncastra.patterns.composite.GameMap;

import java.awt.Point;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Estrategia de IA <b>Patrulla A* (Fácil)</b>: busca el camino más corto al enemigo u objetivo
 * del modo, destruye cajas que bloqueen su paso y cambia de dirección al detectar muros.
 */
public class EasyBotStrategy implements TankAiStrategy {

    private final GridPathfinder pathfinder = new GridPathfinder();
    private List<Point> currentPath = Collections.emptyList();
    private double repathTimer = 0.0;
    private double shootCooldown = 0.0;
    private double progressCheckTimer = 0.0;
    private double anchorX = -1;
    private double anchorY = -1;
    private double escapeTimer = 0.0;
    private double escapeTurnDir = 1.0;

    @Override
    public String getStrategyName() {
        return "IA Patrulla A* (Fácil)";
    }

    @Override
    public List<TankCommand> decideCommands(Tank self, GameWorld world, double deltaSeconds) {
        List<TankCommand> commands = new ArrayList<>();
        if (!self.isAlive()) {
            return commands;
        }

        GameMap map = world.getMap();

        // Maniobra comprometida de escape si el bot quedó trabado contra una esquina o muro
        if (escapeTimer > 0.0) {
            escapeTimer -= deltaSeconds;
            commands.add(new MoveCommand(-1.0));
            commands.add(new RotateCommand(escapeTurnDir));
            return commands;
        }

        progressCheckTimer += deltaSeconds;
        if (anchorX < 0) {
            anchorX = self.getX();
            anchorY = self.getY();
        } else if (progressCheckTimer >= 0.45) {
            double distMoved = Math.hypot(self.getX() - anchorX, self.getY() - anchorY);
            anchorX = self.getX();
            anchorY = self.getY();
            progressCheckTimer = 0.0;
            if (distMoved < 5.0 && !currentPath.isEmpty()) {
                escapeTimer = 0.55;
                escapeTurnDir = chooseOpenTurnDirection(self, map);
                pathfinder.invalidateCache();
                repathTimer = 0.0;
                commands.add(new MoveCommand(-1.0));
                commands.add(new RotateCommand(escapeTurnDir));
                return commands;
            }
        }

        Tank target = findNearestEnemy(self, world.getTanks());
        Point modeGoal = world.getGameMode() != null ? world.getGameMode().getBotObjectiveFor(self, world) : null;
        Point goal = modeGoal != null ? modeGoal : (target != null ? new Point((int) target.getX(), (int) target.getY()) : null);
        if (goal == null) {
            return commands;
        }

        repathTimer -= deltaSeconds;
        shootCooldown = Math.max(0.0, shootCooldown - deltaSeconds);

        // Si hay una caja destructible justo delante bloqueando el paso, dispararle para abrir camino
        DestructibleWallElement crateAhead = map.findDestructibleWallInFront(self.getX(), self.getY(), self.getAngle(), 95.0);
        if (crateAhead != null && !"MINE".equals(self.getWeaponStrategy().getWeaponCode())) {
            double crateAngle = Math.atan2(crateAhead.getCenterY() - self.getY(), crateAhead.getCenterX() - self.getX());
            double diff = normalizeAngle(crateAngle - self.getAngle());
            if (Math.abs(diff) > 0.12) {
                commands.add(new RotateCommand(diff > 0 ? 1.0 : -1.0));
            } else if (shootCooldown <= 0.0 && isSafeToFire(self, map)) {
                commands.add(new FireCommand());
                shootCooldown = 0.45;
            }
            return commands;
        }

        // Recalcular el camino más corto A*
        if (repathTimer <= 0.0 || currentPath.isEmpty()) {
            currentPath = new ArrayList<>(pathfinder.findPath(map, self.getX(), self.getY(), goal.x, goal.y));
            repathTimer = 0.55;
        }

        while (!currentPath.isEmpty() && Math.hypot(currentPath.get(0).x - self.getX(), currentPath.get(0).y - self.getY()) < 26.0) {
            currentPath.remove(0);
        }

        boolean hasSight = target != null && map.hasLineOfSight(self.getX(), self.getY(), target.getX(), target.getY());
        double distToTarget = target != null ? Math.hypot(target.getX() - self.getX(), target.getY() - self.getY()) : Double.MAX_VALUE;

        if (hasSight && distToTarget < 320.0) {
            double aimAngle = Math.atan2(target.getY() - self.getY(), target.getX() - self.getX());
            double diff = normalizeAngle(aimAngle - self.getAngle());
            if (Math.abs(diff) > 0.12) {
                commands.add(new RotateCommand(diff > 0 ? 0.9 : -0.9));
            }
            if (distToTarget > 185.0 && Math.abs(diff) < 0.6) {
                commands.add(new MoveCommand(0.75));
            }
            if (Math.abs(diff) < 0.22 && shootCooldown <= 0.0 && isSafeToFire(self, map)) {
                commands.add(new FireCommand());
                shootCooldown = 0.50;
            }
        } else if (!currentPath.isEmpty()) {
            Point next = currentPath.get(0);
            steerTowardsWaypoint(self, next, map, commands, 0.85);
        }

        return commands;
    }

    static double chooseOpenTurnDirection(Tank self, GameMap map) {
        double leftSpace = measureRayDistance(self.getX(), self.getY(), self.getAngle() - 1.15, map, 120.0);
        double rightSpace = measureRayDistance(self.getX(), self.getY(), self.getAngle() + 1.15, map, 120.0);
        return leftSpace >= rightSpace ? -1.0 : 1.0;
    }

    static double measureRayDistance(double x, double y, double angle, GameMap map, double maxDist) {
        double cos = Math.cos(angle);
        double sin = Math.sin(angle);
        for (double d = 12.0; d <= maxDist; d += 12.0) {
            if (map.isStaticWall(x + cos * d, y + sin * d)) {
                return d;
            }
        }
        return maxDist;
    }

    static void steerTowardsWaypoint(Tank self, Point waypoint, GameMap map, List<TankCommand> commands, double speedFactor) {
        double desired = Math.atan2(waypoint.y - self.getY(), waypoint.x - self.getX());
        double diff = normalizeAngle(desired - self.getAngle());

        // Si hay un muro permanente justo delante del cañón, girar primero hacia el lado despejado
        double wallProbeDist = 42.0;
        boolean wallAhead = map.isStaticWall(
                self.getX() + Math.cos(self.getAngle()) * wallProbeDist,
                self.getY() + Math.sin(self.getAngle()) * wallProbeDist
        );

        if (wallAhead && Math.abs(diff) > 0.25) {
            commands.add(new RotateCommand(diff > 0 ? 1.0 : -1.0));
            commands.add(new MoveCommand(-0.35));
            return;
        }

        if (Math.abs(diff) > 0.10) {
            commands.add(new RotateCommand(diff > 0 ? 1.0 : -1.0));
        }
        if (Math.abs(diff) < 0.95) {
            commands.add(new MoveCommand(speedFactor));
        }
    }

    static boolean isSafeToFire(Tank self, GameMap map) {
        String code = self.getWeaponStrategy().getWeaponCode();
        if ("ROCKET".equals(code) || "HOMING_ROCKET".equals(code)) {
            for (double d = 24.0; d <= 68.0; d += 12.0) {
                if (map.isWall(self.getX() + Math.cos(self.getAngle()) * d,
                        self.getY() + Math.sin(self.getAngle()) * d)) {
                    return false;
                }
            }
        }
        return true;
    }

    static Tank findNearestEnemy(Tank self, List<Tank> tanks) {
        Tank nearest = null;
        double minDist = Double.MAX_VALUE;
        for (Tank other : tanks) {
            if (other == null || other == self || !other.isAlive()) {
                continue;
            }
            if (self.isAllyOf(other)) {
                continue;
            }
            double dist = Math.hypot(other.getX() - self.getX(), other.getY() - self.getY());
            if (dist < minDist) {
                minDist = dist;
                nearest = other;
            }
        }
        return nearest;
    }

    static double normalizeAngle(double angle) {
        while (angle > Math.PI) angle -= 2.0 * Math.PI;
        while (angle < -Math.PI) angle += 2.0 * Math.PI;
        return angle;
    }
}
