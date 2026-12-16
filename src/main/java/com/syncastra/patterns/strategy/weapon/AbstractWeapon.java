package com.syncastra.patterns.strategy.weapon;

import com.syncastra.assets.AssetManager;
import com.syncastra.domain.Tank;
import com.syncastra.patterns.composite.GameMap;
import com.syncastra.patterns.observer.GameEvent;
import com.syncastra.patterns.observer.GameEventBus;
import com.syncastra.patterns.observer.GameEventType;
import com.syncastra.patterns.strategy.projectile.Projectile;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Point2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Plantilla base (<b>Template Method</b>) que comparte el enfriamiento, validación de límite
 * de proyectiles y renderizado para todas las estrategias de armas.
 */
public abstract class AbstractWeapon implements WeaponStrategy {

    protected final String weaponCode;
    protected final String displayName;
    protected final double cooldownSeconds;
    protected final int maxActiveProjectiles;
    protected double cooldownRemaining = 0.0;
    private double emptyClickCooldown = 0.0;
    // Proyectiles propios de esta instancia de arma (permite cambiar de arma sin quedar bloqueado por minas/balas previas)
    private final List<Projectile> ownActiveProjectiles = new ArrayList<>();

    protected AbstractWeapon(String weaponCode, String displayName, double cooldownSeconds, int maxActiveProjectiles) {
        this.weaponCode = weaponCode;
        this.displayName = displayName;
        this.cooldownSeconds = cooldownSeconds;
        this.maxActiveProjectiles = maxActiveProjectiles;
    }

    @Override
    public String getWeaponCode() {
        return weaponCode;
    }

    @Override
    public String getDisplayName() {
        return displayName;
    }

    @Override
    public void update(double deltaSeconds) {
        ownActiveProjectiles.removeIf(Projectile::isExpired);
        if (cooldownRemaining > 0.0) {
            cooldownRemaining = Math.max(0.0, cooldownRemaining - deltaSeconds);
        }
        if (emptyClickCooldown > 0.0) {
            emptyClickCooldown = Math.max(0.0, emptyClickCooldown - deltaSeconds);
        }
    }

    @Override
    public final List<Projectile> fire(Tank owner, GameMap map, List<Projectile> activeProjectiles, GameEventBus eventBus) {
        ownActiveProjectiles.removeIf(Projectile::isExpired);

        // Si se alcanzó el límite máximo de balas activas, emitir el sonido de "sin munición / recarga"
        if (ownActiveProjectiles.size() >= maxActiveProjectiles) {
            if (emptyClickCooldown <= 0.0 && cooldownRemaining <= 0.0 && eventBus != null) {
                emptyClickCooldown = 0.35;
                eventBus.publish(GameEvent.of(
                        GameEventType.WEAPON_RECHARGE_DENIED,
                        "Strategy",
                        getClass().getSimpleName(),
                        owner.getName() + " sin munición disponible en " + displayName + " (" + maxActiveProjectiles + "/" + maxActiveProjectiles + ")",
                        weaponCode
                ));
            }
            return Collections.emptyList();
        }

        if (cooldownRemaining > 0.0) {
            return Collections.emptyList();
        }

        List<Projectile> spawned = createProjectiles(owner, map);
        if (!spawned.isEmpty()) {
            ownActiveProjectiles.addAll(spawned);
            cooldownRemaining = cooldownSeconds;
            if (eventBus != null) {
                eventBus.publish(GameEvent.of(
                        GameEventType.PROJECTILE_FIRED,
                        "Strategy",
                        getClass().getSimpleName(),
                        owner.getName() + " disparó " + displayName,
                        weaponCode
                ));
            }
        }
        return spawned;
    }

    protected boolean hasOwnActiveProjectiles() {
        ownActiveProjectiles.removeIf(Projectile::isExpired);
        return !ownActiveProjectiles.isEmpty();
    }

    /**
     * Calcula el punto seguro de aparición del proyectil trazando un rayo desde el centro del tanque.
     * Si el tanque está pegado a un muro, detiene la aparición justo antes de la pared para impedir
     * que la bala aparezca al otro lado del muro.
     */
    protected Point2D.Double computeSafeMuzzlePoint(Tank owner, double shootAngle, double desiredOffset, GameMap map) {
        double dir = Math.signum(desiredOffset);
        double maxDist = Math.abs(desiredOffset);
        if (map == null || maxDist < 1.0) {
            return new Point2D.Double(
                    owner.getX() + Math.cos(shootAngle) * desiredOffset,
                    owner.getY() + Math.sin(shootAngle) * desiredOffset
            );
        }

        double safeDist = 0.0;
        for (double d = 2.0; d <= maxDist; d += 2.0) {
            double testX = owner.getX() + Math.cos(shootAngle) * (d * dir);
            double testY = owner.getY() + Math.sin(shootAngle) * (d * dir);
            if (map.isWall(testX, testY)) {
                // Retroceder 3 px para quedar firmemente en el lado visible del muro
                safeDist = Math.max(0.0, d - 3.0);
                break;
            }
            safeDist = d;
        }
        return new Point2D.Double(
                owner.getX() + Math.cos(shootAngle) * (safeDist * dir),
                owner.getY() + Math.sin(shootAngle) * (safeDist * dir)
        );
    }

    /**
     * Método fábrica interno que cada arma concreta implementa para instanciar sus proyectiles.
     */
    protected abstract List<Projectile> createProjectiles(Tank owner, GameMap map);

    /**
     * Devuelve el sprite actual de la torreta recoloreado.
     */
    protected abstract BufferedImage getCurrentSprite(Color cannonColor, boolean hasActiveProjectiles);

    /**
     * Devuelve el desplazamiento horizontal proporcional para centrar el círculo de la torreta sobre la base.
     */
    protected abstract double getPivotOffsetRatio();

    @Override
    public void render(Graphics2D g2d, Color cannonColor, int renderSize, boolean hasActiveProjectiles) {
        BufferedImage sprite = getCurrentSprite(cannonColor, hasActiveProjectiles);
        if (sprite == null) {
            return;
        }
        int offsetX = (int) Math.round(renderSize * getPivotOffsetRatio());
        g2d.drawImage(sprite, -renderSize / 2 + offsetX, -renderSize / 2, renderSize, renderSize, null);
    }

    @Override
    public double getCooldownProgress() {
        if (cooldownSeconds <= 0.0) {
            return 1.0;
        }
        return 1.0 - Math.min(1.0, cooldownRemaining / cooldownSeconds);
    }

    protected BufferedImage getStaticTintedSprite(String assetKey, Color cannonColor) {
        return AssetManager.getInstance().getTintedSprite(assetKey, cannonColor);
    }
}
