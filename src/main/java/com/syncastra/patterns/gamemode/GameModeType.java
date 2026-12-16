package com.syncastra.patterns.gamemode;

/**
 * Modos de juego soportados por WarTankGame Educational.
 */
public enum GameModeType {
    PVP_CLASSIC("PvP Clásico", "2 jugadores locales al mejor de N rondas."),
    PVE_DUEL("1P vs IA (Bot)", "Desafía a un tanque controlado por Inteligencia Artificial."),
    SURVIVAL("Supervivencia", "Resiste oleadas crecientes de bots enemigos."),
    KING_OF_THE_HILL("Rey de la Colina", "Controla la zona táctica central para ganar puntos.");

    private final String displayName;
    private final String description;

    GameModeType(String displayName, String description) {
        this.displayName = displayName;
        this.description = description;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getDescription() {
        return description;
    }

    @Override
    public String toString() {
        return displayName;
    }
}
