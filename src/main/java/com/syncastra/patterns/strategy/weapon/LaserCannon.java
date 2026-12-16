package com.syncastra.patterns.strategy.weapon;

import com.syncastra.assets.AssetManager;
import com.syncastra.domain.Tank;
import com.syncastra.patterns.strategy.projectile.LaserBeamBullet;
import com.syncastra.patterns.strategy.projectile.Projectile;

import java.awt.Color;
import java.awt.image.BufferedImage;
import java.util.List;

/**
 * Estrategia Cañón Láser: dispara haces de energía de alta velocidad con cadencia rápida.
 */
public class LaserCannon extends AbstractWeapon {

    public LaserCannon() {
        super("LASER", "Cañón Láser", 0.14, 12);
    }

    @Override
    protected List<Projectile> createProjectiles(Tank owner) {
        double muzzleOffset = 30.0;
        double bx = owner.getX() + Math.cos(owner.getAngle()) * muzzleOffset;
        double by = owner.getY() + Math.sin(owner.getAngle()) * muzzleOffset;
        return List.of(new LaserBeamBullet(bx, by, owner.getAngle(), owner));
    }

    @Override
    protected BufferedImage getCurrentSprite(Color cannonColor, boolean hasActiveProjectiles) {
        return getStaticTintedSprite(AssetManager.CANNON_LASER, cannonColor);
    }
}
