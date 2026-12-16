package com.syncastra.patterns.strategy.weapon;

import com.syncastra.assets.AssetManager;
import com.syncastra.domain.Tank;
import com.syncastra.patterns.composite.GameMap;
import com.syncastra.patterns.strategy.projectile.Projectile;
import com.syncastra.patterns.strategy.projectile.ShotgunPellet;

import java.awt.Color;
import java.awt.geom.Point2D;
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
    protected List<Projectile> createProjectiles(Tank owner, GameMap map) {
        List<Projectile> pellets = new ArrayList<>(7);
        for (int i = -3; i <= 3; i++) {
            double spreadAngle = owner.getAngle() + (i * 0.13);
            Point2D.Double muzzle = computeSafeMuzzlePoint(owner, spreadAngle, 28.0, map);
            pellets.add(new ShotgunPellet(muzzle.x, muzzle.y, spreadAngle, owner));
        }
        return pellets;
    }

    @Override
    protected BufferedImage getCurrentSprite(Color cannonColor, boolean hasActiveProjectiles) {
        return getStaticTintedSprite(AssetManager.CANNON_SHOTGUN, cannonColor);
    }

    @Override
    protected double getPivotOffsetRatio() {
        return AssetManager.getCannonPivotOffsetRatio(AssetManager.CANNON_SHOTGUN);
    }

    @Override
    public double getBarrelTipOffset() {
        return 33.0;
    }

    @Override
    public double getBarrelHalfWidth() {
        return 7.0;
    }
}
