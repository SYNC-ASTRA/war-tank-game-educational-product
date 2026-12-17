package com.syncastra.patterns.strategy.ai;

import com.syncastra.core.GameWorld;
import com.syncastra.domain.PickupItem;
import com.syncastra.domain.Tank;
import com.syncastra.patterns.command.FireCommand;
import com.syncastra.patterns.command.MoveCommand;
import com.syncastra.patterns.command.RotateCommand;
import com.syncastra.patterns.command.TankCommand;
import com.syncastra.patterns.composite.ControlZoneElement;
import com.syncastra.patterns.composite.DestructibleWallElement;
import com.syncastra.patterns.composite.GameMap;
import com.syncastra.patterns.strategy.projectile.GuidedRocket;
import com.syncastra.patterns.strategy.projectile.Projectile;
import com.syncastra.patterns.strategy.projectile.ProximityMine;

import java.awt.Point;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Estrategia de IA <b>Cazador Avanzado (Difícil)</b>:
 * <ul>
 *   <li>Calcula el camino más corto con <b>A*</b> considerando atajos a través de cajas destructibles.</li>
 *   <li>Detecta cajas delante suyo y les dispara activamente para abrir camino.</li>
 *   <li>Detecta muros frontales, cambia de dirección de inmediato y recalcula ruta al adversario.</li>
 *   <li>Esquiva proyectiles enemigos y minas visibles, busca power-ups y colabora en objetivos de equipo (CTF/KotH).</li>
 * </ul>
 */
public class HunterBotStrategy implements TankAiStrategy {

    private final GridPathfinder pathfinder = new GridPathfinder();
    private List<Point> currentPath = Collections.emptyList();
    private double repathTimer = 0.0;
    private double progressCheckTimer = 0.0;
    private double anchorX = -1;
    private double anchorY = -1;
    private double escapeTimer = 0.0;
    private double escapeTurnDir = 1.0;

    @Override
    public String getStrategyName() {
        return "IA Cazador Táctico A* (Difícil)";
    }

    @Override
    public List<TankCommand> decideCommands(Tank self, GameWorld world, double deltaSeconds) {
        List<TankCommand> commands = new ArrayList<>();
        if (!self.isAlive()) {
            return commands;
        }

        GameMap map = world.getMap();
        Tank enemy = EasyBotStrategy.findNearestEnemy(self, world.getTanks());

        // 1. Guiar cohete teledirigido manual si tiene uno activo en vuelo
        GuidedRocket activeRocket = findOwnActiveRocket(self);
        if (activeRocket != null && enemy != null) {
            double rocketToEnemy = Math.atan2(enemy.getY() - activeRocket.getY(), enemy.getX() - activeRocket.getX());
            double diff = EasyBotStrategy.normalizeAngle(rocketToEnemy - self.getAngle());
            commands.add(new RotateCommand(diff >= 0 ? 1.0 : -1.0));
            return commands;
        }

        // 2. Evasión táctica de balas enemigas y minas visibles
        Projectile threat = findNearestThreat(self, world.getProjectiles());
        if (threat != null) {
            double awayAngle = Math.atan2(self.getY() - threat.getY(), self.getX() - threat.getX());
            double evadeAngle = awayAngle + (Math.PI / 3.0);
            double diff = EasyBotStrategy.normalizeAngle(evadeAngle - self.getAngle());
            if (Math.abs(diff) > 0.14) {
                commands.add(new RotateCommand(diff > 0 ? 1.0 : -1.0));
            }
            commands.add(new MoveCommand(Math.abs(diff) < 1.2 ? 1.0 : -1.0));
            return commands;
        }

        // 3. Si una caja destructible bloquea su paso inmediato, apuntar y destruirla
        DestructibleWallElement crateAhead = map.findDestructibleWallInFront(self.getX(), self.getY(), self.getAngle(), 110.0);
        if (crateAhead != null && !"MINE".equals(self.getWeaponStrategy().getWeaponCode())) {
            double crateAngle = Math.atan2(crateAhead.getCenterY() - self.getY(), crateAhead.getCenterX() - self.getX());
            double diff = EasyBotStrategy.normalizeAngle(crateAngle - self.getAngle());
            if (Math.abs(diff) > 0.10) {
                commands.add(new RotateCommand(diff > 0 ? 1.0 : -1.0));
            } else if (EasyBotStrategy.isSafeToFire(self, map)) {
                commands.add(new FireCommand());
            }
            return commands;
        }

        // 4. Maniobra comprometida de escape si el bot no avanzó (evita quedarse pegado a esquinas)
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
        } else if (progressCheckTimer >= 0.40) {
            double distMoved = Math.hypot(self.getX() - anchorX, self.getY() - anchorY);
            anchorX = self.getX();
            anchorY = self.getY();
            progressCheckTimer = 0.0;
            boolean wantsToMove = !currentPath.isEmpty();
            if (distMoved < 5.0 && wantsToMove) {
                pathfinder.invalidateCache();
                repathTimer = 0.0;
                escapeTimer = 0.60;
                escapeTurnDir = EasyBotStrategy.chooseOpenTurnDirection(self, map);
                commands.add(new MoveCommand(-1.0));
                commands.add(new RotateCommand(escapeTurnDir));
                return commands;
            }
        }

        // 5. Seleccionar objetivo prioritario y calcular el camino más corto A*
        Point goal = chooseTacticalGoal(self, enemy, world);
        repathTimer -= deltaSeconds;
        if (goal != null && (repathTimer <= 0.0 || currentPath.isEmpty())) {
            currentPath = new ArrayList<>(pathfinder.findPath(map, self.getX(), self.getY(), goal.x, goal.y));
            repathTimer = 0.25;
        }

        // Suavizado de ruta (saltar waypoints con línea de visión completamente libre)
        while (currentPath.size() > 1 && map.hasLineOfSight(self.getX(), self.getY(), currentPath.get(1).x, currentPath.get(1).y)) {
            currentPath.remove(0);
        }
        while (!currentPath.isEmpty() && Math.hypot(currentPath.get(0).x - self.getX(), currentPath.get(0).y - self.getY()) < 24.0) {
            currentPath.remove(0);
        }

        boolean hasSightToEnemy = enemy != null && map.hasLineOfSight(self.getX(), self.getY(), enemy.getX(), enemy.getY());
        double distToEnemy = enemy != null ? Math.hypot(enemy.getX() - self.getX(), enemy.getY() - self.getY()) : Double.MAX_VALUE;

        // 6. Combate directo con visión clara o persecución por el camino más corto A*
        if (hasSightToEnemy && distToEnemy < 430.0) {
            double aimAngle = Math.atan2(enemy.getY() - self.getY(), enemy.getX() - self.getX());
            double aimDiff = EasyBotStrategy.normalizeAngle(aimAngle - self.getAngle());

            if (Math.abs(aimDiff) > 0.06) {
                commands.add(new RotateCommand(aimDiff > 0 ? 1.0 : -1.0));
            }

            double idealRange = "SHOTGUN".equals(self.getWeaponStrategy().getWeaponCode()) ? 115.0 : 210.0;
            if (distToEnemy > idealRange + 30.0 && Math.abs(aimDiff) < 0.7) {
                commands.add(new MoveCommand(1.0));
            } else if (distToEnemy < idealRange - 45.0) {
                commands.add(new MoveCommand(-0.85));
            }

            String weaponCode = self.getWeaponStrategy().getWeaponCode();
            if ("MINE".equals(weaponCode)) {
                if (distToEnemy < 200.0) {
                    commands.add(new FireCommand());
                    commands.add(new MoveCommand(1.0));
                }
            } else if (Math.abs(aimDiff) < 0.16 && EasyBotStrategy.isSafeToFire(self, map)) {
                commands.add(new FireCommand());
            }
        } else if (!currentPath.isEmpty()) {
            Point waypoint = currentPath.get(0);
            EasyBotStrategy.steerTowardsWaypoint(self, waypoint, map, commands, 1.0);

            // Si tiene Cohete Perseguidor y el enemigo está cerca aunque tras esquina, disparar con ángulo despejado
            if ("HOMING_ROCKET".equals(self.getWeaponStrategy().getWeaponCode())
                    && distToEnemy < 480.0
                    && EasyBotStrategy.isSafeToFire(self, map)) {
                commands.add(new FireCommand());
            }
        }

        return commands;
    }

    private Point chooseTacticalGoal(Tank self, Tank enemy, GameWorld world) {
        // Prioridad 1: Objetivo específico del modo (ej. Bandera en CTF)
        if (world.getGameMode() != null) {
            Point modeObjective = world.getGameMode().getBotObjectiveFor(self, world);
            if (modeObjective != null) {
                return modeObjective;
            }
        }

        // Prioridad 2: Power-up cercano si lleva arma básica o poca vida
        boolean needsUpgrade = "DEFAULT".equals(self.getWeaponStrategy().getWeaponCode())
                || self.getBaseState().getCurrentHealth() < 75;
        if (needsUpgrade) {
            PickupItem bestPickup = findClosePickup(self, world.getPickups(), 300.0);
            if (bestPickup != null) {
                return new Point((int) bestPickup.getX(), (int) bestPickup.getY());
            }
        }

        // Prioridad 3: Zona de captura en Rey de la Colina
        ControlZoneElement zone = world.getControlZone();
        if (zone != null && !zone.containsPoint(self.getX(), self.getY())) {
            return new Point((int) zone.getCenterX(), (int) zone.getCenterY());
        }

        // Prioridad 4: Adversario más cercano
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
                if (mine.isVisible() && dist < 76.0 && dist < bestDist) {
                    bestDist = dist;
                    nearest = p;
                }
            } else if (p.getOwner() != null && !self.isAllyOf(p.getOwner()) && dist < 105.0 && dist < bestDist) {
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
