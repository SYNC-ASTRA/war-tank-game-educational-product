package com.syncastra.patterns.gamemode;

import com.syncastra.core.GameSession;
import com.syncastra.core.GameWorld;
import com.syncastra.domain.Tank;
import com.syncastra.patterns.builder.TankBuilder;
import com.syncastra.patterns.strategy.ai.EasyBotStrategy;
import com.syncastra.patterns.strategy.ai.HunterBotStrategy;
import com.syncastra.patterns.strategy.ai.TankAiStrategy;

import java.awt.Point;
import java.util.List;

/**
 * Modo <b>1P vs IA (Duelo)</b>: Jugador 1 contra un tanque controlado por estrategia IA.
 */
public class PveDuelMode implements GameMode {

    @Override
    public GameModeType getType() {
        return GameModeType.PVE_DUEL;
    }

    @Override
    public void setupRound(GameWorld world) {
        GameSession session = world.getSession();
        Point p1Spawn = world.getMap().findRandomFreePosition(42.0, List.of(), 0);
        Point botSpawn = world.getMap().findRandomFreePosition(42.0, List.of(p1Spawn), 400.0);

        Tank human = new TankBuilder()
                .fromProfile(session.getPlayer1())
                .asBot(false)
                .atPosition(p1Spawn.x, p1Spawn.y)
                .facingAngle(0.0)
                .withEventBus(world.getEventBus())
                .build();

        boolean hard = session.getConfig().isHardAi();
        TankAiStrategy aiStrategy = hard ? new HunterBotStrategy() : new EasyBotStrategy();
        String botName = hard ? "Bot Cazador" : "Bot Patrulla";
        session.getPlayer2().setName(botName);

        Tank bot = new TankBuilder()
                .fromProfile(session.getPlayer2())
                .withName(botName)
                .asBot(true)
                .atPosition(botSpawn.x, botSpawn.y)
                .facingAngle(Math.PI)
                .withEventBus(world.getEventBus())
                .build();

        world.addTank(human, null);
        world.addTank(bot, aiStrategy);
    }

    @Override
    public void update(GameWorld world, double deltaSeconds) {
        List<Tank> tanks = world.getTanks();
        if (tanks.size() < 2) {
            return;
        }
        Tank t1 = tanks.get(0);
        Tank bot = tanks.get(1);

        if (!t1.isAlive() || !bot.isAlive()) {
            PvpClassicMode.resolveDuelEnd(world, t1, bot);
        }
    }

    @Override
    public String getHudStatusText(GameWorld world) {
        GameSession s = world.getSession();
        String diff = s.getConfig().isHardAi() ? "Difícil" : "Fácil";
        return "PvE (" + diff + ") · Ronda " + s.getCurrentRound() + " · Meta: " + s.getConfig().getTargetRoundsToWin();
    }
}
