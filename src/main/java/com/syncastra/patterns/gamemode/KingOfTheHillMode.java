package com.syncastra.patterns.gamemode;

import com.syncastra.core.GameSession;
import com.syncastra.core.GameWorld;
import com.syncastra.domain.Tank;
import com.syncastra.patterns.builder.TankBuilder;
import com.syncastra.patterns.composite.ControlZoneElement;
import com.syncastra.patterns.observer.GameEvent;
import com.syncastra.patterns.observer.GameEventType;
import com.syncastra.patterns.strategy.ai.HunterBotStrategy;

import java.awt.Color;
import java.awt.Point;
import java.util.List;

/**
 * Modo <b>Rey de la Colina (King of the Hill)</b>: agrega una {@link ControlZoneElement} (hoja del
 * patrón Composite) en el centro del mapa. Mantenerse solo en la zona durante 8 segundos o destruir
 * al rival otorga el punto de la ronda.
 */
public class KingOfTheHillMode implements GameMode {

    private static final double SECONDS_TO_CAPTURE = 8.0;

    private double p1CaptureSeconds = 0.0;
    private double p2CaptureSeconds = 0.0;

    @Override
    public GameModeType getType() {
        return GameModeType.KING_OF_THE_HILL;
    }

    @Override
    public void setupRound(GameWorld world) {
        p1CaptureSeconds = 0.0;
        p2CaptureSeconds = 0.0;

        GameSession session = world.getSession();
        Point zoneCenter = world.getMap().findRandomFreePosition(62.0, List.of(), 0);
        ControlZoneElement zone = new ControlZoneElement(zoneCenter.x, zoneCenter.y, 72.0);
        world.setControlZone(zone);

        Point p1Spawn = world.getMap().findRandomFreePosition(34.0, List.of(zoneCenter), 240.0);
        Point p2Spawn = world.getMap().findRandomFreePosition(34.0, List.of(zoneCenter, p1Spawn), 240.0);

        Tank t1 = new TankBuilder()
                .fromProfile(session.getPlayer1())
                .asBot(false)
                .atPosition(p1Spawn.x, p1Spawn.y)
                .facingAngle(0.0)
                .withEventBus(world.getEventBus())
                .build();

        boolean p2IsBot = session.getPlayer2().isBot();
        Tank t2 = new TankBuilder()
                .fromProfile(session.getPlayer2())
                .asBot(p2IsBot)
                .atPosition(p2Spawn.x, p2Spawn.y)
                .facingAngle(Math.PI)
                .withEventBus(world.getEventBus())
                .build();

        world.addTank(t1, null);
        world.addTank(t2, p2IsBot ? new HunterBotStrategy() : null);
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
            PvpClassicMode.resolveDuelEnd(world, t1, t2);
            return;
        }

        ControlZoneElement zone = world.getControlZone();
        if (zone == null) {
            return;
        }

        boolean t1In = zone.containsPoint(t1.getX(), t1.getY());
        boolean t2In = zone.containsPoint(t2.getX(), t2.getY());

        if (t1In && !t2In) {
            p1CaptureSeconds += deltaSeconds;
            zone.setCaptureState(t1.getBaseColor(), p1CaptureSeconds / SECONDS_TO_CAPTURE);
        } else if (t2In && !t1In) {
            p2CaptureSeconds += deltaSeconds;
            zone.setCaptureState(t2.getBaseColor(), p2CaptureSeconds / SECONDS_TO_CAPTURE);
        } else if (t1In && t2In) {
            // Disputada
            zone.setCaptureState(new Color(250, 204, 21), Math.max(p1CaptureSeconds, p2CaptureSeconds) / SECONDS_TO_CAPTURE);
        } else {
            zone.setCaptureState(new Color(148, 163, 184), Math.max(p1CaptureSeconds, p2CaptureSeconds) / SECONDS_TO_CAPTURE);
        }

        GameSession session = world.getSession();
        int targetRounds = session.getConfig().getTargetRoundsToWin();

        if (p1CaptureSeconds >= SECONDS_TO_CAPTURE) {
            session.addScoreToPlayer(1, 1);
            session.setLastRoundSummary("¡" + t1.getName() + " capturó la colina!");
            world.getEventBus().publish(GameEvent.of(
                    GameEventType.ZONE_PROGRESS, "Composite", ControlZoneElement.class.getSimpleName(),
                    t1.getName() + " completó la captura de la zona"
            ));
            if (session.getPlayer1Score() >= targetRounds) {
                session.setMatchWinnerName(t1.getName());
                world.finishMatch();
            } else {
                world.finishRound();
            }
        } else if (p2CaptureSeconds >= SECONDS_TO_CAPTURE) {
            session.addScoreToPlayer(2, 1);
            session.setLastRoundSummary("¡" + t2.getName() + " capturó la colina!");
            world.getEventBus().publish(GameEvent.of(
                    GameEventType.ZONE_PROGRESS, "Composite", ControlZoneElement.class.getSimpleName(),
                    t2.getName() + " completó la captura de la zona"
            ));
            if (session.getPlayer2Score() >= targetRounds) {
                session.setMatchWinnerName(t2.getName());
                world.finishMatch();
            } else {
                world.finishRound();
            }
        }
    }

    @Override
    public String getHudStatusText(GameWorld world) {
        int p1Pct = (int) Math.min(100, Math.round((p1CaptureSeconds / SECONDS_TO_CAPTURE) * 100));
        int p2Pct = (int) Math.min(100, Math.round((p2CaptureSeconds / SECONDS_TO_CAPTURE) * 100));
        return "Rey de la Colina · Zona: " + p1Pct + "% vs " + p2Pct + "%";
    }
}
