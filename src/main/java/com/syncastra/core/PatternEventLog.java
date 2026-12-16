package com.syncastra.core;

import com.syncastra.patterns.observer.GameEvent;
import com.syncastra.patterns.observer.GameEventListener;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

/**
 * Observador educativo que registra en tiempo real los patrones de diseño ejecutados durante la partida.
 *
 * <p>Alimenta el panel <i>Inspector de Patrones (F2)</i> para que estudiantes vean en vivo cuándo se
 * dispara un {@code Factory}, {@code Strategy}, {@code State}, {@code Observer}, {@code Builder} o {@code Command}.
 */
public class PatternEventLog implements GameEventListener {

    private static final int MAX_ENTRIES = 60;
    private final Deque<GameEvent> entries = new ArrayDeque<>(MAX_ENTRIES);

    @Override
    public synchronized void onEvent(GameEvent event) {
        if (event == null || event.patternName() == null || event.patternName().isBlank()) {
            return;
        }
        if (entries.size() >= MAX_ENTRIES) {
            entries.removeLast();
        }
        entries.addFirst(event);
    }

    /**
     * Devuelve una copia segura de los últimos eventos registrados (el más reciente primero).
     */
    public synchronized List<GameEvent> getRecentEvents() {
        return new ArrayList<>(entries);
    }

    public synchronized void clear() {
        entries.clear();
    }
}
