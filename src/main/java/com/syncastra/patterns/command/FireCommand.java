package com.syncastra.patterns.command;

import com.syncastra.domain.Tank;
import com.syncastra.patterns.composite.GameMap;
import com.syncastra.patterns.strategy.projectile.Projectile;

import java.util.List;

/**
 * Comando concreto para disparar el arma equipada del tanque.
 */
public class FireCommand implements TankCommand {

    @Override
    public void execute(Tank tank, double deltaSeconds, GameMap map, List<Tank> allTanks, List<Projectile> worldProjectiles) {
        List<Projectile> fired = tank.fire(map);
        if (!fired.isEmpty() && worldProjectiles != null) {
            worldProjectiles.addAll(fired);
        }
    }
}
