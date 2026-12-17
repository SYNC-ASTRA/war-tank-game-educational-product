package com.syncastra.patterns.gamemode;

import com.syncastra.core.GameSession;
import com.syncastra.core.GameWorld;
import com.syncastra.domain.Tank;
import com.syncastra.patterns.builder.TankBuilder;
import com.syncastra.patterns.composite.FlagElement;
import com.syncastra.patterns.composite.TeamSafeZoneElement;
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
 * Modo <b>Captura la Bandera (3 vs 3 · Rojo vs Azul)</b> con franjas laterales de curación,
 * contador inicial de 5 segundos y regeneración de 10 segundos.
 *
 * <p><b>Diferencia clave frente a 5 vs 5:</b> En CTF dentro de la franja lateral <b>sí se puede
 * disparar y recibir daño</b> una vez abierta la barrera inicial, permitiendo defender e invadir
 * la base enemiga. Si el portador de la bandera es destruido, la bandera cae en ese punto exacto
 * para que sus aliados puedan retomarla rápidamente.
 */
public class CaptureTheFlagMode implements GameMode {

    public static final double RESPAWN_DELAY_SECONDS = 10.0;
    private static final int SAFE_STRIP_WIDTH = 144;
    private static final double GATE_COUNTDOWN_SECONDS = 5.0;
    private static final double HEAL_HP_PER_SECOND = 20.0;

    private static final Color RED_TEAM_COLOR = new Color(239, 68, 68);
    private static final Color BLUE_TEAM_COLOR = new Color(56, 189, 248);

    private TeamSafeZoneElement redZone;
    private TeamSafeZoneElement blueZone;
    private FlagElement redFlag;
    private FlagElement blueFlag;
    private final Map<Tank, Double> respawnTimers = new HashMap<>();
    private final Map<Tank, Double> healAccumulators = new HashMap<>();

    @Override
    public GameModeType getType() {
        return GameModeType.CAPTURE_THE_FLAG;
    }

    @Override
    public void setupRound(GameWorld world) {
        respawnTimers.clear();
        healAccumulators.clear();
        GameSession session = world.getSession();

        int mapW = world.getMap().getWidth();
        int mapH = world.getMap().getHeight();

        // Despejar muros internos en las dos franjas verticales laterales
        world.getMap().clearSideSpawnStrips(SAFE_STRIP_WIDTH);

        // Franjas laterales con curación y contador inicial de 5s, pero permitiendo combate (blocksCombat = false)
        redZone = new TeamSafeZoneElement(
                1, RED_TEAM_COLOR,
                20, SAFE_STRIP_WIDTH, 20, mapH - 20,
                SAFE_STRIP_WIDTH, GATE_COUNTDOWN_SECONDS, false
        );
        blueZone = new TeamSafeZoneElement(
                2, BLUE_TEAM_COLOR,
                mapW - SAFE_STRIP_WIDTH, mapW - 20, 20, mapH - 20,
                mapW - SAFE_STRIP_WIDTH, GATE_COUNTDOWN_SECONDS, false
        );
        world.getMap().addDynamicElement(redZone);
        world.getMap().addDynamicElement(blueZone);

        // Banderas en el centro vertical de cada franja lateral
        redFlag = new FlagElement(1, RED_TEAM_COLOR, 76, mapH / 2.0);
        blueFlag = new FlagElement(2, BLUE_TEAM_COLOR, mapW - 76, mapH / 2.0);
        world.getMap().addDynamicElement(redFlag);
        world.getMap().addDynamicElement(blueFlag);

        boolean hardAi = session.getConfig().isHardAi();
        int redX = 76;
        int blueX = mapW - 76;
        double[] slotsY = {150.0, mapH / 2.0, mapH - 150.0};

        // Equipo Rojo (Team 1): Jugador 1 + 2 aliados IA en la franja izquierda
        Tank p1 = new TankBuilder()
                .fromProfile(session.getPlayer1())
                .withTeamId(1)
                .asBot(false)
                .atPosition(redX, slotsY[1])
                .facingAngle(0.0)
                .withEventBus(world.getEventBus())
                .build();
        world.addTank(p1, null);

        int[] allySlots = {0, 2};
        for (int i = 0; i < 2; i++) {
            Tank ally = new TankBuilder()
                    .withPlayerId(11 + i)
                    .withTeamId(1)
                    .withName("Rojo #" + (i + 2))
                    .withColors(new Color(220, 38, 38), new Color(251, 146, 60))
                    .asBot(true)
                    .atPosition(redX, slotsY[allySlots[i]])
                    .facingAngle(0.0)
                    .withEventBus(world.getEventBus())
                    .build();
            world.addTank(ally, createAi(hardAi));
        }

        // Equipo Azul (Team 2): 3 bots azules en la franja derecha
        for (int i = 0; i < 3; i++) {
            Tank enemy = new TankBuilder()
                    .withPlayerId(21 + i)
                    .withTeamId(2)
                    .withName("Azul #" + (i + 1))
                    .withColors(new Color(37, 99, 235), new Color(56, 189, 248))
                    .asBot(true)
                    .atPosition(blueX, slotsY[i])
                    .facingAngle(Math.PI)
                    .withEventBus(world.getEventBus())
                    .build();
            world.addTank(enemy, createAi(hardAi));
        }
    }

    @Override
    public void update(GameWorld world, double deltaSeconds) {
        if (redZone != null) {
            redZone.update(deltaSeconds);
        }
        if (blueZone != null) {
            blueZone.update(deltaSeconds);
        }
        if (redFlag == null || blueFlag == null) {
            return;
        }
        // Si el portador murió, FlagElement.update() deja caer la bandera justo en su última posición
        redFlag.update();
        blueFlag.update();

        GameSession session = world.getSession();
        int targetCaptures = session.getConfig().getTargetRoundsToWin();

        List<Tank> snapshot = new ArrayList<>(world.getTanks());
        for (Tank tank : snapshot) {
            if (!tank.isAlive()) {
                double remaining = respawnTimers.getOrDefault(tank, RESPAWN_DELAY_SECONDS) - deltaSeconds;
                if (remaining <= 0.0) {
                    respawnTimers.remove(tank);
                    healAccumulators.remove(tank);
                    respawnCtfTank(world, tank);
                } else {
                    respawnTimers.put(tank, remaining);
                }
                continue;
            }

            // Curación en su propia franja lateral
            if (world.getMap().isTankInOwnSafeZone(tank)
                    && tank.getBaseState().getCurrentHealth() < tank.getBaseState().getMaxHealth()) {
                double acc = healAccumulators.getOrDefault(tank, 0.0) + HEAL_HP_PER_SECOND * deltaSeconds;
                int wholeHp = (int) acc;
                if (wholeHp >= 1) {
                    tank.heal(wholeHp);
                    acc -= wholeHp;
                }
                healAccumulators.put(tank, acc);
            }

            if (tank.getTeamId() == 1) {
                if (!redFlag.isAtHome() && !redFlag.isCarried() && redFlag.isTankNearFlag(tank)) {
                    redFlag.returnHome();
                    publishCtfEvent(world, tank.getName() + " devolvió la bandera ROJA a base");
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
                if (!blueFlag.isAtHome() && !blueFlag.isCarried() && blueFlag.isTankNearFlag(tank)) {
                    blueFlag.returnHome();
                    publishCtfEvent(world, tank.getName() + " devolvió la bandera AZUL a base");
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
        if (redZone != null && redZone.isGateClosed()) {
            return new Point((int) bot.getX(), (int) bot.getY());
        }
        if (redFlag == null || blueFlag == null) {
            return null;
        }
        FlagElement ownFlag = bot.getTeamId() == 1 ? redFlag : blueFlag;
        FlagElement enemyFlag = bot.getTeamId() == 1 ? blueFlag : redFlag;

        if (enemyFlag.getCarrier() == bot) {
            return new Point((int) ownFlag.getHomeX(), (int) ownFlag.getHomeY());
        }
        // Prioridad alta: si la bandera enemiga cayó en el suelo tras caer un aliado, retomarla rápido
        if (!enemyFlag.isAtHome() && !enemyFlag.isCarried()) {
            return new Point((int) enemyFlag.getCurrentX(), (int) enemyFlag.getCurrentY());
        }
        if (!ownFlag.isAtHome() && !ownFlag.isCarried()) {
            return new Point((int) ownFlag.getCurrentX(), (int) ownFlag.getCurrentY());
        }
        if (!enemyFlag.isCarried()) {
            return new Point((int) enemyFlag.getCurrentX(), (int) enemyFlag.getCurrentY());
        }
        if (ownFlag.isCarried() && ownFlag.getCarrier() != null) {
            return new Point((int) ownFlag.getCarrier().getX(), (int) ownFlag.getCarrier().getY());
        }
        return null;
    }

    @Override
    public double getGateCountdownSeconds() {
        return redZone != null ? redZone.getGateSecondsRemaining() : 0.0;
    }

    @Override
    public String getHudStatusText(GameWorld world) {
        if (redZone != null && redZone.isGateClosed()) {
            return "CTF · Barrera se abre en " + (int) Math.ceil(redZone.getGateSecondsRemaining()) + "s";
        }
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

    private void respawnCtfTank(GameWorld world, Tank deadTank) {
        // Reaparecer estrictamente dentro de su propia franja lateral en un punto libre de otros tanques
        Point spawn = world.findSafeRespawnPoint(deadTank.getTeamId(), true);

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

    public double getRespawnRemainingFor(Tank tank) {
        return respawnTimers.getOrDefault(tank, 0.0);
    }

    public FlagElement getRedFlag() { return redFlag; }
    public FlagElement getBlueFlag() { return blueFlag; }
    public boolean isGateClosed() { return redZone != null && redZone.isGateClosed(); }
}
