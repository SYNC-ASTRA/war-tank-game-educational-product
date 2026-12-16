package com.syncastra.core;

import com.syncastra.domain.PlayerProfile;

import java.awt.Color;

/**
 * Representa el estado mutable de la sesión actual de juego (perfiles, puntajes y progreso).
 *
 * <p><b>Nota educativa sobre Singleton:</b> A diferencia de la versión anterior donde los puntajes
 * vivían dentro de un Singleton global, aquí el estado de la partida se encapsula en una instancia
 * inyectable {@code GameSession}. Esto facilita reiniciar partidas limpiamente y escribir tests
 * unitarios aislados sin estado global contaminado.
 */
public class GameSession {

    private final GameConfig config;
    private final PlayerProfile player1;
    private final PlayerProfile player2;

    private int player1Score;
    private int player2Score;
    private int currentRound = 1;
    private int survivalWave = 1;
    private int survivalKills = 0;
    private String lastRoundSummary = "";
    private String matchWinnerName = "";
    private boolean drawMatch = false;

    public GameSession() {
        this.config = new GameConfig();
        this.player1 = new PlayerProfile(1, "Jugador 1", new Color(56, 189, 108), new Color(250, 204, 21), false, false);
        this.player2 = new PlayerProfile(2, "Jugador 2", new Color(239, 68, 68), new Color(251, 146, 60), false, false);
    }

    /**
     * Reinicia marcadores y contadores para iniciar una partida nueva.
     */
    public void resetMatch() {
        this.player1Score = 0;
        this.player2Score = 0;
        this.currentRound = 1;
        this.survivalWave = 1;
        this.survivalKills = 0;
        this.lastRoundSummary = "";
        this.matchWinnerName = "";
        this.drawMatch = false;
    }

    public void addScoreToPlayer(int playerId, int points) {
        if (playerId == 1) {
            player1Score += points;
        } else if (playerId == 2) {
            player2Score += points;
        }
    }

    public void incrementRound() {
        currentRound++;
    }

    public void incrementSurvivalWave() {
        survivalWave++;
    }

    public void incrementSurvivalKills() {
        survivalKills++;
    }

    public GameConfig getConfig() { return config; }
    public PlayerProfile getPlayer1() { return player1; }
    public PlayerProfile getPlayer2() { return player2; }

    public int getPlayer1Score() { return player1Score; }
    public int getPlayer2Score() { return player2Score; }
    public int getCurrentRound() { return currentRound; }
    public int getSurvivalWave() { return survivalWave; }
    public int getSurvivalKills() { return survivalKills; }

    public String getLastRoundSummary() { return lastRoundSummary; }
    public void setLastRoundSummary(String lastRoundSummary) { this.lastRoundSummary = lastRoundSummary; }

    public String getMatchWinnerName() { return matchWinnerName; }
    public void setMatchWinnerName(String matchWinnerName) { this.matchWinnerName = matchWinnerName; }

    public boolean isDrawMatch() { return drawMatch; }
    public void setDrawMatch(boolean drawMatch) { this.drawMatch = drawMatch; }
}
