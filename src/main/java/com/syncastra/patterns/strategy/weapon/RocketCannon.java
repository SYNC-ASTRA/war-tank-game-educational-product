package com.syncastra.patterns.strategy.weapon;

import com.syncastra.assets.AssetManager;
import com.syncastra.assets.SpriteSheet;
import com.syncastra.domain.Tank;
import com.syncastra.patterns.strategy.projectile.GuidedRocket;
import com.syncastra.patterns.strategy.projectile.Projectile;

import java.awt.Color;
import java.awt.image.BufferedImage;
import java.util.List;

/**
 * Estrategia Lanzacohetes Teledirigido.
 *
 * <p>Aprovecha los 2 fotogramas de {@code cannon_rocket_sheet.png}:
 * <ul>
 *   <li>Fotograma 0: Misil cargado en el riel (listo para disparar).</li>
 *   <li>Fotograma 1: Lanzador vacío mientras el cohete guiado está volando.</li>
 * </ul>
 */
public class RocketCannon extends AbstractWeapon {

    public RocketCannon() {
        super("ROCKET", "Lanzacohetes Guiado", 0.5, 1);
    }

    @Override
    protected List<Projectile> createProjectiles(Tank owner) {
        double muzzleOffset = 36.0;
        double bx = owner.getX() + Math.cos(owner.getAngle()) * muzzleOffset;
        double by = owner.getY() + Math.sin(owner.getAngle()) * muzzleOffset;
        return List.of(new GuidedRocket(bx, by, owner.getAngle(), owner));
    }

    @Override
    protected BufferedImage getCurrentSprite(Color cannonColor, boolean hasActiveProjectiles) {
        SpriteSheet sheet = AssetManager.getInstance().getTintedSpriteSheet(AssetManager.SHEET_CANNON_ROCKET, cannonColor);
        if (sheet == null || sheet.getFrameCount() == 0) {
            return null;
        }
        // Frame 1 (vacío) si el cohete de este lanzador está en vuelo; Frame 0 (cargado) si está listo
        return hasOwnActiveProjectiles() ? sheet.getFrame(1) : sheet.getFrame(0);
    }

    @Override
    public void steerActiveProjectiles(double angleDelta, List<Projectile> activeProjectiles) {
        for (Projectile projectile : activeProjectiles) {
            if (projectile instanceof GuidedRocket rocket) {
                rocket.steer(angleDelta);
            }
        }
    }
}
