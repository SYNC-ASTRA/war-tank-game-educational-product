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
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Modo <b>Deathmatch (Todos contra Todos)</b> con hasta <b>10 bots</b> simultáneos, donde cada
 * tanque tiene un nombre y una combinación única de colores.
 *
 * <p>Todos los tanques tienen {@code teamId = 0} (FFA): luchan entre sí con respawn rápido (2.2s)
 * hasta que un competidor alcance la meta de bajas.
 */
public class DeathmatchMode implements GameMode {

    private static final double RESPAWN_DELAY_SECONDS = 2.2;

    // 10 combinaciones únicas y distinguibles de colores (Base, Cañón) + Nombre para cada bot
    private static final String[] BOT_NAMES = {
            "Viper", "Nova", "Titan", "Apex", "Ghost",
            "Blaze", "Frost", "Volt", "Fury", "Shadow"
    };

    private static final Color[][] BOT_PALETTE = {
            {new Color(239, 68, 68), new Color(250, 204, 21)},   // Rojo / Dorado
            {new Color(59, 130, 246), new Color(186, 230, 253)}, // Azul / Celeste
            {new Color(168, 85, 247), new Color(244, 114, 182)}, // Púrpura / Rosa
            {new Color(249, 115, 22), new Color(254, 240, 138)}, // Naranja / Amarillo
            {new Color(20, 184, 166), new Color(153, 246, 228)}, // Turquesa / Menta
            {new Color(236, 72, 153), new Color(251, 146, 60)},  // Magenta / Ámbar
            {new Color(132, 204, 22), new Color(22, 163, 74)},   // Lima / Esmeralda
            {new Color(234, 179, 8), new Color(220, 38, 38)},    // Oro / Carmesí
            {new Color(99, 102, 241), new Color(56, 189, 248)},  // Índigo / Cian
            {new Color(148, 163, 184), new Color(248, 113, 113)} // Acero / Coral
    };

    private final Map<Integer, Integer> killsByPlayerId = new HashMap<>();
    private final Map<Integer, String> namesByPlayerId = new HashMap<>();
    private final Map<Tank, Double> respawnTimers = new HashMap<>();
    private int targetKills = 6;

    @Override
    public GameModeType getType() {
        return GameModeType.DEATHMATCH;
    }

    @Override
    public void setupRound(GameWorld world) {
        killsByPlayerId.clear();
        namesByPlayerId.clear();
        respawnTimers.clear();

        GameSession session = world.getSession();
        int botCount = session.getConfig().getDeathmatchBotCount(); // 1..10
        this.targetKills = Math.max(5, session.getConfig().getTargetRoundsToWin() * 2);

        List<Point> occupied = new ArrayList<>();

        // Jugador 1 humano (FFA: teamId = 0)
        Point p1Pos = world.getMap().findRandomFreePosition(42.0, occupied, 120.0);
        occupied.add(p1Pos);
        Tank human = new TankBuilder()
                .fromProfile(session.getPlayer1())
                .withTeamId(0)
                .asBot(false)
                .atPosition(p1Pos.x, p1Pos.y)
                .facingAngle(0.0)
                .withEventBus(world.getEventBus())
                .build();
        world.addTank(human, null);
        killsByPlayerId.put(human.getPlayerId(), 0);
        namesByPlayerId.put(human.getPlayerId(), human.getName());

        boolean hard = session.getConfig().isHardAi();
        for (int i = 0; i < botCount; i++) {
            Point spawn = world.getMap().findRandomFreePosition(42.0, occupied, 120.0);
            occupied.add(spawn);

            int botId = 200 + i;
            String botName = BOT_NAMES[i % BOT_NAMES.length];
            Color[] colors = BOT_PALETTE[i % BOT_PALETTE.length];

            Tank bot = new TankBuilder()
                    .withPlayerId(botId)
                    .withTeamId(0) // Todos contra todos
                    .withName(botName)
                    .withColors(colors[0], colors[1])
                    .asBot(true)
                    .atPosition(spawn.x, spawn.y)
                    .facingAngle((Math.PI * 2.0 * i) / Math.max(1, botCount))
                    .withEventBus(world.getEventBus())
                    .build();

            TankAiStrategy ai = (hard || i % 2 == 0) ? new HunterBotStrategy() : new EasyBotStrategy();
            world.addTank(bot, ai);
            killsByPlayerId.put(botId, 0);
            namesByPlayerId.put(botId, botName);
        }
    }

    @Override
    public void update(GameWorld world, double deltaSeconds) {
        GameSession session = world.getSession();
        List<Tank> snapshot = new ArrayList<>(world.getTanks());

        for (Tank tank : snapshot) {
            if (!tank.isAlive()) {
                if (!respawnTimers.containsKey(tank)) {
                    // Registrar baja al atacante una única vez al morir el tanque
                    Tank killer = tank.getLastAttacker();
                    if (killer != null && killer != tank) {
                        int newKills = killsByPlayerId.getOrDefault(killer.getPlayerId(), 0) + 1;
                        killsByPlayerId.put(killer.getPlayerId(), newKills);
                        if (killer.getPlayerId() == 1) {
                            session.addScoreToPlayer(1, 1);
                        }
                        world.getEventBus().publish(GameEvent.of(
                                GameEventType.SCORE_UPDATED,
                                "Strategy",
                                DeathmatchMode.class.getSimpleName(),
                                killer.getName() + " eliminó a " + tank.getName() + " (" + newKills + "/" + targetKills + ")"
                        ));
                        if (newKills >= targetKills) {
                            session.setMatchWinnerName(killer.getName() + " (" + newKills + " bajas)");
                            session.setDrawMatch(false);
                            world.finishMatch();
                            return;
                        }
                    }
                    respawnTimers.put(tank, RESPAWN_DELAY_SECONDS);
                } else {
                    double rem = respawnTimers.get(tank) - deltaSeconds;
                    if (rem <= 0.0) {
                        respawnTimers.remove(tank);
                        respawnFfaTank(world, tank);
                    } else {
                        respawnTimers.put(tank, rem);
                    }
                }
            }
        }
    }

    private void respawnFfaTank(GameWorld world, Tank deadTank) {
        List<Point> avoid = new ArrayList<>();
        for (Tank other : world.getTanks()) {
            if (other.isAlive()) {
                avoid.add(new Point((int) other.getX(), (int) other.getY()));
            }
        }
        Point spawn = world.getMap().findRandomFreePosition(42.0, avoid, 160.0);
        Tank reborn = new TankBuilder()
                .withPlayerId(deadTank.getPlayerId())
                .withTeamId(0)
                .withName(deadTank.getName())
                .withColors(deadTank.getBaseColor(), deadTank.getCannonColor())
                .asBot(deadTank.isBot())
                .atPosition(spawn.x, spawn.y)
                .facingAngle(Math.random() * Math.PI * 2.0)
                .withEventBus(world.getEventBus())
                .build();

        TankAiStrategy ai = deadTank.isBot()
                ? (world.getSession().getConfig().isHardAi() ? new HunterBotStrategy() : new EasyBotStrategy())
                : null;
        world.replaceTank(deadTank, reborn, ai);
    }

    @Override
    public String getHudStatusText(GameWorld world) {
        int leaderId = -1;
        int leaderKills = -1;
        for (Map.Entry<Integer, Integer> e : killsByPlayerId.entrySet()) {
            if (e.getValue() > leaderKills) {
                leaderKills = e.getValue();
                leaderId = e.getKey();
            }
        }
        String leaderName = namesByPlayerId.getOrDefault(leaderId, "-");
        return "Deathmatch (" + (world.getTanks().size() - 1) + " Bots) · Líder: "
                + leaderName + " (" + Math.max(0, leaderKills) + "/" + targetKills + ")";
    }

    public int getKillsFor(int playerId) {
        return killsByPlayerId.getOrDefault(playerId, 0);
    }
}
