package com.syncastra.patterns.strategy.weapon;

import com.syncastra.assets.AssetManager;
import com.syncastra.domain.Tank;
import com.syncastra.patterns.composite.GameMap;
import com.syncastra.patterns.strategy.projectile.Projectile;
import com.syncastra.patterns.strategy.projectile.StandardBullet;

import java.awt.Color;
import java.awt.geom.Point2D;
import java.awt.image.BufferedImage;
import java.util.List;

/**
 * Estrategia de arma estándar: dispara proyectiles equilibrados que rebotan en las paredes.
 */
public class DefaultCannon extends AbstractWeapon {

    public DefaultCannon() {
        super("DEFAULT", "Cañón Estándar", 0.45, 5);
    }

    @Override
    protected List<Projectile> createProjectiles(Tank owner, GameMap map) {
        Point2D.Double muzzle = computeSafeMuzzlePoint(owner, owner.getAngle(), 28.0, map);
        return List.of(new StandardBullet(muzzle.x, muzzle.y, owner.getAngle(), owner));
    }

    @Override
    protected BufferedImage getCurrentSprite(Color cannonColor, boolean hasActiveProjectiles) {
        return getStaticTintedSprite(AssetManager.CANNON_DEFAULT, cannonColor);
    }

    @Override
    protected double getPivotOffsetRatio() {
        return AssetManager.getCannonPivotOffsetRatio(AssetManager.CANNON_DEFAULT);
    }

    @Override
    public double getBarrelTipOffset() {
        return 33.5;
    }

    @Override
    public double getBarrelHalfWidth() {
        return 4.0;
    }
}
