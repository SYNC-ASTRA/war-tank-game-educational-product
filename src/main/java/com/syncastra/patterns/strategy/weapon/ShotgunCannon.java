package com.syncastra.patterns.strategy.weapon;

import com.syncastra.assets.AssetManager;
import com.syncastra.domain.Tank;
import com.syncastra.patterns.strategy.projectile.Projectile;
import com.syncastra.patterns.strategy.projectile.ShotgunPellet;

import java.awt.Color;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;

/**
 * Estrategia Escopeta: dispara un abanico de 7 perdigones de corto alcance pero alto daño cercano.
 */
public class ShotgunCannon extends AbstractWeapon {

    public ShotgunCannon() {
        super("SHOTGUN", "Cañón Escopeta", 0.65, 14);
    }

    @Override
    protected List<Projectile> createProjectiles(Tank owner) {
        List<Projectile> pellets = new ArrayList<>(7);
        double muzzleOffset = 28.0;
        for (int i = -3; i <= 3; i++) {
            double spreadAngle = owner.getAngle() + (i * 0.13);
            double bx = owner.getX() + Math.cos(spreadAngle) * muzzleOffset;
            double by = owner.getY() + Math.sin(spreadAngle) * muzzleOffset;
            pellets.add(new ShotgunPellet(bx, by, spreadAngle, owner));
        }
        return pellets;
    }

    @Override
    protected BufferedImage getCurrentSprite(Color cannonColor, boolean hasActiveProjectiles) {
        return getStaticTintedSprite(AssetManager.CANNON_SHOTGUN, cannonColor);
    }
}
