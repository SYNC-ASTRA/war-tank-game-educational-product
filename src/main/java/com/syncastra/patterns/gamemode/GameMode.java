package com.syncastra.patterns.gamemode;

import com.syncastra.core.GameWorld;
import com.syncastra.domain.Tank;

import java.awt.Point;

/**
 * Interfaz del patrón <b>Strategy</b> para encapsular las reglas de cada modo de juego.
 *
 * <p><b>¿Qué problema resuelve?</b>
 * Permite añadir modos totalmente distintos (PvP, PvE, Supervivencia, Rey de la Colina,
 * Captura la Bandera, Deathmatch, Batalla por Equipos) sin llenar {@link GameWorld} de condicionales.
 */
public interface GameMode {

    GameModeType getType();

    /**
     * Configura tanques, elementos especiales del mapa (ej. zona de captura o banderas) y estado inicial de la ronda.
     */
    void setupRound(GameWorld world);

    /**
     * Evalúa condiciones de victoria, oleadas, banderas o progreso de captura en cada tick del juego.
     */
    void update(GameWorld world, double deltaSeconds);

    /**
     * Texto informativo secundario que se muestra en el HUD superior.
     */
    String getHudStatusText(GameWorld world);

    /**
     * Punto objetivo táctico sugerido para los bots en modos con objetivos (ej. banderas en CTF).
     * Devuelve {@code null} si el bot debe priorizar la caza estándar de enemigos.
     */
    default Point getBotObjectiveFor(Tank bot, GameWorld world) {
        return null;
    }

    /**
     * Segundos restantes de la barrera vertical de inicio (0 si el modo no usa barrera o ya se abrió).
     */
    default double getGateCountdownSeconds() {
        return 0.0;
    }
}
