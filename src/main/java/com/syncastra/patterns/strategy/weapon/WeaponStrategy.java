package com.syncastra.patterns.strategy.weapon;

import com.syncastra.domain.Tank;
import com.syncastra.patterns.observer.GameEventBus;
import com.syncastra.patterns.strategy.projectile.Projectile;

import java.awt.Color;
import java.awt.Graphics2D;
import java.util.List;

/**
 * Interfaz del patrón <b>Strategy</b> para las armas/cañones intercambiables del tanque.
 *
 * <p><b>¿Qué problema resuelve?</b>
 * Permite cambiar el algoritmo de disparo, cadencia, sprite animado y control de proyectiles
 * en tiempo de ejecución (al recoger power-ups) sin modificar la clase {@link Tank}.
 */
public interface WeaponStrategy {

    /**
     * Código interno del arma (ej. "DEFAULT", "SHOTGUN", "LASER", "ROCKET", "MINE").
     */
    String getWeaponCode();

    /**
     * Nombre legible para el HUD y el Inspector de Patrones.
     */
    String getDisplayName();

    /**
     * Actualiza el estado interno del arma (enfriamiento, animación de torreta, etc.).
     *
     * @param deltaSeconds Tiempo transcurrido en segundos.
     */
    void update(double deltaSeconds);

    /**
     * Intenta disparar o desplegar proyectiles si el enfriamiento y el límite activo lo permiten.
     *
     * @param owner             Tanque que dispara.
     * @param activeProjectiles Lista de proyectiles activos del dueño (para validar límites).
     * @param eventBus          Bus de eventos para notificar disparos/recargas vía Observer.
     * @return Lista de nuevos proyectiles generados (vacía si no pudo disparar).
     */
    List<Projectile> fire(Tank owner, List<Projectile> activeProjectiles, GameEventBus eventBus);

    /**
     * Dibuja el cañón sobre el tanque (el contexto ya está trasladado al centro y rotado al ángulo del tanque).
     *
     * @param g2d         Contexto gráfico transformado.
     * @param cannonColor Color elegido por el jugador.
     * @param renderSize  Tamaño de renderizado en píxeles del mundo.
     * @param hasActiveProjectiles Indica si existen proyectiles activos del dueño (útil para el lanzacohetes).
     */
    void render(Graphics2D g2d, Color cannonColor, int renderSize, boolean hasActiveProjectiles);

    /**
     * Permite a armas guiadas (como el Cohete) recibir entradas de dirección sin acoplamiento con {@code instanceof}.
     *
     * @param angleDelta        Cambio de ángulo solicitado.
     * @param activeProjectiles Proyectiles activos del dueño.
     */
    default void steerActiveProjectiles(double angleDelta, List<Projectile> activeProjectiles) {
        // Por defecto, las balas balísticas no se guían en vuelo
    }

    /**
     * Devuelve el porcentaje de recarga disponible (0.0 recién disparada a 1.0 lista para disparar).
     */
    double getCooldownProgress();
}
