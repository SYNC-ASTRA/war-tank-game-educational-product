package com.syncastra.patterns.strategy.ai;

import com.syncastra.core.GameWorld;
import com.syncastra.domain.Tank;
import com.syncastra.patterns.command.FireCommand;
import com.syncastra.patterns.command.MoveCommand;
import com.syncastra.patterns.command.RotateCommand;
import com.syncastra.patterns.command.TankCommand;
import com.syncastra.patterns.composite.GameMap;

import java.awt.Point;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Estrategia de IA <b>Patrulla (Fácil)</b> mejorada con navegación <b>A*</b> ({@link GridPathfinder}).
 *
 * <p>Navega el laberinto rodeando paredes sin atascarse, mantiene una velocidad moderada y
 * dispara con cadencia amigable cuando tiene línea de visión directa hacia el jugador.
 */
public class EasyBotStrategy implements TankAiStrategy {

    private final GridPathfinder pathfinder = new GridPathfinder();
    private List<Point> currentPath = Collections.emptyList();
    private double repathTimer = 0.0;
    private double shootCooldown = 0.0;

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
        Tank target = findNearestEnemy(self, world.getTanks());
        if (target == null) {
            return commands;
        }

        repathTimer -= deltaSeconds;
        shootCooldown = Math.max(0.0, shootCooldown - deltaSeconds);

        // Recalcular ruta A* cada 0.65 segundos
        if (repathTimer <= 0.0 || currentPath.isEmpty()) {
            currentPath = new ArrayList<>(pathfinder.findPath(map, self.getX(), self.getY(), target.getX(), target.getY()));
            repathTimer = 0.65;
        }

        // Descartar waypoints ya alcanzados
        while (!currentPath.isEmpty() && Math.hypot(currentPath.get(0).x - self.getX(), currentPath.get(0).y - self.getY()) < 26.0) {
            currentPath.remove(0);
        }

        boolean hasSight = map.hasLineOfSight(self.getX(), self.getY(), target.getX(), target.getY());
        double distToTarget = Math.hypot(target.getX() - self.getX(), target.getY() - self.getY());

        if (hasSight && distToTarget < 320.0) {
            // Modo combate directo: apuntar al jugador y disparar con una pequeña pausa amistosa
            double aimAngle = Math.atan2(target.getY() - self.getY(), target.getX() - self.getX());
            double diff = normalizeAngle(aimAngle - self.getAngle());
            if (Math.abs(diff) > 0.12) {
                commands.add(new RotateCommand(diff > 0 ? 0.85 : -0.85));
            }
            if (distToTarget > 190.0 && Math.abs(diff) < 0.6) {
                commands.add(new MoveCommand(0.7));
            }
            if (Math.abs(diff) < 0.22 && shootCooldown <= 0.0 && isSafeToFire(self, map)) {
                commands.add(new FireCommand());
                shootCooldown = 0.55;
            }
        } else if (!currentPath.isEmpty()) {
            // Navegar siguiendo el siguiente waypoint de A*
            Point next = currentPath.get(0);
            double desired = Math.atan2(next.y - self.getY(), next.x - self.getX());
            double diff = normalizeAngle(desired - self.getAngle());
            if (Math.abs(diff) > 0.15) {
                commands.add(new RotateCommand(diff > 0 ? 1.0 : -1.0));
            }
            if (Math.abs(diff) < 0.85) {
                commands.add(new MoveCommand(0.8));
            }
        }

        return commands;
    }

    static boolean isSafeToFire(Tank self, GameMap map) {
        if ("ROCKET".equals(self.getWeaponStrategy().getWeaponCode())) {
            // No disparar cohete si hay un muro pegado delante (evita suicidio del bot)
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
            if (other != self && other.isAlive() && other.getPlayerId() != self.getPlayerId()) {
                if (self.isBot() && other.isBot()) {
                    continue;
                }
                double dist = Math.hypot(other.getX() - self.getX(), other.getY() - self.getY());
                if (dist < minDist) {
                    minDist = dist;
                    nearest = other;
                }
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
