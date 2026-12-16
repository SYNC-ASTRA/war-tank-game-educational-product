package com.syncastra.patterns.state.game;

import com.syncastra.patterns.observer.GameEvent;
import com.syncastra.patterns.observer.GameEventBus;
import com.syncastra.patterns.observer.GameEventType;

/**
 * Contexto del patrón <b>State</b> para el flujo de estados de una partida.
 *
 * <p>Gestiona transiciones válidas (Menú -> Jugando <-> Pausa -> Fin de Ronda -> Fin de Partida)
 * y notifica cada cambio mediante {@link GameEventBus} (patrón Observer).
 */
public class GameStateMachine {

    private GameState currentState;
    private final GameEventBus eventBus;

    public GameStateMachine(GameEventBus eventBus) {
        this.eventBus = eventBus;
        this.currentState = createState(GameStateType.MENU);
    }

    /**
     * Realiza una transición controlada hacia un nuevo estado.
     *
     * @param nextType Tipo de estado destino.
     */
    public void transitionTo(GameStateType nextType) {
        if (nextType == null || currentState.getType() == nextType) {
            return;
        }
        GameState previous = this.currentState;
        previous.onExit(this);

        this.currentState = createState(nextType);
        this.currentState.onEnter(this);

        if (eventBus != null) {
            eventBus.publish(GameEvent.of(
                    GameEventType.GAME_STATE_CHANGED,
                    "State",
                    currentState.getClass().getSimpleName(),
                    previous.getDisplayName() + " -> " + currentState.getDisplayName(),
                    nextType
            ));
        }
    }

    /**
     * Alterna entre los estados {@code PLAYING} y {@code PAUSED}.
     */
    public void togglePause() {
        if (currentState.getType() == GameStateType.PLAYING) {
            transitionTo(GameStateType.PAUSED);
        } else if (currentState.getType() == GameStateType.PAUSED) {
            transitionTo(GameStateType.PLAYING);
        }
    }

    public GameState getCurrentState() {
        return currentState;
    }

    public GameStateType getCurrentType() {
        return currentState.getType();
    }

    private GameState createState(GameStateType type) {
        return switch (type) {
            case MENU -> new MenuGameState();
            case PLAYING -> new PlayingGameState();
            case PAUSED -> new PausedGameState();
            case ROUND_OVER -> new RoundOverGameState();
            case MATCH_OVER -> new MatchOverGameState();
        };
    }

    // Estados concretos encapsulados con claridad didáctica
    public static final class MenuGameState implements GameState {
        @Override public GameStateType getType() { return GameStateType.MENU; }
        @Override public String getDisplayName() { return "Menú"; }
        @Override public boolean canUpdateWorld() { return false; }
        @Override public boolean canAcceptGameplayInput() { return false; }
    }

    public static final class PlayingGameState implements GameState {
        @Override public GameStateType getType() { return GameStateType.PLAYING; }
        @Override public String getDisplayName() { return "En Combate"; }
        @Override public boolean canUpdateWorld() { return true; }
        @Override public boolean canAcceptGameplayInput() { return true; }
    }

    public static final class PausedGameState implements GameState {
        @Override public GameStateType getType() { return GameStateType.PAUSED; }
        @Override public String getDisplayName() { return "Pausado"; }
        @Override public boolean canUpdateWorld() { return false; }
        @Override public boolean canAcceptGameplayInput() { return false; }
    }

    public static final class RoundOverGameState implements GameState {
        @Override public GameStateType getType() { return GameStateType.ROUND_OVER; }
        @Override public String getDisplayName() { return "Fin de Ronda"; }
        @Override public boolean canUpdateWorld() { return true; } // Permite terminar animaciones de explosión
        @Override public boolean canAcceptGameplayInput() { return false; }
    }

    public static final class MatchOverGameState implements GameState {
        @Override public GameStateType getType() { return GameStateType.MATCH_OVER; }
        @Override public String getDisplayName() { return "Partida Finalizada"; }
        @Override public boolean canUpdateWorld() { return false; }
        @Override public boolean canAcceptGameplayInput() { return false; }
    }
}
