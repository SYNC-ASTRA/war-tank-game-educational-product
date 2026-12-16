package com.syncastra.patterns.strategy.weapon;

import com.syncastra.assets.AssetManager;
import com.syncastra.domain.Tank;
import com.syncastra.patterns.composite.GameMap;
import com.syncastra.patterns.strategy.projectile.LaserBeamBullet;
import com.syncastra.patterns.strategy.projectile.Projectile;

import java.awt.Color;
import java.awt.geom.Point2D;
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
    protected List<Projectile> createProjectiles(Tank owner, GameMap map) {
        Point2D.Double muzzle = computeSafeMuzzlePoint(owner, owner.getAngle(), 30.0, map);
        return List.of(new LaserBeamBullet(muzzle.x, muzzle.y, owner.getAngle(), owner));
    }

    @Override
    protected BufferedImage getCurrentSprite(Color cannonColor, boolean hasActiveProjectiles) {
        return getStaticTintedSprite(AssetManager.CANNON_LASER, cannonColor);
    }

    @Override
    protected double getPivotOffsetRatio() {
        return AssetManager.getCannonPivotOffsetRatio(AssetManager.CANNON_LASER);
    }

    @Override
    public double getBarrelTipOffset() {
        return 38.5;
    }

    @Override
    public double getBarrelHalfWidth() {
        return 6.0;
    }
}
