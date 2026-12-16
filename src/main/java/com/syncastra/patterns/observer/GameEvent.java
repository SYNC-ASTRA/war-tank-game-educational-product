package com.syncastra.patterns.observer;

/**
 * Evento inmutable emitido a través de {@link GameEventBus}.
 *
 * <p><b>Propósito educativo:</b> Además del tipo de evento y su carga útil ({@code payload}),
 * transporta el nombre del patrón de diseño que lo originó ({@code patternName}) y la clase fuente
 * para alimentar en tiempo real el <i>Inspector de Patrones (F2)</i>.
 *
 * @param type        Tipo de evento ocurrido.
 * @param patternName Nombre del patrón de diseño involucrado (ej. "Strategy", "State", "Factory").
 * @param sourceClass Nombre simple de la clase que originó el evento.
 * @param message     Descripción legible para el usuario/estudiante.
 * @param payload     Objeto adicional opcional asociado al evento.
 * @param timestampMs Marca de tiempo en milisegundos.
 */
public record GameEvent(
        GameEventType type,
        String patternName,
        String sourceClass,
        String message,
        Object payload,
        long timestampMs
) {
    /**
     * Crea un evento con la marca de tiempo actual del sistema.
     */
    public static GameEvent of(GameEventType type, String patternName, String sourceClass, String message) {
        return new GameEvent(type, patternName, sourceClass, message, null, System.currentTimeMillis());
    }

    /**
     * Crea un evento con carga útil y marca de tiempo actual.
     */
    public static GameEvent of(GameEventType type, String patternName, String sourceClass, String message, Object payload) {
        return new GameEvent(type, patternName, sourceClass, message, payload, System.currentTimeMillis());
    }
}
