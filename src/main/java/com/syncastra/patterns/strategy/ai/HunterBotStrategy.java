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

import java.util.ArrayList;
import java.util.List;

/**
 * Estrategia de IA <b>Cazador (Difícil)</b>: usa sensores laterales (whiskers) para sortear
 * pasillos del laberinto, prioriza power-ups cercanos o la zona de Rey de la Colina, y dispara con precisión.
 */
public class HunterBotStrategy implements TankAiStrategy {

    private double stuckTimer = 0.0;
    private double lastX = -1;
    private double lastY = -1;

    @Override
    public String getStrategyName() {
        return "IA Cazador (Difícil)";
    }

    @Override
    public List<TankCommand> decideCommands(Tank self, GameWorld world, double deltaSeconds) {
        List<TankCommand> commands = new ArrayList<>();
        if (!self.isAlive()) {
            return commands;
        }

        GameMap map = world.getMap();
        Tank enemy = EasyBotStrategy.findNearestEnemy(self, world.getTanks());

        // Detectar si quedó atascado contra una esquina
        if (lastX >= 0 && Math.hypot(self.getX() - lastX, self.getY() - lastY) < 0.8) {
            stuckTimer += deltaSeconds;
        } else {
            stuckTimer = 0.0;
        }
        lastX = self.getX();
        lastY = self.getY();

        if (stuckTimer > 0.55) {
            commands.add(new MoveCommand(-1.0));
            commands.add(new RotateCommand(1.0));
            if (stuckTimer > 1.0) {
                stuckTimer = 0.0;
            }
            return commands;
        }

        // Elegir punto objetivo: power-up muy cercano > zona de captura > enemigo
        double goalX = self.getX();
        double goalY = self.getY();
        boolean hasGoal = false;

        PickupItem nearbyPickup = findClosePickup(self, world.getPickups(), 210.0);
        ControlZoneElement zone = world.getControlZone();

        if (nearbyPickup != null && "DEFAULT".equals(self.getWeaponStrategy().getWeaponCode())) {
            goalX = nearbyPickup.getX();
            goalY = nearbyPickup.getY();
            hasGoal = true;
        } else if (zone != null && !zone.containsPoint(self.getX(), self.getY())) {
            goalX = zone.getCenterX();
            goalY = zone.getCenterY();
            hasGoal = true;
        } else if (enemy != null) {
            goalX = enemy.getX();
            goalY = enemy.getY();
            hasGoal = true;
        }

        // Sensores tipo "bigotes" (frontal, izquierda y derecha) para esquivar paredes inteligentemente
        double sensorLen = 58.0;
        boolean wallFront = map.isWall(
                self.getX() + Math.cos(self.getAngle()) * sensorLen,
                self.getY() + Math.sin(self.getAngle()) * sensorLen
        );
        boolean wallLeft = map.isWall(
                self.getX() + Math.cos(self.getAngle() - 0.65) * sensorLen,
                self.getY() + Math.sin(self.getAngle() - 0.65) * sensorLen
        );
        boolean wallRight = map.isWall(
                self.getX() + Math.cos(self.getAngle() + 0.65) * sensorLen,
                self.getY() + Math.sin(self.getAngle() + 0.65) * sensorLen
        );

        if (wallFront) {
            double steer = (!wallLeft && wallRight) ? -1.0 : 1.0;
            commands.add(new RotateCommand(steer));
            commands.add(new MoveCommand(0.35));
        } else if (hasGoal) {
            double desiredAngle = Math.atan2(goalY - self.getY(), goalX - self.getX());
            double diff = EasyBotStrategy.normalizeAngle(desiredAngle - self.getAngle());
            if (Math.abs(diff) > 0.08) {
                commands.add(new RotateCommand(diff > 0 ? 1.0 : -1.0));
            }
            double distToGoal = Math.hypot(goalX - self.getX(), goalY - self.getY());
            if (distToGoal > 110.0) {
                commands.add(new MoveCommand(1.0));
            }
        }

        // Disparo oportunista si tiene línea de visión con el enemigo
        if (enemy != null) {
            double aimAngle = Math.atan2(enemy.getY() - self.getY(), enemy.getX() - self.getX());
            double aimDiff = Math.abs(EasyBotStrategy.normalizeAngle(aimAngle - self.getAngle()));
            if (aimDiff < 0.24 && map.hasLineOfSight(self.getX(), self.getY(), enemy.getX(), enemy.getY())) {
                commands.add(new FireCommand());
            }
        }

        return commands;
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
