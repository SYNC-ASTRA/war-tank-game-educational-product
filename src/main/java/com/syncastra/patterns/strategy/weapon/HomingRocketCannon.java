package com.syncastra.patterns.strategy.weapon;

import com.syncastra.assets.AssetManager;
import com.syncastra.assets.SpriteSheet;
import com.syncastra.domain.Tank;
import com.syncastra.patterns.composite.GameMap;
import com.syncastra.patterns.strategy.projectile.HomingRocket;
import com.syncastra.patterns.strategy.projectile.Projectile;

import java.awt.Color;
import java.awt.geom.Point2D;
import java.awt.image.BufferedImage;
import java.util.List;

/**
 * Estrategia de arma <b>Lanzacohetes Perseguidor (Auto-guiado)</b>.
 *
 * <p>A diferencia de {@link RocketCannon} (guiado manualmente por el jugador), dispara un
 * {@link HomingRocket} que fija automáticamente al enemigo más cercano y deja una estela
 * de humo difuminado con los colores del objetivo perseguido.
 */
public class HomingRocketCannon extends AbstractWeapon {

    public HomingRocketCannon() {
        super("HOMING_ROCKET", "Cohete Perseguidor", 0.9, 1);
    }

    @Override
    protected List<Projectile> createProjectiles(Tank owner, GameMap map) {
        Point2D.Double muzzle = computeSafeMuzzlePoint(owner, owner.getAngle(), 32.0, map);
        return List.of(new HomingRocket(muzzle.x, muzzle.y, owner.getAngle(), owner));
    }

    @Override
    protected BufferedImage getCurrentSprite(Color cannonColor, boolean hasActiveProjectiles) {
        SpriteSheet sheet = AssetManager.getInstance().getTintedSpriteSheet(AssetManager.SHEET_CANNON_ROCKET, cannonColor);
        if (sheet == null || sheet.getFrameCount() == 0) {
            return null;
        }
        return hasOwnActiveProjectiles() ? sheet.getFrame(1) : sheet.getFrame(0);
    }

    @Override
    protected double getPivotOffsetRatio() {
        return AssetManager.getCannonPivotOffsetRatio(AssetManager.SHEET_CANNON_ROCKET);
    }

    @Override
    public double getBarrelTipOffset() {
        return 38.0;
    }

    @Override
    public double getBarrelHalfWidth() {
        return 5.5;
    }
}
