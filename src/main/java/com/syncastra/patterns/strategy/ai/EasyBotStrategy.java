package com.syncastra.patterns.strategy.ai;

import com.syncastra.core.GameWorld;
import com.syncastra.domain.Tank;
import com.syncastra.patterns.command.FireCommand;
import com.syncastra.patterns.command.MoveCommand;
import com.syncastra.patterns.command.RotateCommand;
import com.syncastra.patterns.command.TankCommand;
import com.syncastra.patterns.composite.GameMap;

import java.util.ArrayList;
import java.util.List;

/**
 * Estrategia de IA <b>Fácil (Patrulla)</b>: navega esquivando muros frontales y dispara cuando
 * tiene línea de visión directa hacia un enemigo.
 */
public class EasyBotStrategy implements TankAiStrategy {

    private double avoidDirection = 1.0;
    private double turnTimer = 0.0;

    @Override
    public String getStrategyName() {
        return "IA Patrulla (Fácil)";
    }

    @Override
    public List<TankCommand> decideCommands(Tank self, GameWorld world, double deltaSeconds) {
        List<TankCommand> commands = new ArrayList<>();
        if (!self.isAlive()) {
            return commands;
        }

        GameMap map = world.getMap();
        Tank target = findNearestEnemy(self, world.getTanks());

        // Sensor frontal para evitar chocar contra muros
        double probeDist = 52.0;
        double frontX = self.getX() + Math.cos(self.getAngle()) * probeDist;
        double frontY = self.getY() + Math.sin(self.getAngle()) * probeDist;

        if (map.isWall(frontX, frontY)) {
            turnTimer += deltaSeconds;
            if (turnTimer > 1.2) {
                avoidDirection = -avoidDirection;
                turnTimer = 0.0;
            }
            commands.add(new RotateCommand(avoidDirection));
            commands.add(new MoveCommand(-0.4));
            return commands;
        }

        turnTimer = 0.0;

        if (target != null) {
            double desiredAngle = Math.atan2(target.getY() - self.getY(), target.getX() - self.getX());
            double angleDiff = normalizeAngle(desiredAngle - self.getAngle());

            if (Math.abs(angleDiff) > 0.14) {
                commands.add(new RotateCommand(angleDiff > 0 ? 1.0 : -1.0));
            }

            double dist = Math.hypot(target.getX() - self.getX(), target.getY() - self.getY());
            if (dist > 180.0) {
                commands.add(new MoveCommand(0.85));
            }

            if (Math.abs(angleDiff) < 0.22 && map.hasLineOfSight(self.getX(), self.getY(), target.getX(), target.getY())) {
                commands.add(new FireCommand());
            }
        } else {
            commands.add(new MoveCommand(0.7));
        }

        return commands;
    }

    static Tank findNearestEnemy(Tank self, List<Tank> tanks) {
        Tank nearest = null;
        double minDist = Double.MAX_VALUE;
        for (Tank other : tanks) {
            if (other != self && other.isAlive() && other.getPlayerId() != self.getPlayerId()) {
                // En Supervivencia los bots comparten equipo (isBot == true)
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
