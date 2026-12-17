package com.syncastra.patterns.state.tank;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

/**
 * Interfaz del patrón <b>State</b> para el estado del chasis/base del tanque.
 *
 * <p><b>¿Qué problema resuelve?</b>
 * Encapsula la vida máxima, velocidad de movimiento, resistencia al daño, sprite y barra de salud
 * de cada tipo de chasis (Normal vs Blindado). Así {@code Tank} delega todo mediante polimorfismo
 * sin usar {@code instanceof}.
 */
public interface TankBaseState {

    /**
     * Nombre descriptivo del estado (para HUD e Inspector de Patrones).
     */
    String getStateName();

    /**
     * Vida actual de la base.
     */
    int getCurrentHealth();

    /**
     * Vida máxima de esta base.
     */
    int getMaxHealth();

    /**
     * Velocidad de desplazamiento en píxeles por segundo.
     */
    double getMoveSpeedPxPerSec();

    /**
     * Velocidad de rotación en radianes por segundo.
     */
    double getRotationSpeedRadPerSec();

    /**
     * Factor multiplicador de daño recibido (ej. 0.85 significa 15% de mitigación).
     */
    double getDamageMultiplier();

    /**
     * Semilongitud (eje frontal X) del chasis rectangular del tanque en píxeles del mundo.
     */
    double getHullHalfLength();

    /**
     * Semiancho (eje lateral Y) del chasis rectangular del tanque en píxeles del mundo.
     */
    double getHullHalfWidth();

    /**
     * Aplica daño a esta base teniendo en cuenta su resistencia.
     *
     * @param rawDamage Daño bruto del proyectil.
     * @return Daño efectivo realmente descontado.
     */
    int applyDamage(int rawDamage);

    /**
     * Recupera vida hasta el máximo permitido por esta base (usado en zonas seguras de curación).
     *
     * @param amount Puntos de salud a restaurar.
     * @return Puntos de salud realmente curados.
     */
    int heal(int amount);

    /**
     * Devuelve el sprite correspondiente a esta base ya recoloreado (vía Flyweight).
     *
     * @param baseColor Color del jugador.
     * @return Sprite de la base listo para dibujar.
     */
    BufferedImage getSprite(Color baseColor);

    /**
     * Dibuja la barra de vida y el nombre del jugador encima del tanque.
     */
    void renderHealthBar(Graphics2D g2d, double x, double y, String playerName, Color accentColor);
}
