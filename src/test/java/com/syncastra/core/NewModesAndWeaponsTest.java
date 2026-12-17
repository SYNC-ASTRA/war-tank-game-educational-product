package com.syncastra.core;

import com.syncastra.domain.SmokeParticle;
import com.syncastra.domain.Tank;
import com.syncastra.patterns.builder.TankBuilder;
import com.syncastra.patterns.command.FireCommand;
import com.syncastra.patterns.command.TankCommand;
import com.syncastra.patterns.composite.DestructibleWallElement;
import com.syncastra.patterns.composite.GameMap;
import com.syncastra.patterns.composite.MapTheme;
import com.syncastra.patterns.gamemode.CaptureTheFlagMode;
import com.syncastra.patterns.gamemode.GameModeType;
import com.syncastra.patterns.gamemode.TeamBattleMode;
import com.syncastra.patterns.observer.GameEventBus;
import com.syncastra.patterns.strategy.ai.HunterBotStrategy;
import com.syncastra.patterns.strategy.projectile.HomingRocket;
import com.syncastra.patterns.strategy.projectile.StandardBullet;
import org.junit.jupiter.api.Test;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Pruebas unitarias para el humo del motor, el Cohete Perseguidor bicolor,
 * la IA destructora de cajas y los modos Deathmatch (10 bots), 5v5 y Captura la Bandera.
 */
class NewModesAndWeaponsTest {

    @Test
    void homingRocketLocksNearestEnemyAndEmitsDualColorTargetSmoke() {
        BufferedImage img = new BufferedImage(500, 500, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, 500, 500);
        g.dispose();
        GameMap map = new GameMap(img, new Random(1));

        Tank shooter = new TankBuilder().withPlayerId(1).withTeamId(1).atPosition(100, 250).build();
        Tank enemy = new TankBuilder()
                .withPlayerId(2)
                .withTeamId(2)
                .atPosition(320, 120)
                .withColors(Color.GREEN, Color.RED)
                .build();

        HomingRocket rocket = new HomingRocket(130, 250, 0.0, shooter);
        List<SmokeParticle> smoke = new ArrayList<>();

        for (int i = 0; i < 6; i++) {
            rocket.updateHoming(0.05, map, List.of(shooter, enemy), smoke);
            rocket.update(0.05, map);
        }

        assertEquals(enemy, rocket.getLockedTarget(), "Debe fijar al enemigo más cercano");
        assertFalse(smoke.isEmpty(), "Debe emitir humo difuminado al perseguir");
        assertEquals(Color.GREEN, smoke.get(0).getPrimaryColor(), "Un extremo del humo debe ser el color de la base del enemigo");
        assertEquals(Color.RED, smoke.get(0).getSecondaryColor(), "El otro extremo debe ser el color del cañón del enemigo");
    }

    @Test
    void tankEmitsRearEngineExhaustOverTime() {
        Tank tank = new TankBuilder().atPosition(200, 200).facingAngle(0.0).build();
        tank.updateWeapon(0.35);
        SmokeParticle puff = tank.pollEngineExhaust();
        assertNotNull(puff, "El motor encendido debe generar humo en la parte trasera");
    }

    @Test
    void hunterAiDetectsAndShootsDestructibleCrateBlockingFront() {
        GameSession session = new GameSession();
        session.getConfig().setGameMode(GameModeType.PVE_DUEL);
        session.getConfig().setMapNumber(1);
        session.getConfig().setDestructibleWallsEnabled(false);

        GameWorld world = new GameWorld(session, new GameEventBus());
        world.startNewMatch();

        Tank bot = world.getTanks().get(1);
        // Elegir una dirección sin muro permanente delante y colocar una caja destructible a 65 px
        double chosenAngle = bot.getAngle();
        for (int i = 0; i < 8; i++) {
            double candidate = i * (Math.PI / 4.0);
            double cx = bot.getX() + Math.cos(candidate) * 65.0;
            double cy = bot.getY() + Math.sin(candidate) * 65.0;
            if (world.getMap().hasLineOfSight(bot.getX(), bot.getY(), cx, cy)) {
                chosenAngle = candidate;
                break;
            }
        }
        bot.setAngle(chosenAngle);
        double crateX = bot.getX() + Math.cos(chosenAngle) * 65.0;
        double crateY = bot.getY() + Math.sin(chosenAngle) * 65.0;
        DestructibleWallElement crate = new DestructibleWallElement(crateX, crateY, 44.0, 90);
        world.getMap().addDynamicElement(crate);

        HunterBotStrategy ai = new HunterBotStrategy();
        List<TankCommand> cmds = ai.decideCommands(bot, world, 0.016);
        boolean firesAtCrate = cmds.stream().anyMatch(c -> c instanceof FireCommand);
        assertTrue(firesAtCrate, "La IA debe detectar una caja destructible delante y disparar para romperla");
    }

    @Test
    void deathmatchSpawnsUpToTenUniqueColoredBots() {
        GameSession session = new GameSession();
        session.getConfig().setGameMode(GameModeType.DEATHMATCH);
        session.getConfig().setDeathmatchBotCount(10);
        session.getConfig().setMapNumber(1);

        GameWorld world = new GameWorld(session, new GameEventBus());
        world.startNewMatch();

        // 1 jugador humano + 10 bots = 11 tanques
        assertEquals(11, world.getTanks().size());

        Set<Color> uniqueBotColors = new HashSet<>();
        for (int i = 1; i < world.getTanks().size(); i++) {
            Tank bot = world.getTanks().get(i);
            assertTrue(bot.isBot());
            assertEquals(0, bot.getTeamId(), "En Deathmatch todos tienen teamId 0 (FFA)");
            uniqueBotColors.add(bot.getBaseColor());
        }
        assertEquals(10, uniqueBotColors.size(), "Cada uno de los 10 bots debe tener un color base distinto");
    }

    @Test
    void teamBattleSpawnsFiveRedVsFiveBlueWithNoFriendlyFire() {
        GameSession session = new GameSession();
        session.getConfig().setGameMode(GameModeType.TEAM_BATTLE);
        session.getConfig().setMapNumber(1);

        GameWorld world = new GameWorld(session, new GameEventBus());
        world.startNewMatch();

        long redCount = world.getTanks().stream().filter(t -> t.getTeamId() == 1).count();
        long blueCount = world.getTanks().stream().filter(t -> t.getTeamId() == 2).count();
        assertEquals(5, redCount, "Equipo Rojo debe tener 5 tanques");
        assertEquals(5, blueCount, "Equipo Azul debe tener 5 tanques");

        Tank red1 = world.getTanks().stream().filter(t -> t.getTeamId() == 1).findFirst().orElseThrow();
        Tank red2 = world.getTanks().stream().filter(t -> t.getTeamId() == 1 && t != red1).findFirst().orElseThrow();
        StandardBullet friendlyBullet = new StandardBullet(red2.getX(), red2.getY(), 0.0, red1);
        assertFalse(friendlyBullet.collidesWith(red2), "No debe existir fuego amigo entre aliados del mismo equipo");
    }

    @Test
    void captureTheFlagCreatesBothTeamFlagsAndScoresCapture() {
        GameSession session = new GameSession();
        session.getConfig().setGameMode(GameModeType.CAPTURE_THE_FLAG);
        session.getConfig().setTargetRoundsToWin(2);
        session.getConfig().setMapNumber(1);

        GameWorld world = new GameWorld(session, new GameEventBus());
        world.startNewMatch();

        assertInstanceOf(CaptureTheFlagMode.class, world.getGameMode());
        CaptureTheFlagMode ctf = (CaptureTheFlagMode) world.getGameMode();
        assertNotNull(ctf.getRedFlag());
        assertNotNull(ctf.getBlueFlag());
        assertTrue(ctf.getRedFlag().isAtHome());
        assertTrue(ctf.getBlueFlag().isAtHome());

        // Destruir un tanque y comprobar que su regeneración tarda 10 segundos
        Tank p1 = world.getTanks().get(0);
        p1.takeDamage(500);
        assertFalse(p1.isAlive());
        world.update(0.05, Set.of());
        assertTrue(ctf.getRespawnRemainingFor(p1) > 9.0, "El respawn en CTF debe durar 10 segundos");
    }

    @Test
    void teamBattleSafeZonesSpawnInsideStripsBlockFireHealAndOpenAfterCountdown() {
        GameSession session = new GameSession();
        session.getConfig().setGameMode(GameModeType.TEAM_BATTLE);
        session.getConfig().setMapNumber(1);

        GameWorld world = new GameWorld(session, new GameEventBus());
        world.startNewMatch();

        TeamBattleMode mode = assertInstanceOf(TeamBattleMode.class, world.getGameMode());
        assertTrue(mode.isGateClosed(), "La barrera vertical debe iniciar cerrada con contador de 5s");

        // Todos los tanques deben aparecer dentro de la zona segura de su equipo
        for (Tank t : world.getTanks()) {
            assertTrue(world.getMap().isTankInOwnSafeZone(t),
                    "El tanque " + t.getName() + " debe spawnear dentro de su franja segura");
        }

        // Intentar disparar dentro de la zona segura no genera proyectiles
        int fireKey = session.getConfig().getPlayer1Controls().getFireKey();
        world.update(0.02, Set.of(fireKey));
        assertTrue(world.getProjectiles().isEmpty(), "No se puede disparar desde la zona segura");

        // Dañar al jugador 1 dentro de su zona segura y verificar que se cura con el tiempo
        Tank p1 = world.getTanks().get(0);
        p1.takeDamage(50);
        int damagedHp = p1.getBaseState().getCurrentHealth();
        for (int i = 0; i < 40; i++) {
            world.update(0.05, Set.of());
        }
        assertTrue(p1.getBaseState().getCurrentHealth() > damagedHp,
                "Los tanques dentro de su franja segura deben regenerar vida");

        // Avanzar el resto de la cuenta regresiva (total > 5s) -> la barrera vertical se desvanece y abre
        for (int i = 0; i < 80; i++) {
            world.update(0.05, Set.of());
        }
        assertFalse(mode.isGateClosed(), "La barrera vertical debe abrirse tras los 5 segundos");

        // Permanecer acampando > 6s dentro de la franja segura tras abrirse la barrera -> recibe daño progresivo
        int hpBeforeCamping = p1.getBaseState().getCurrentHealth();
        for (int i = 0; i < 160; i++) { // 8 segundos adicionales en la franja
            world.update(0.05, Set.of());
        }
        assertTrue(p1.getBaseState().getCurrentHealth() < hpBeforeCamping,
                "Quedarse demasiado tiempo en la franja en 5v5 debe aplicar daño progresivo anti-campeo");
    }

    @Test
    void ctfAllowsCombatInStripAfterGateDropsFlagOnSpotAndRespawnsWithoutOverlap() {
        GameSession session = new GameSession();
        session.getConfig().setGameMode(GameModeType.CAPTURE_THE_FLAG);
        session.getConfig().setMapNumber(2);

        GameWorld world = new GameWorld(session, new GameEventBus());
        world.startNewMatch();

        CaptureTheFlagMode ctf = assertInstanceOf(CaptureTheFlagMode.class, world.getGameMode());
        assertTrue(ctf.isGateClosed(), "CTF debe iniciar con barrera de 5s");

        // Avanzar > 5s para abrir la barrera
        for (int i = 0; i < 110; i++) {
            world.update(0.05, Set.of());
        }
        assertFalse(ctf.isGateClosed());

        // En CTF se permite disparar dentro de la franja una vez abierta la barrera
        Tank p1 = world.getTanks().get(0);
        assertFalse(world.getMap().isTankShieldedInOwnSafeZone(p1),
                "En CTF la franja no bloquea combate tras abrirse la barrera");

        // Simular que un aliado lleva la bandera azul y muere -> la bandera cae en ese punto exacto
        ctf.getBlueFlag().pickUp(p1);
        double deathX = p1.getX();
        double deathY = p1.getY();
        p1.takeDamage(500);
        world.update(0.05, Set.of());
        assertFalse(ctf.getBlueFlag().isCarried());
        assertFalse(ctf.getBlueFlag().isAtHome());
        assertEquals(deathX, ctf.getBlueFlag().getCurrentX(), 1.0);
        assertEquals(deathY, ctf.getBlueFlag().getCurrentY(), 1.0);

        // Validar que el respawn seguro dentro de la franja nunca cae encima de otro tanque vivo
        java.awt.Point safeSpawn = world.findSafeRespawnPoint(1, true);
        assertTrue(world.getMap().getTeamSafeZone(1).containsPoint(safeSpawn.x, safeSpawn.y));
        for (Tank alive : world.getTanks()) {
            if (alive.isAlive()) {
                assertTrue(Math.hypot(safeSpawn.x - alive.getX(), safeSpawn.y - alive.getY()) >= 60.0,
                        "El punto de reaparición no debe solaparse con otro tanque vivo");
            }
        }
    }

    @Test
    void terrainAnalyzerRoutesHomingRocketAroundWallsAndMapsHaveDistinctThemes() {
        // Verificar biomas distintos entre los mapas
        assertNotEquals(MapTheme.forMapNumber(1), MapTheme.forMapNumber(2));
        assertNotEquals(MapTheme.forMapNumber(2), MapTheme.forMapNumber(3));
        assertNotEquals(MapTheme.forMapNumber(3), MapTheme.forMapNumber(6));

        // Muro vertical en x=250 con paso abierto abajo entre y=280..360
        BufferedImage img = new BufferedImage(500, 400, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, 500, 400);
        g.setColor(Color.BLACK);
        g.fillRect(0, 0, 500, 10);
        g.fillRect(0, 390, 500, 10);
        g.fillRect(0, 0, 10, 400);
        g.fillRect(490, 0, 10, 400);
        g.fillRect(250, 0, 8, 280);
        g.fillRect(250, 360, 8, 40);
        g.dispose();

        GameMap map = new GameMap(img, new Random(7));
        List<java.awt.Point> rocketPath = map.getTerrainAnalyzer().findRocketPath(100, 100, 400, 100);
        assertFalse(rocketPath.isEmpty(), "El TerrainAnalyzer debe calcular ruta A* para que el cohete rodee muros");
        boolean wentThroughDoor = rocketPath.stream().anyMatch(p -> Math.abs(p.x - 250) < 40 && p.y >= 260 && p.y <= 370);
        assertTrue(wentThroughDoor, "La ruta del cohete debe pasar por la abertura evitando el muro");
    }
}
