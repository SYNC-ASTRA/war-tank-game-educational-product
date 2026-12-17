package com.syncastra.patterns.gamemode;

import com.syncastra.core.GameSession;
import com.syncastra.core.GameWorld;
import com.syncastra.domain.Tank;
import com.syncastra.patterns.builder.TankBuilder;
import com.syncastra.patterns.factory.EnemyFactory;
import com.syncastra.patterns.observer.GameEvent;
import com.syncastra.patterns.observer.GameEventType;
import com.syncastra.patterns.strategy.ai.EasyBotStrategy;
import com.syncastra.patterns.strategy.ai.HunterBotStrategy;
import com.syncastra.patterns.strategy.ai.TankAiStrategy;

import java.awt.Point;
import java.util.ArrayList;
import java.util.List;

/**
 * Modo <b>Supervivencia (Oleadas)</b>: el jugador resiste oleadas progresivas de bots generados
 * por {@link EnemyFactory}.
 */
public class SurvivalMode implements GameMode {

    private int previousDeadBots = 0;

    @Override
    public GameModeType getType() {
        return GameModeType.SURVIVAL;
    }

    @Override
    public void setupRound(GameWorld world) {
        previousDeadBots = 0;
        GameSession session = world.getSession();

        Point p1Spawn = world.getMap().findRandomFreePosition(42.0, List.of(), 0);
        Tank human = new TankBuilder()
                .fromProfile(session.getPlayer1())
                .withTeamId(1)
                .asBot(false)
                .atPosition(p1Spawn.x, p1Spawn.y)
                .facingAngle(0.0)
                .withEventBus(world.getEventBus())
                .build();

        world.addTank(human, null);
        spawnWaveBots(world, session.getSurvivalWave(), p1Spawn);
    }

    private void spawnWaveBots(GameWorld world, int wave, Point playerPoint) {
        int botCount = Math.min(4, wave); // De 1 a 4 bots simultáneos
        List<Point> occupied = new ArrayList<>();
        occupied.add(playerPoint);

        for (int i = 1; i <= botCount; i++) {
            Point spawn = world.getMap().findRandomFreePosition(42.0, occupied, 280.0);
            occupied.add(spawn);

            Tank bot = EnemyFactory.createWaveBot(i, wave, spawn, world.getEventBus());
            TankAiStrategy ai = (wave >= 2 || world.getSession().getConfig().isHardAi())
                    ? new HunterBotStrategy()
                    : new EasyBotStrategy();
            world.addTank(bot, ai);
        }

        world.getEventBus().publish(GameEvent.of(
                GameEventType.WAVE_STARTED,
                "Factory",
                EnemyFactory.class.getSimpleName(),
                "Oleada " + wave + " iniciada con " + botCount + " bot(s)"
        ));
    }

    @Override
    public void update(GameWorld world, double deltaSeconds) {
        GameSession session = world.getSession();
        List<Tank> tanks = world.getTanks();
        if (tanks.isEmpty()) {
            return;
        }
        Tank human = tanks.get(0);

        int deadBotsNow = 0;
        int aliveBotsNow = 0;
        for (int i = 1; i < tanks.size(); i++) {
            if (tanks.get(i).isAlive()) {
                aliveBotsNow++;
            } else {
                deadBotsNow++;
            }
        }

        if (deadBotsNow > previousDeadBots) {
            int newKills = deadBotsNow - previousDeadBots;
            for (int k = 0; k < newKills; k++) {
                session.incrementSurvivalKills();
                session.addScoreToPlayer(1, 1);
            }
            previousDeadBots = deadBotsNow;
        }

        if (!human.isAlive()) {
            session.setMatchWinnerName(human.getName() + " (Oleada " + session.getSurvivalWave()
                    + " · " + session.getSurvivalKills() + " bajas)");
            session.setDrawMatch(false);
            session.setLastRoundSummary("Caíste en la oleada " + session.getSurvivalWave());
            world.finishMatch();
            return;
        }

        if (aliveBotsNow == 0) {
            session.incrementSurvivalWave();
            session.setLastRoundSummary("¡Oleada superada! Preparando oleada " + session.getSurvivalWave() + "...");
            world.finishRound();
        }
    }

    @Override
    public String getHudStatusText(GameWorld world) {
        GameSession s = world.getSession();
        return "Supervivencia · Oleada " + s.getSurvivalWave() + " · Bajas: " + s.getSurvivalKills();
    }
}
