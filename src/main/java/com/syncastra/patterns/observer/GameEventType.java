package com.syncastra.patterns.observer;

/**
 * Enumeración de los eventos principales publicados por el motor del juego.
 *
 * <p>Permite que distintos subsistemas (audio, HUD, registro educativo de patrones, partículas)
 * reaccionen a lo que ocurre en la partida sin acoplarse directamente a las entidades del dominio.
 */
public enum GameEventType {
    GAME_STATE_CHANGED,
    TANK_SPAWNED,
    TANK_DAMAGED,
    TANK_DESTROYED,
    WEAPON_CHANGED,
    BASE_STATE_CHANGED,
    SKILL_SPAWNED,
    SKILL_COLLECTED,
    PROJECTILE_FIRED,
    PROJECTILE_EXPLODED,
    WEAPON_RECHARGE_DENIED,
    MINE_DEPLOYED,
    WALL_DESTROYED,
    SCORE_UPDATED,
    ROUND_ENDED,
    MATCH_ENDED,
    WAVE_STARTED,
    ZONE_PROGRESS
}
