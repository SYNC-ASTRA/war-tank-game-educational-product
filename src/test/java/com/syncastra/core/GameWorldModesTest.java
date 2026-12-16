package com.syncastra.core;

import com.syncastra.patterns.gamemode.GameModeType;
import com.syncastra.patterns.observer.GameEventBus;
import com.syncastra.patterns.state.game.GameStateType;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Pruebas de integración ligera sobre {@link GameWorld} para todos los modos de juego.
 */
class GameWorldModesTest {

    @Test
    void allGameModesInitializeAndSimulateWithoutErrors() {
        for (GameModeType modeType : GameModeType.values()) {
            GameSession session = new GameSession();
            session.getConfig().setGameMode(modeType);
            session.getConfig().setMapNumber(1);

            GameEventBus bus = new GameEventBus();
            GameWorld world = new GameWorld(session, bus);
            world.startNewMatch();

            assertEquals(GameStateType.PLAYING, world.getStateMachine().getCurrentType());
            assertFalse(world.getTanks().isEmpty(), "Debe haber tanques en el modo " + modeType);
            assertNotNull(world.getMap());

            if (modeType == GameModeType.KING_OF_THE_HILL) {
                assertNotNull(world.getControlZone(), "Rey de la Colina debe crear ControlZoneElement");
            }

            // Simular 30 frames (medio segundo) sin excepciones
            for (int frame = 0; frame < 30; frame++) {
                world.update(0.016, Set.of());
            }
        }
    }

    @Test
    void survivalModeAwardsScoreAndAdvancesWaveWhenBotIsDestroyed() {
        GameSession session = new GameSession();
        session.getConfig().setGameMode(GameModeType.SURVIVAL);
        session.getConfig().setMapNumber(1);

        GameWorld world = new GameWorld(session, new GameEventBus());
        world.startNewMatch();

        // Oleada 1 tiene 1 jugador humano + 1 bot
        assertEquals(2, world.getTanks().size());
        assertTrue(world.getTanks().get(1).isBot());

        // Destruir el bot de la oleada 1
        world.getTanks().get(1).takeDamage(500);
        world.update(0.016, Set.of());

        assertEquals(1, session.getSurvivalKills());
        assertEquals(2, session.getSurvivalWave());
        assertEquals(GameStateType.ROUND_OVER, world.getStateMachine().getCurrentType());
    }
}
