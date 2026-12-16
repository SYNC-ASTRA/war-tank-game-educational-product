package com.syncastra.patterns.strategy.projectile;

import com.syncastra.domain.Tank;
import com.syncastra.patterns.composite.GameMap;

import java.awt.Graphics2D;

/**
 * Interfaz común para todos los proyectiles y artefactos desplegables (balas, cohetes, minas).
 *
 * <p><b>Patrón aplicado: Strategy</b> (comportamiento intercambiable de trayectoria, colisión y renderizado).
 */
public interface Projectile {

    /**
     * Actualiza la física y animación del proyectil con independencia de los FPS.
     *
     * @param deltaSeconds Tiempo transcurrido desde el último frame en segundos.
     * @param map          Mapa compuesto para comprobar colisiones con muros y bloques destructibles.
     */
    void update(double deltaSeconds, GameMap map);

    /**
     * Renderiza el proyectil en el lienzo 2D.
     */
    void render(Graphics2D g2d);

    /**
     * Indica si el proyectil ha expirado o explotado y debe eliminarse del mundo.
     */
    boolean isExpired();

    /**
     * Marca el proyectil como consumido tras impactar.
     */
    void markExpired();

    /**
     * Verifica si colisiona (o detona por proximidad) contra un tanque objetivo.
     */
    boolean collidesWith(Tank tank);

    /**
     * Daño infligido al impactar.
     */
    int getDamage();

    /**
     * Radio de daño en área (0 para impactos directos, >0 para cohetes/minas).
     */
    default double getSplashRadius() {
        return 0.0;
    }

    /**
     * Indica si al expirar por impacto debe disparar un efecto visual de explosión.
     */
    default boolean triggersExplosionEffect() {
        return false;
    }

    double getX();

    double getY();

    Tank getOwner();

    /**
     * Indica si este proyectil destruyó un bloque destructible en el último tick.
     */
    boolean consumeWallDestroyedFlag();
}
