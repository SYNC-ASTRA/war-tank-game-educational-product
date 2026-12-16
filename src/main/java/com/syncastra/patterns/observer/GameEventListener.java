package com.syncastra.patterns.observer;

/**
 * Interfaz Observador (Observer) para suscribirse a eventos del juego.
 *
 * <p><b>Patrón aplicado: Observer.</b>
 * Cualquier clase interesada en eventos del dominio (sonido, HUD, estadísticas, inspector educativo)
 * implementa esta interfaz y se suscribe a {@link GameEventBus}.
 */
@FunctionalInterface
public interface GameEventListener {

    /**
     * Método invocado automáticamente cuando el bus publica un nuevo evento.
     *
     * @param event Evento publicado.
     */
    void onEvent(GameEvent event);
}
