package com.syncastra.patterns.observer;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Sujeto central (Event Bus) del patrón <b>Observer</b>.
 *
 * <p><b>¿Qué problema resuelve?</b>
 * Evita que entidades como {@code Tank} o {@code WeaponStrategy} tengan que conocer y llamar
 * directamente al sistema de audio, al marcador o a la interfaz gráfica. En su lugar, publican
 * eventos en este bus y cada observador reacciona de forma independiente.
 */
public class GameEventBus {

    // CopyOnWriteArrayList permite suscribir/desuscribir de forma segura mientras se notifican eventos
    private final List<GameEventListener> listeners = new CopyOnWriteArrayList<>();

    /**
     * Registra un observador para recibir todos los eventos publicados.
     *
     * @param listener Observador a registrar.
     */
    public void subscribe(GameEventListener listener) {
        if (listener != null && !listeners.contains(listener)) {
            listeners.add(listener);
        }
    }

    /**
     * Elimina un observador previamente registrado.
     *
     * @param listener Observador a remover.
     */
    public void unsubscribe(GameEventListener listener) {
        listeners.remove(listener);
    }

    /**
     * Publica un evento a todos los observadores suscritos.
     *
     * @param event Evento a difundir.
     */
    public void publish(GameEvent event) {
        if (event == null) {
            return;
        }
        for (GameEventListener listener : listeners) {
            listener.onEvent(event);
        }
    }

    /**
     * Limpia todos los observadores (útil al reiniciar sesiones o en pruebas unitarias).
     */
    public void clear() {
        listeners.clear();
    }
}
