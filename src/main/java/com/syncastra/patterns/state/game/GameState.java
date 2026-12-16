package com.syncastra.patterns.state.game;

/**
 * Interfaz del patrón <b>State</b> para gestionar los estados globales de la partida
 * (Menú, Jugando, Pausa, Fin de Ronda, Fin de Partida).
 *
 * <p><b>¿Qué problema resuelve?</b>
 * Evita cadenas complejas de {@code if (paused && !gameOver && inMenu)} dispersas por todo
 * el bucle del juego, encapsulando en cada estado qué acciones están permitidas.
 */
public interface GameState {

    /**
     * Identificador del estado actual.
     */
    GameStateType getType();

    /**
     * Nombre legible para mostrar en el HUD o en el Inspector de Patrones.
     */
    String getDisplayName();

    /**
     * Indica si la simulación física del mundo (tanques, balas, IA) debe avanzar en este estado.
     */
    boolean canUpdateWorld();

    /**
     * Indica si se deben aceptar entradas de control de los jugadores en este estado.
     */
    boolean canAcceptGameplayInput();

    /**
     * Hook ejecutado al entrar en este estado.
     */
    default void onEnter(GameStateMachine machine) {
        // Opcional en estados concretos
    }

    /**
     * Hook ejecutado al abandonar este estado.
     */
    default void onExit(GameStateMachine machine) {
        // Opcional en estados concretos
    }
}
