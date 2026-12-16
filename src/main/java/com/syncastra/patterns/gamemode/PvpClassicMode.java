package com.syncastra.patterns.gamemode;

import com.syncastra.core.GameSession;
import com.syncastra.core.GameWorld;
import com.syncastra.domain.Tank;
import com.syncastra.patterns.builder.TankBuilder;
import com.syncastra.patterns.observer.GameEvent;
import com.syncastra.patterns.observer.GameEventType;

import java.awt.Point;
import java.util.List;

/**
 * Modo <b>PvP Clásico</b>: 2 jugadores locales en el mismo teclado al mejor de N rondas.
 */
public class PvpClassicMode implements GameMode {

    @Override
    public GameModeType getType() {
        return GameModeType.PVP_CLASSIC;
    }

    @Override
    public void setupRound(GameWorld world) {
        GameSession session = world.getSession();
        Point p1Spawn = world.getMap().findRandomFreePosition(42.0, List.of(), 0);
        Point p2Spawn = world.getMap().findRandomFreePosition(42.0, List.of(p1Spawn), 380.0);

        Tank t1 = new TankBuilder()
                .fromProfile(session.getPlayer1())
                .asBot(false)
                .atPosition(p1Spawn.x, p1Spawn.y)
                .facingAngle(0.0)
                .withEventBus(world.getEventBus())
                .build();

        Tank t2 = new TankBuilder()
                .fromProfile(session.getPlayer2())
                .asBot(false)
                .atPosition(p2Spawn.x, p2Spawn.y)
                .facingAngle(Math.PI)
                .withEventBus(world.getEventBus())
                .build();

        world.addTank(t1, null);
        world.addTank(t2, null);
    }

    @Override
    public void update(GameWorld world, double deltaSeconds) {
        List<Tank> tanks = world.getTanks();
        if (tanks.size() < 2) {
            return;
        }
        Tank t1 = tanks.get(0);
        Tank t2 = tanks.get(1);

        if (!t1.isAlive() || !t2.isAlive()) {
            resolveDuelEnd(world, t1, t2);
        }
    }

    static void resolveDuelEnd(GameWorld world, Tank t1, Tank t2) {
        GameSession session = world.getSession();
        int targetRounds = session.getConfig().getTargetRoundsToWin();

        if (t1.isAlive() && !t2.isAlive()) {
            session.addScoreToPlayer(1, 1);
            session.setLastRoundSummary("¡" + t1.getName() + " gana la ronda " + session.getCurrentRound() + "!");
        } else if (t2.isAlive() && !t1.isAlive()) {
            session.addScoreToPlayer(2, 1);
            session.setLastRoundSummary("¡" + t2.getName() + " gana la ronda " + session.getCurrentRound() + "!");
        } else {
            session.setLastRoundSummary("¡Empate en la ronda " + session.getCurrentRound() + "!");
        }

        world.getEventBus().publish(GameEvent.of(
                GameEventType.SCORE_UPDATED,
                "Observer",
                PvpClassicMode.class.getSimpleName(),
                session.getPlayer1().getName() + " " + session.getPlayer1Score()
                        + " - " + session.getPlayer2Score() + " " + session.getPlayer2().getName()
        ));

        if (session.getPlayer1Score() >= targetRounds) {
            session.setMatchWinnerName(session.getPlayer1().getName());
            session.setDrawMatch(false);
            world.finishMatch();
        } else if (session.getPlayer2Score() >= targetRounds) {
            session.setMatchWinnerName(session.getPlayer2().getName());
            session.setDrawMatch(false);
            world.finishMatch();
        } else {
            world.finishRound();
        }
    }

    @Override
    public String getHudStatusText(GameWorld world) {
        GameSession s = world.getSession();
        return "Ronda " + s.getCurrentRound() + " · Primero en " + s.getConfig().getTargetRoundsToWin() + " pts";
    }
}
