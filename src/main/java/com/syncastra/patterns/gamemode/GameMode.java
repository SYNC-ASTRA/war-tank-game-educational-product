package com.syncastra.patterns.gamemode;

import com.syncastra.core.GameWorld;

/**
 * Interfaz del patrón <b>Strategy</b> para encapsular las reglas de cada modo de juego.
 *
 * <p><b>¿Qué problema resuelve?</b>
 * Permite añadir modos totalmente distintos (PvP, PvE, Supervivencia, Rey de la Colina) sin llenar
 * {@link GameWorld} de condicionales {@code if (mode == ...)}.
 */
public interface GameMode {

    GameModeType getType();

    /**
     * Configura tanques, elementos especiales del mapa (ej. zona de captura) y estado inicial de la ronda.
     */
    void setupRound(GameWorld world);

    /**
     * Evalúa condiciones de victoria, oleadas o progreso de captura en cada tick del juego.
     */
    void update(GameWorld world, double deltaSeconds);

    /**
     * Texto informativo secundario que se muestra en el HUD superior.
     */
    String getHudStatusText(GameWorld world);
}
