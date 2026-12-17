package com.syncastra.patterns.gamemode;

/**
 * Fábrica (<b>Factory Method</b>) que instancia la estrategia {@link GameMode} correspondiente.
 */
public final class GameModeFactory {

    private GameModeFactory() {
    }

    /**
     * Crea una nueva instancia del modo de juego seleccionado.
     *
     * @param type Tipo de modo de juego.
     * @return Implementación concreta de {@link GameMode}.
     */
    public static GameMode create(GameModeType type) {
        if (type == null) {
            return new PvpClassicMode();
        }
        return switch (type) {
            case PVP_CLASSIC -> new PvpClassicMode();
            case PVE_DUEL -> new PveDuelMode();
            case SURVIVAL -> new SurvivalMode();
            case KING_OF_THE_HILL -> new KingOfTheHillMode();
            case CAPTURE_THE_FLAG -> new CaptureTheFlagMode();
            case DEATHMATCH -> new DeathmatchMode();
            case TEAM_BATTLE -> new TeamBattleMode();
        };
    }
}
