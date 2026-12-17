package com.syncastra.patterns.gamemode;

import com.syncastra.core.GameSession;
import com.syncastra.core.GameWorld;
import com.syncastra.domain.Tank;
import com.syncastra.patterns.builder.TankBuilder;
import com.syncastra.patterns.composite.FlagElement;
import com.syncastra.patterns.observer.GameEvent;
import com.syncastra.patterns.observer.GameEventType;
import com.syncastra.patterns.strategy.ai.EasyBotStrategy;
import com.syncastra.patterns.strategy.ai.HunterBotStrategy;
import com.syncastra.patterns.strategy.ai.TankAiStrategy;

import java.awt.Color;
import java.awt.Point;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Modo <b>Captura la Bandera (3 vs 3 · Rojo vs Azul)</b>.
 *
 * <p>Coloca dos {@link FlagElement} (hojas del patrón Composite) en extremos opuestos del mapa.
 * Los equipos deben robar la bandera rival y llevarla hasta su propia base; los tanques destruidos
 * tardan <b>10 segundos</b> en reaparecer para dar ventana táctica real de captura al equipo rival.
 */
public class CaptureTheFlagMode implements GameMode {

    public static final double RESPAWN_DELAY_SECONDS = 10.0;
    private static final Color RED_TEAM_COLOR = new Color(239, 68, 68);
    private static final Color BLUE_TEAM_COLOR = new Color(56, 189, 248);

    private FlagElement redFlag;
    private FlagElement blueFlag;
    private final Map<Tank, Double> respawnTimers = new HashMap<>();

    @Override
    public GameModeType getType() {
        return GameModeType.CAPTURE_THE_FLAG;
    }

    @Override
    public void setupRound(GameWorld world) {
        respawnTimers.clear();
        GameSession session = world.getSession();

        Point redBase = findSideSpawn(world, true, List.of());
        Point blueBase = findSideSpawn(world, false, List.of(redBase));

        redFlag = new FlagElement(1, RED_TEAM_COLOR, redBase.x, redBase.y);
        blueFlag = new FlagElement(2, BLUE_TEAM_COLOR, blueBase.x, blueBase.y);
        world.getMap().addDynamicElement(redFlag);
        world.getMap().addDynamicElement(blueFlag);

        List<Point> used = new ArrayList<>();
        used.add(redBase);
        used.add(blueBase);

        boolean hardAi = session.getConfig().isHardAi();

        // Equipo Rojo (Team 1): Jugador 1 + 2 aliados IA
        Point p1Pos = findNearPoint(world, redBase, used);
        used.add(p1Pos);
        Tank p1 = new TankBuilder()
                .fromProfile(session.getPlayer1())
                .withTeamId(1)
                .asBot(false)
                .atPosition(p1Pos.x, p1Pos.y)
                .facingAngle(0.0)
                .withEventBus(world.getEventBus())
                .build();
        world.addTank(p1, null);

        for (int i = 1; i <= 2; i++) {
            Point pos = findNearPoint(world, redBase, used);
            used.add(pos);
            Tank ally = new TankBuilder()
                    .withPlayerId(10 + i)
                    .withTeamId(1)
                    .withName("Rojo #" + i)
                    .withColors(new Color(220, 38, 38), new Color(251, 146, 60))
                    .asBot(true)
                    .atPosition(pos.x, pos.y)
                    .facingAngle(0.0)
                    .withEventBus(world.getEventBus())
                    .build();
            world.addTank(ally, createAi(hardAi));
        }

        // Equipo Azul (Team 2): 3 bots azules
        for (int i = 1; i <= 3; i++) {
            Point pos = findNearPoint(world, blueBase, used);
            used.add(pos);
            Tank enemy = new TankBuilder()
                    .withPlayerId(20 + i)
                    .withTeamId(2)
                    .withName("Azul #" + i)
                    .withColors(new Color(37, 99, 235), new Color(56, 189, 248))
                    .asBot(true)
                    .atPosition(pos.x, pos.y)
                    .facingAngle(Math.PI)
                    .withEventBus(world.getEventBus())
                    .build();
            world.addTank(enemy, createAi(hardAi));
        }
    }

    @Override
    public void update(GameWorld world, double deltaSeconds) {
        if (redFlag == null || blueFlag == null) {
            return;
        }
        redFlag.update();
        blueFlag.update();

        GameSession session = world.getSession();
        int targetCaptures = session.getConfig().getTargetRoundsToWin();

        // Gestionar recogidas, devoluciones, capturas y respawns
        List<Tank> snapshot = new ArrayList<>(world.getTanks());
        for (Tank tank : snapshot) {
            if (!tank.isAlive()) {
                double remaining = respawnTimers.getOrDefault(tank, RESPAWN_DELAY_SECONDS) - deltaSeconds;
                if (remaining <= 0.0) {
                    respawnTimers.remove(tank);
                    respawnCtfTank(world, tank);
                } else {
                    respawnTimers.put(tank, remaining);
                }
                continue;
            }

            if (tank.getTeamId() == 1) {
                // Equipo Rojo: devolver bandera roja caída, robar bandera azul o anotar en base roja
                if (!redFlag.isAtHome() && !redFlag.isCarried() && redFlag.isTankNearFlag(tank)) {
                    redFlag.returnHome();
                }
                if (!blueFlag.isCarried() && blueFlag.isTankNearFlag(tank)) {
                    blueFlag.pickUp(tank);
                    publishCtfEvent(world, tank.getName() + " tomó la bandera AZUL");
                }
                if (blueFlag.getCarrier() == tank && redFlag.isTankInHomeBase(tank)) {
                    blueFlag.returnHome();
                    session.addScoreToPlayer(1, 1);
                    session.setLastRoundSummary("¡Equipo Rojo capturó la bandera azul!");
                    publishCtfEvent(world, "¡CAPTURA ROJA! (" + session.getPlayer1Score() + "/" + targetCaptures + ")");
                    if (session.getPlayer1Score() >= targetCaptures) {
                        session.setMatchWinnerName("Equipo Rojo (" + session.getPlayer1().getName() + ")");
                        world.finishMatch();
                        return;
                    }
                }
            } else if (tank.getTeamId() == 2) {
                // Equipo Azul: devolver bandera azul caída, robar bandera roja o anotar en base azul
                if (!blueFlag.isAtHome() && !blueFlag.isCarried() && blueFlag.isTankNearFlag(tank)) {
                    blueFlag.returnHome();
                }
                if (!redFlag.isCarried() && redFlag.isTankNearFlag(tank)) {
                    redFlag.pickUp(tank);
                    publishCtfEvent(world, tank.getName() + " tomó la bandera ROJA");
                }
                if (redFlag.getCarrier() == tank && blueFlag.isTankInHomeBase(tank)) {
                    redFlag.returnHome();
                    session.addScoreToPlayer(2, 1);
                    session.setLastRoundSummary("¡Equipo Azul capturó la bandera roja!");
                    publishCtfEvent(world, "¡CAPTURA AZUL! (" + session.getPlayer2Score() + "/" + targetCaptures + ")");
                    if (session.getPlayer2Score() >= targetCaptures) {
                        session.setMatchWinnerName("Equipo Azul");
                        world.finishMatch();
                        return;
                    }
                }
            }
        }
    }

    @Override
    public Point getBotObjectiveFor(Tank bot, GameWorld world) {
        if (redFlag == null || blueFlag == null) {
            return null;
        }
        FlagElement ownFlag = bot.getTeamId() == 1 ? redFlag : blueFlag;
        FlagElement enemyFlag = bot.getTeamId() == 1 ? blueFlag : redFlag;

        // Si este bot lleva la bandera enemiga -> regresar rápido a su base
        if (enemyFlag.getCarrier() == bot) {
            return new Point((int) ownFlag.getHomeX(), (int) ownFlag.getHomeY());
        }
        // Si nuestra bandera está caída en el suelo -> recuperarla
        if (!ownFlag.isAtHome() && !ownFlag.isCarried()) {
            return new Point((int) ownFlag.getCurrentX(), (int) ownFlag.getCurrentY());
        }
        // Si nadie lleva la bandera enemiga -> ir por ella
        if (!enemyFlag.isCarried()) {
            return new Point((int) enemyFlag.getCurrentX(), (int) enemyFlag.getCurrentY());
        }
        // Si un enemigo lleva nuestra bandera -> interceptarlo
        if (ownFlag.isCarried() && ownFlag.getCarrier() != null) {
            return new Point((int) ownFlag.getCarrier().getX(), (int) ownFlag.getCarrier().getY());
        }
        return null;
    }

    @Override
    public String getHudStatusText(GameWorld world) {
        GameSession s = world.getSession();
        String respawnNote = "";
        for (Map.Entry<Tank, Double> entry : respawnTimers.entrySet()) {
            if (!entry.getKey().isBot()) {
                respawnNote = " · Reapareces en " + (int) Math.ceil(entry.getValue()) + "s";
                break;
            }
        }
        return "CTF · Rojo " + s.getPlayer1Score() + " - " + s.getPlayer2Score()
                + " Azul (Meta: " + s.getConfig().getTargetRoundsToWin() + ")" + respawnNote;
    }

    public double getRespawnRemainingFor(Tank tank) {
        return respawnTimers.getOrDefault(tank, 0.0);
    }

    private void respawnCtfTank(GameWorld world, Tank deadTank) {
        Point home = deadTank.getTeamId() == 1
                ? new Point((int) redFlag.getHomeX(), (int) redFlag.getHomeY())
                : new Point((int) blueFlag.getHomeX(), (int) blueFlag.getHomeY());
        Point spawn = findNearPoint(world, home, List.of());

        Tank reborn = new TankBuilder()
                .withPlayerId(deadTank.getPlayerId())
                .withTeamId(deadTank.getTeamId())
                .withName(deadTank.getName())
                .withColors(deadTank.getBaseColor(), deadTank.getCannonColor())
                .asBot(deadTank.isBot())
                .atPosition(spawn.x, spawn.y)
                .facingAngle(deadTank.getTeamId() == 1 ? 0.0 : Math.PI)
                .withEventBus(world.getEventBus())
                .build();

        TankAiStrategy ai = deadTank.isBot() ? createAi(world.getSession().getConfig().isHardAi()) : null;
        world.replaceTank(deadTank, reborn, ai);
    }

    private void publishCtfEvent(GameWorld world, String message) {
        world.getEventBus().publish(GameEvent.of(
                GameEventType.ZONE_PROGRESS,
                "Composite",
                FlagElement.class.getSimpleName(),
                message
        ));
    }

    private TankAiStrategy createAi(boolean hard) {
        return hard ? new HunterBotStrategy() : new EasyBotStrategy();
    }

    private Point findSideSpawn(GameWorld world, boolean leftSide, List<Point> avoid) {
        int w = world.getMap().getWidth();
        int h = world.getMap().getHeight();
        int minX = leftSide ? 70 : (int) (w * 0.72);
        int maxX = leftSide ? (int) (w * 0.28) : (w - 70);

        for (int py = 90; py < h - 90; py += 24) {
            for (int px = minX; px <= maxX; px += 24) {
                if (!world.getMap().collidesWithCircle(px, py, 46.0)) {
                    Point candidate = new Point(px, py);
                    boolean ok = true;
                    for (Point other : avoid) {
                        if (other.distance(candidate) < 420.0) {
                            ok = false;
                            break;
                        }
                    }
                    if (ok) {
                        return candidate;
                    }
                }
            }
        }
        return world.getMap().findRandomFreePosition(44.0, avoid, 350.0);
    }

    private Point findNearPoint(GameWorld world, Point anchor, List<Point> used) {
        for (int radius = 50; radius <= 220; radius += 30) {
            for (int i = 0; i < 12; i++) {
                double a = (2.0 * Math.PI * i) / 12.0;
                int px = (int) Math.round(anchor.x + Math.cos(a) * radius);
                int py = (int) Math.round(anchor.y + Math.sin(a) * radius);
                if (world.getMap().collidesWithCircle(px, py, 42.0)) {
                    continue;
                }
                boolean clash = false;
                for (Point u : used) {
                    if (u.distance(px, py) < 68.0) {
                        clash = true;
                        break;
                    }
                }
                if (!clash) {
                    return new Point(px, py);
                }
            }
        }
        return world.getMap().findRandomFreePosition(42.0, used, 80.0);
    }

    public FlagElement getRedFlag() { return redFlag; }
    public FlagElement getBlueFlag() { return blueFlag; }
}
