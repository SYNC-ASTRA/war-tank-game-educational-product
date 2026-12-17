package com.syncastra.patterns.gamemode;

import com.syncastra.core.GameSession;
import com.syncastra.core.GameWorld;
import com.syncastra.domain.Tank;
import com.syncastra.patterns.builder.TankBuilder;
import com.syncastra.patterns.observer.GameEvent;
import com.syncastra.patterns.observer.GameEventType;
import com.syncastra.patterns.strategy.ai.EasyBotStrategy;
import com.syncastra.patterns.strategy.ai.HunterBotStrategy;
import com.syncastra.patterns.strategy.ai.TankAiStrategy;

import java.awt.Color;
import java.awt.Point;
import java.util.ArrayList;
import java.util.List;

/**
 * Modo <b>Batalla por Equipos 5 vs 5 (Rojo vs Azul)</b>.
 *
 * <p>Enfrenta a 5 tanques del <b>Equipo Rojo</b> (Jugador 1 + 4 aliados IA) contra 5 tanques del
 * <b>Equipo Azul</b> (5 bots IA). Sin fuego amigo; el equipo que elimina a los 5 rivales gana la ronda.
 */
public class TeamBattleMode implements GameMode {

    private static final Color[][] RED_SHADES = {
            {new Color(239, 68, 68), new Color(254, 202, 202)},
            {new Color(220, 38, 38), new Color(251, 146, 60)},
            {new Color(185, 28, 28), new Color(250, 204, 21)},
            {new Color(244, 63, 94), new Color(253, 186, 116)}
    };

    private static final Color[][] BLUE_SHADES = {
            {new Color(37, 99, 235), new Color(186, 230, 253)},
            {new Color(14, 165, 233), new Color(224, 242, 254)},
            {new Color(59, 130, 246), new Color(103, 232, 249)},
            {new Color(29, 78, 216), new Color(147, 197, 253)},
            {new Color(6, 182, 212), new Color(59, 130, 246)}
    };

    @Override
    public GameModeType getType() {
        return GameModeType.TEAM_BATTLE;
    }

    @Override
    public void setupRound(GameWorld world) {
        GameSession session = world.getSession();
        boolean hard = session.getConfig().isHardAi();
        List<Point> occupied = new ArrayList<>();

        // --- EQUIPO ROJO (5 tanques, lado izquierdo) ---
        Point p1Pos = findTeamSpawn(world, true, occupied);
        occupied.add(p1Pos);
        Tank player1 = new TankBuilder()
                .fromProfile(session.getPlayer1())
                .withTeamId(1)
                .withColors(new Color(239, 68, 68), session.getPlayer1().getCannonColor())
                .asBot(false)
                .atPosition(p1Pos.x, p1Pos.y)
                .facingAngle(0.0)
                .withEventBus(world.getEventBus())
                .build();
        world.addTank(player1, null);

        for (int i = 0; i < 4; i++) {
            Point pos = findTeamSpawn(world, true, occupied);
            occupied.add(pos);
            Color[] colors = RED_SHADES[i % RED_SHADES.length];
            Tank redBot = new TankBuilder()
                    .withPlayerId(300 + i)
                    .withTeamId(1)
                    .withName("Rojo #" + (i + 2))
                    .withColors(colors[0], colors[1])
                    .asBot(true)
                    .atPosition(pos.x, pos.y)
                    .facingAngle(0.0)
                    .withEventBus(world.getEventBus())
                    .build();
            world.addTank(redBot, createAi(hard, i));
        }

        // --- EQUIPO AZUL (5 tanques, lado derecho) ---
        for (int i = 0; i < 5; i++) {
            Point pos = findTeamSpawn(world, false, occupied);
            occupied.add(pos);
            Color[] colors = BLUE_SHADES[i % BLUE_SHADES.length];
            Tank blueBot = new TankBuilder()
                    .withPlayerId(400 + i)
                    .withTeamId(2)
                    .withName("Azul #" + (i + 1))
                    .withColors(colors[0], colors[1])
                    .asBot(true)
                    .atPosition(pos.x, pos.y)
                    .facingAngle(Math.PI)
                    .withEventBus(world.getEventBus())
                    .build();
            world.addTank(blueBot, createAi(hard, i));
        }
    }

    @Override
    public void update(GameWorld world, double deltaSeconds) {
        long redAlive = world.getTanks().stream().filter(t -> t.getTeamId() == 1 && t.isAlive()).count();
        long blueAlive = world.getTanks().stream().filter(t -> t.getTeamId() == 2 && t.isAlive()).count();

        if (redAlive > 0 && blueAlive > 0) {
            return;
        }

        GameSession session = world.getSession();
        int targetRounds = session.getConfig().getTargetRoundsToWin();

        if (redAlive > 0 && blueAlive == 0) {
            session.addScoreToPlayer(1, 1);
            session.setLastRoundSummary("¡Equipo Rojo gana la ronda " + session.getCurrentRound() + "!");
        } else if (blueAlive > 0 && redAlive == 0) {
            session.addScoreToPlayer(2, 1);
            session.setLastRoundSummary("¡Equipo Azul gana la ronda " + session.getCurrentRound() + "!");
        } else {
            session.setLastRoundSummary("¡Empate total en la ronda " + session.getCurrentRound() + "!");
        }

        world.getEventBus().publish(GameEvent.of(
                GameEventType.SCORE_UPDATED,
                "Strategy",
                TeamBattleMode.class.getSimpleName(),
                "5v5 · Rojo " + session.getPlayer1Score() + " - " + session.getPlayer2Score() + " Azul"
        ));

        if (session.getPlayer1Score() >= targetRounds) {
            session.setMatchWinnerName("Equipo Rojo (5v5)");
            session.setDrawMatch(false);
            world.finishMatch();
        } else if (session.getPlayer2Score() >= targetRounds) {
            session.setMatchWinnerName("Equipo Azul (5v5)");
            session.setDrawMatch(false);
            world.finishMatch();
        } else {
            world.finishRound();
        }
    }

    @Override
    public String getHudStatusText(GameWorld world) {
        GameSession s = world.getSession();
        long redAlive = world.getTanks().stream().filter(t -> t.getTeamId() == 1 && t.isAlive()).count();
        long blueAlive = world.getTanks().stream().filter(t -> t.getTeamId() == 2 && t.isAlive()).count();
        return "5v5 · Rojo " + redAlive + "/5 (" + s.getPlayer1Score() + " pts) vs Azul "
                + blueAlive + "/5 (" + s.getPlayer2Score() + " pts)";
    }

    private TankAiStrategy createAi(boolean hard, int index) {
        return (hard || index % 2 == 0) ? new HunterBotStrategy() : new EasyBotStrategy();
    }

    private Point findTeamSpawn(GameWorld world, boolean leftHalf, List<Point> occupied) {
        int w = world.getMap().getWidth();
        int h = world.getMap().getHeight();
        int minX = leftHalf ? 64 : (w / 2 + 40);
        int maxX = leftHalf ? (w / 2 - 40) : (w - 64);

        for (int attempt = 0; attempt < 250; attempt++) {
            int px = minX + (int) (Math.random() * Math.max(1, maxX - minX));
            int py = 64 + (int) (Math.random() * Math.max(1, h - 128));
            if (world.getMap().collidesWithCircle(px, py, 42.0)) {
                continue;
            }
            boolean clash = false;
            for (Point other : occupied) {
                if (other.distance(px, py) < 72.0) {
                    clash = true;
                    break;
                }
            }
            if (!clash) {
                return new Point(px, py);
            }
        }
        return world.getMap().findRandomFreePosition(42.0, occupied, 72.0);
    }
}
