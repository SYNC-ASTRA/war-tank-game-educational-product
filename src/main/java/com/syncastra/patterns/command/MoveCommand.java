package com.syncastra.patterns.command;

import com.syncastra.domain.Tank;
import com.syncastra.patterns.composite.GameMap;
import com.syncastra.patterns.strategy.projectile.Projectile;

import java.util.List;

/**
 * Comando concreto para desplazar el tanque hacia adelante (+1) o hacia atrás (-1).
 */
public class MoveCommand implements TankCommand {

    private final double direction;

    public MoveCommand(double direction) {
        this.direction = direction;
    }

    @Override
    public void execute(Tank tank, double deltaSeconds, GameMap map, List<Tank> allTanks, List<Projectile> worldProjectiles) {
        tank.move(direction, deltaSeconds, map, allTanks);
    }
}
