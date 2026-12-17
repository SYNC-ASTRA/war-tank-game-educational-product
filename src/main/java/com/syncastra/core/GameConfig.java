package com.syncastra.core;

import com.syncastra.patterns.command.InputBinding;
import com.syncastra.patterns.gamemode.GameModeType;

/**
 * Configuración global editable de la partida y preferencias del usuario.
 */
public class GameConfig {

    private GameModeType gameMode = GameModeType.PVP_CLASSIC;
    private int mapNumber = 0; // 0 = Mapa aleatorio
    private int targetRoundsToWin = 3;
    private int deathmatchBotCount = 6; // Entre 1 y 10 bots en modo Deathmatch
    private boolean destructibleWallsEnabled = true;
    private boolean classicMapStyle = false;
    private boolean hardAi = false;

    private InputBinding player1Controls = InputBinding.defaultPlayer1();
    private InputBinding player2Controls = InputBinding.defaultPlayer2();

    public GameModeType getGameMode() { return gameMode; }
    public void setGameMode(GameModeType gameMode) {
        if (gameMode != null) {
            this.gameMode = gameMode;
        }
    }

    public int getMapNumber() { return mapNumber; }
    public void setMapNumber(int mapNumber) { this.mapNumber = Math.max(0, Math.min(12, mapNumber)); }

    public int getTargetRoundsToWin() { return targetRoundsToWin; }
    public void setTargetRoundsToWin(int targetRoundsToWin) {
        this.targetRoundsToWin = Math.max(1, Math.min(15, targetRoundsToWin));
    }

    public int getDeathmatchBotCount() { return deathmatchBotCount; }
    public void setDeathmatchBotCount(int deathmatchBotCount) {
        this.deathmatchBotCount = Math.max(1, Math.min(10, deathmatchBotCount));
    }

    public boolean isDestructibleWallsEnabled() { return destructibleWallsEnabled; }
    public void setDestructibleWallsEnabled(boolean destructibleWallsEnabled) {
        this.destructibleWallsEnabled = destructibleWallsEnabled;
    }

    public boolean isClassicMapStyle() { return classicMapStyle; }
    public void setClassicMapStyle(boolean classicMapStyle) {
        this.classicMapStyle = classicMapStyle;
    }

    public boolean isHardAi() { return hardAi; }
    public void setHardAi(boolean hardAi) { this.hardAi = hardAi; }

    public InputBinding getPlayer1Controls() { return player1Controls; }
    public void setPlayer1Controls(InputBinding player1Controls) { this.player1Controls = player1Controls; }

    public InputBinding getPlayer2Controls() { return player2Controls; }
    public void setPlayer2Controls(InputBinding player2Controls) { this.player2Controls = player2Controls; }
}
