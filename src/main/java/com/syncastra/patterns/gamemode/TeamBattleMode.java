package com.syncastra.patterns.gamemode;

import com.syncastra.core.GameSession;
import com.syncastra.core.GameWorld;
import com.syncastra.domain.Tank;
import com.syncastra.patterns.builder.TankBuilder;
import com.syncastra.patterns.composite.TeamSafeZoneElement;
import com.syncastra.patterns.observer.GameEvent;
import com.syncastra.patterns.observer.GameEventType;
import com.syncastra.patterns.strategy.ai.EasyBotStrategy;
import com.syncastra.patterns.strategy.ai.HunterBotStrategy;
import com.syncastra.patterns.strategy.ai.TankAiStrategy;

import java.awt.Color;
import java.awt.Point;
import java.util.HashMap;
import java.util.Map;

/**
 * Modo <b>Batalla por Equipos 5 vs 5 (Rojo vs Azul)</b> con <b>Franjas Laterales Seguras</b>
 * y <b>Cuenta Regresiva de Barrera (5s)</b>.
 *
 * <p><b>Mecánicas:</b>
 * <ul>
 *   <li>Franja Roja a la izquierda y Franja Azul a la derecha: los 5 tanques de cada equipo
 *       aparecen ordenados dentro de su franja correspondiente.</li>
 *   <li>Contador inicial de 5 segundos: las líneas verticales bloquean el paso y se desvanecen al llegar a 0.</li>
 *   <li>Zona Segura permanente: dentro de su propia franja los tanques regeneran salud (+24 HP/s) y
 *       no pueden recibir ni disparar daño hasta salir al campo de batalla.</li>
 * </ul>
 */
public class TeamBattleMode implements GameMode {

    private static final int SAFE_STRIP_WIDTH = 144;
    private static final double GATE_COUNTDOWN_SECONDS = 5.0;
    private static final double HEAL_HP_PER_SECOND = 24.0;
    public static final double MAX_SAFE_STAY_SECONDS = 6.0; // Tras 6s dentro de la franja comienza daño progresivo anti-campeo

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

    private TeamSafeZoneElement redSafeZone;
    private TeamSafeZoneElement blueSafeZone;
    private final Map<Tank, Double> healAccumulators = new HashMap<>();
    private final Map<Tank, Double> zoneStaySeconds = new HashMap<>();
    private final Map<Tank, Double> campDamageAccumulators = new HashMap<>();

    @Override
    public GameModeType getType() {
        return GameModeType.TEAM_BATTLE;
    }

    @Override
    public void setupRound(GameWorld world) {
        healAccumulators.clear();
        zoneStaySeconds.clear();
        campDamageAccumulators.clear();
        GameSession session = world.getSession();
        boolean hard = session.getConfig().isHardAi();

        int mapW = world.getMap().getWidth();
        int mapH = world.getMap().getHeight();

        // Despejar muros internos en las dos franjas verticales laterales (conservando el laberinto central)
        world.getMap().clearSideSpawnStrips(SAFE_STRIP_WIDTH);

        // Agregar las 2 zonas seguras al Composite del mapa con barrera inicial de 5 segundos
        redSafeZone = new TeamSafeZoneElement(
                1, new Color(239, 68, 68),
                20, SAFE_STRIP_WIDTH, 20, mapH - 20,
                SAFE_STRIP_WIDTH, GATE_COUNTDOWN_SECONDS
        );
        blueSafeZone = new TeamSafeZoneElement(
                2, new Color(56, 189, 248),
                mapW - SAFE_STRIP_WIDTH, mapW - 20, 20, mapH - 20,
                mapW - SAFE_STRIP_WIDTH, GATE_COUNTDOWN_SECONDS
        );
        world.getMap().addDynamicElement(redSafeZone);
        world.getMap().addDynamicElement(blueSafeZone);

        // Posiciones ordenadas verticalmente dentro de cada franja segura (5 por lado)
        int redX = 76;
        int blueX = mapW - 76;
        double topY = 92.0;
        double spacingY = (mapH - 184.0) / 4.0;

        // --- EQUIPO ROJO (5 tanques en la franja izquierda) ---
        Tank player1 = new TankBuilder()
                .fromProfile(session.getPlayer1())
                .withTeamId(1)
                .withColors(new Color(239, 68, 68), session.getPlayer1().getCannonColor())
                .asBot(false)
                .atPosition(redX, topY + spacingY * 2) // Centro de la franja roja
                .facingAngle(0.0)
                .withEventBus(world.getEventBus())
                .build();
        world.addTank(player1, null);

        int[] redSlots = {0, 1, 3, 4};
        for (int i = 0; i < 4; i++) {
            Color[] colors = RED_SHADES[i % RED_SHADES.length];
            Tank redBot = new TankBuilder()
                    .withPlayerId(300 + i)
                    .withTeamId(1)
                    .withName("Rojo #" + (i + 2))
                    .withColors(colors[0], colors[1])
                    .asBot(true)
                    .atPosition(redX, topY + spacingY * redSlots[i])
                    .facingAngle(0.0)
                    .withEventBus(world.getEventBus())
                    .build();
            world.addTank(redBot, createAi(hard, i));
        }

        // --- EQUIPO AZUL (5 tanques en la franja derecha) ---
        for (int i = 0; i < 5; i++) {
            Color[] colors = BLUE_SHADES[i % BLUE_SHADES.length];
            Tank blueBot = new TankBuilder()
                    .withPlayerId(400 + i)
                    .withTeamId(2)
                    .withName("Azul #" + (i + 1))
                    .withColors(colors[0], colors[1])
                    .asBot(true)
                    .atPosition(blueX, topY + spacingY * i)
                    .facingAngle(Math.PI)
                    .withEventBus(world.getEventBus())
                    .build();
            world.addTank(blueBot, createAi(hard, i));
        }
    }

    @Override
    public void update(GameWorld world, double deltaSeconds) {
        if (redSafeZone != null) {
            redSafeZone.update(deltaSeconds);
        }
        if (blueSafeZone != null) {
            blueSafeZone.update(deltaSeconds);
        }

        // Curación dentro de la franja segura y daño progresivo anti-campeo si se queda > 6 segundos
        boolean gateOpen = !isGateClosed();
        for (Tank tank : world.getTanks()) {
            if (!tank.isAlive()) {
                continue;
            }
            if (world.getMap().isTankInOwnSafeZone(tank)) {
                double stay = gateOpen ? (zoneStaySeconds.getOrDefault(tank, 0.0) + deltaSeconds) : 0.0;
                zoneStaySeconds.put(tank, stay);

                if (stay <= MAX_SAFE_STAY_SECONDS) {
                    // Curación permitida durante los primeros 6 segundos dentro de la franja
                    if (tank.getBaseState().getCurrentHealth() < tank.getBaseState().getMaxHealth()) {
                        double acc = healAccumulators.getOrDefault(tank, 0.0) + HEAL_HP_PER_SECOND * deltaSeconds;
                        int wholeHp = (int) acc;
                        if (wholeHp >= 1) {
                            tank.heal(wholeHp);
                            acc -= wholeHp;
                        }
                        healAccumulators.put(tank, acc);
                    }
                } else {
                    // Penalización anti-campeo: deja de curar y aplica daño progresivo creciente
                    double overtime = stay - MAX_SAFE_STAY_SECONDS;
                    double dps = 12.0 + overtime * 9.0;
                    double dmgAcc = campDamageAccumulators.getOrDefault(tank, 0.0) + dps * deltaSeconds;
                    int wholeDmg = (int) dmgAcc;
                    if (wholeDmg >= 1) {
                        tank.takeDamage(wholeDmg);
                        dmgAcc -= wholeDmg;
                    }
                    campDamageAccumulators.put(tank, dmgAcc);
                }
            } else {
                // Al salir de la franja se reinicia el contador de permanencia
                zoneStaySeconds.put(tank, 0.0);
                campDamageAccumulators.put(tank, 0.0);
            }
        }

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
    public Point getBotObjectiveFor(Tank bot, GameWorld world) {
        if (redSafeZone != null && redSafeZone.isGateClosed()) {
            // Mientras el contador no llegue a 0, esperar dentro de su franja sin empujar la barrera
            return new Point((int) bot.getX(), (int) bot.getY());
        }
        // Si el bot lleva más de 4s en su franja, obligarlo a salir para evitar el daño progresivo anti-campeo
        double stay = zoneStaySeconds.getOrDefault(bot, 0.0);
        if (stay > 4.0) {
            return new Point(world.getMap().getWidth() / 2, world.getMap().getHeight() / 2);
        }
        // Si el bot tiene poca vida (< 35%) y aún no se excede en zona, retirarse tácticamente a curarse
        double hpRatio = (double) bot.getBaseState().getCurrentHealth() / bot.getBaseState().getMaxHealth();
        TeamSafeZoneElement ownZone = world.getMap().getTeamSafeZone(bot.getTeamId());
        if (ownZone != null && hpRatio < 0.35 && stay < 3.0) {
            return new Point((int) ownZone.getCenterX(), (int) ownZone.getCenterY());
        }
        return null;
    }

    @Override
    public double getGateCountdownSeconds() {
        return getGateSecondsRemaining();
    }

    @Override
    public String getHudStatusText(GameWorld world) {
        if (redSafeZone != null && redSafeZone.isGateClosed()) {
            int secs = (int) Math.ceil(redSafeZone.getGateSecondsRemaining());
            return "5v5 · Preparándose... Barrera se abre en " + secs + "s";
        }
        GameSession s = world.getSession();
        long redAlive = world.getTanks().stream().filter(t -> t.getTeamId() == 1 && t.isAlive()).count();
        long blueAlive = world.getTanks().stream().filter(t -> t.getTeamId() == 2 && t.isAlive()).count();
        String campWarning = "";
        if (!world.getTanks().isEmpty()) {
            double p1Stay = zoneStaySeconds.getOrDefault(world.getTanks().get(0), 0.0);
            if (p1Stay > MAX_SAFE_STAY_SECONDS) {
                campWarning = " · ¡SAL DE LA FRANJA (DAÑO)!";
            } else if (p1Stay > 3.5) {
                int left = (int) Math.ceil(MAX_SAFE_STAY_SECONDS - p1Stay);
                campWarning = " · Sal de la franja en " + left + "s";
            }
        }
        return "5v5 · Rojo " + redAlive + "/5 (" + s.getPlayer1Score() + " pts) vs Azul "
                + blueAlive + "/5 (" + s.getPlayer2Score() + " pts)" + campWarning;
    }

    public boolean isGateClosed() {
        return redSafeZone != null && redSafeZone.isGateClosed();
    }

    public double getGateSecondsRemaining() {
        return redSafeZone != null ? redSafeZone.getGateSecondsRemaining() : 0.0;
    }

    private TankAiStrategy createAi(boolean hard, int index) {
        return (hard || index % 2 == 0) ? new HunterBotStrategy() : new EasyBotStrategy();
    }
}
