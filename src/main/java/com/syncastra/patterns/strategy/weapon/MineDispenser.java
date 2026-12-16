package com.syncastra.patterns.strategy.weapon;

import com.syncastra.assets.AssetManager;
import com.syncastra.assets.SpriteSheet;
import com.syncastra.domain.Tank;
import com.syncastra.patterns.composite.GameMap;
import com.syncastra.patterns.strategy.projectile.Projectile;
import com.syncastra.patterns.strategy.projectile.ProximityMine;

import java.awt.Color;
import java.awt.geom.Point2D;
import java.awt.image.BufferedImage;
import java.util.List;

/**
 * Nueva estrategia de arma: <b>Dispensador de Minas</b> ({@code cannon_mine_sheet.png}).
 *
 * <p>Permite desplegar hasta 3 minas de proximidad simultáneas en el campo de batalla
 * mientras su torreta parpadea usando los 2 fotogramas del nuevo spritesheet.
 */
public class MineDispenser extends AbstractWeapon {

    private double blinkTimer = 0.0;

    public MineDispenser() {
        super("MINE", "Dispensador de Minas", 0.9, 3);
    }

    @Override
    public void update(double deltaSeconds) {
        super.update(deltaSeconds);
        blinkTimer += deltaSeconds;
    }

    @Override
    protected List<Projectile> createProjectiles(Tank owner, GameMap map) {
        // Desplegar la mina ligeramente detrás del tanque validando no atravesar muros traseros
        Point2D.Double dropPos = computeSafeMuzzlePoint(owner, owner.getAngle(), -20.0, map);
        return List.of(new ProximityMine(dropPos.x, dropPos.y, owner));
    }

    @Override
    protected BufferedImage getCurrentSprite(Color cannonColor, boolean hasActiveProjectiles) {
        SpriteSheet sheet = AssetManager.getInstance().getTintedSpriteSheet(AssetManager.SHEET_CANNON_MINE, cannonColor);
        if (sheet == null || sheet.getFrameCount() == 0) {
            return null;
        }
        int frameIndex = ((int) (blinkTimer * 2.5)) % sheet.getFrameCount();
        return sheet.getFrame(frameIndex);
    }

    @Override
    protected double getPivotOffsetRatio() {
        return AssetManager.getCannonPivotOffsetRatio(AssetManager.SHEET_CANNON_MINE);
    }

    @Override
    public double getBarrelTipOffset() {
        return 0.0;
    }

    @Override
    public double getBarrelHalfWidth() {
        return 0.0;
    }
}
