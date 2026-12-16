package com.syncastra.patterns.strategy.weapon;

import com.syncastra.assets.AssetManager;
import com.syncastra.domain.Tank;
import com.syncastra.patterns.strategy.projectile.Projectile;
import com.syncastra.patterns.strategy.projectile.StandardBullet;

import java.awt.Color;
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
    protected List<Projectile> createProjectiles(Tank owner) {
        double muzzleOffset = 28.0;
        double bx = owner.getX() + Math.cos(owner.getAngle()) * muzzleOffset;
        double by = owner.getY() + Math.sin(owner.getAngle()) * muzzleOffset;
        return List.of(new StandardBullet(bx, by, owner.getAngle(), owner));
    }

    @Override
    protected BufferedImage getCurrentSprite(Color cannonColor, boolean hasActiveProjectiles) {
        return getStaticTintedSprite(AssetManager.CANNON_DEFAULT, cannonColor);
    }
}
