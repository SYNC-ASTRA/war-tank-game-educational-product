package com.syncastra.patterns.command;

import com.syncastra.domain.Tank;
import com.syncastra.patterns.composite.GameMap;
import com.syncastra.patterns.strategy.projectile.Projectile;

import java.util.List;

/**
 * Comando concreto para rotar el tanque (y guiar proyectiles teledirigidos) a izquierda (-1) o derecha (+1).
 */
public class RotateCommand implements TankCommand {

    private final double direction;

    public RotateCommand(double direction) {
        this.direction = direction;
    }

    @Override
    public void execute(Tank tank, double deltaSeconds, GameMap map, List<Tank> allTanks, List<Projectile> worldProjectiles) {
        tank.rotate(direction, deltaSeconds, map, allTanks);
    }
}
