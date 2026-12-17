package com.syncastra.core;

import com.syncastra.domain.ExplosionEffect;
import com.syncastra.domain.PickupItem;
import com.syncastra.domain.SmokeParticle;
import com.syncastra.domain.Tank;
import com.syncastra.domain.TrackMark;
import com.syncastra.patterns.command.FireCommand;
import com.syncastra.patterns.command.InputBinding;
import com.syncastra.patterns.command.MoveCommand;
import com.syncastra.patterns.command.RotateCommand;
import com.syncastra.patterns.command.TankCommand;
import com.syncastra.patterns.composite.ControlZoneElement;
import com.syncastra.patterns.composite.GameMap;
import com.syncastra.patterns.factory.SkillCreator;
import com.syncastra.patterns.factory.SkillEffect;
import com.syncastra.patterns.factory.WeightedSkillFactory;
import com.syncastra.patterns.gamemode.GameMode;
import com.syncastra.patterns.gamemode.GameModeFactory;
import com.syncastra.patterns.observer.GameEvent;
import com.syncastra.patterns.observer.GameEventBus;
import com.syncastra.patterns.observer.GameEventType;
import com.syncastra.patterns.state.game.GameStateMachine;
import com.syncastra.patterns.state.game.GameStateType;
import com.syncastra.patterns.strategy.ai.TankAiStrategy;
import com.syncastra.patterns.strategy.projectile.HomingRocket;
import com.syncastra.patterns.strategy.projectile.Projectile;
import com.syncastra.patterns.strategy.projectile.ProximityMine;

import java.awt.Graphics2D;
import java.awt.Point;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

/**
 * Núcleo de simulación del juego completamente desacoplado de Swing.
 *
 * <p>Coordina el mapa compuesto ({@link GameMap}), los tanques, proyectiles, power-ups,
 * explosiones, estrategias de IA, máquina de estados ({@link GameStateMachine}) y el modo de juego activo.
 */
public class GameWorld {

    private static final double SKILL_SPAWN_INTERVAL_SECONDS = 12.0;
    private static final int INITIAL_SKILLS = 4;
    private static final int MAX_ACTIVE_SKILLS = 5;
    private static final int MAX_TRACK_MARKS = 450;
    private static final int MAX_SMOKE_PARTICLES = 360;

    private final GameSession session;
    private final GameEventBus eventBus;
    private final GameStateMachine stateMachine;
    private final SkillCreator skillFactory;
    private final Random random;

    private GameMode gameMode;
    private GameMap map;
    private ControlZoneElement controlZone;

    private final List<Tank> tanks = new ArrayList<>();
    private final Map<Tank, TankAiStrategy> botControllers = new HashMap<>();
    private final List<Projectile> projectiles = new ArrayList<>();
    private final List<PickupItem> pickups = new ArrayList<>();
    private final List<ExplosionEffect> explosions = new ArrayList<>();
    private final Deque<TrackMark> trackMarks = new ArrayDeque<>();
    private final Deque<SmokeParticle> smokeParticles = new ArrayDeque<>();

    private double skillSpawnTimer = 0.0;
    private boolean debugMode = false;

    public GameWorld(GameSession session, GameEventBus eventBus) {
        this(session, eventBus, new WeightedSkillFactory(), new Random());
    }

    public GameWorld(GameSession session, GameEventBus eventBus, SkillCreator skillFactory, Random random) {
        this.session = session;
        this.eventBus = eventBus;
        this.stateMachine = new GameStateMachine(eventBus);
        this.skillFactory = skillFactory;
        this.random = random;
    }

    /**
     * Inicia una partida completa desde cero con la configuración de {@link GameSession}.
     */
    public void startNewMatch() {
        session.resetMatch();
        this.gameMode = GameModeFactory.create(session.getConfig().getGameMode());
        startRound();
    }

    /**
     * Prepara e inicia la ronda actual (limpia entidades, crea mapa compuesto y spawns).
     */
    public void startRound() {
        tanks.clear();
        botControllers.clear();
        projectiles.clear();
        pickups.clear();
        explosions.clear();
        trackMarks.clear();
        smokeParticles.clear();
        controlZone = null;
        skillSpawnTimer = 0.0;

        this.map = new GameMap(session.getConfig().getMapNumber(), session.getConfig().isClassicMapStyle(), random);

        if (gameMode == null) {
            this.gameMode = GameModeFactory.create(session.getConfig().getGameMode());
        }
        gameMode.setupRound(this);

        if (session.getConfig().isDestructibleWallsEnabled()) {
            this.map.populateDestructibleWalls(6);
        }

        // Generar habilidades iniciales usando la fábrica única (Factory Method)
        for (int i = 0; i < INITIAL_SKILLS; i++) {
            spawnRandomSkill();
        }

        stateMachine.transitionTo(GameStateType.PLAYING);
    }

    /**
     * Avanza a la siguiente ronda tras finalizar la ronda actual.
     */
    public void nextRound() {
        session.incrementRound();
        startRound();
    }

    /**
     * Registra un tanque en el mundo y su controlador de IA opcional.
     */
    public void addTank(Tank tank, TankAiStrategy aiStrategy) {
        tanks.add(tank);
        if (aiStrategy != null) {
            botControllers.put(tank, aiStrategy);
        }
    }

    /**
     * Busca una posición segura de reaparición garantizando que no exista ningún tanque vivo dentro
     * de un radio de seguridad (evita spawns superpuestos o bugeados).
     *
     * <p>Si {@code restrictToOwnStrip} es {@code true} y el equipo tiene una franja lateral
     * ({@code TeamSafeZoneElement}), la búsqueda se restringe estrictamente dentro de esa franja;
     * en los demás modos busca en todo el mapa.
     */
    public Point findSafeRespawnPoint(int teamId, boolean restrictToOwnStrip) {
        final double minTankSeparation = 84.0;
        final double wallClearance = 36.0;

        List<Point> alivePositions = new ArrayList<>();
        for (Tank t : tanks) {
            if (t.isAlive()) {
                alivePositions.add(new Point((int) Math.round(t.getX()), (int) Math.round(t.getY())));
            }
        }

        var strip = restrictToOwnStrip ? map.getTeamSafeZone(teamId) : null;
        if (strip != null) {
            int minX = (int) Math.ceil(strip.getMinX() + 34);
            int maxX = (int) Math.floor(strip.getMaxX() - 34);
            int minY = (int) Math.ceil(strip.getMinY() + 46);
            int maxY = (int) Math.floor(strip.getMaxY() - 46);

            Point bestFallback = new Point((int) strip.getCenterX(), (int) strip.getCenterY());
            double bestFallbackMinDist = -1.0;

            for (int py = minY; py <= maxY; py += 22) {
                for (int px = minX; px <= maxX; px += 22) {
                    if (map.collidesWithCircle(px, py, wallClearance)) {
                        continue;
                    }
                    double nearestTank = minDistanceToPoints(px, py, alivePositions);
                    if (nearestTank >= minTankSeparation) {
                        return new Point(px, py);
                    }
                    if (nearestTank > bestFallbackMinDist) {
                        bestFallbackMinDist = nearestTank;
                        bestFallback = new Point(px, py);
                    }
                }
            }
            return bestFallback;
        }

        // Modos sin franja (Deathmatch, Supervivencia, etc.): buscar en todo el mapa sin solapamiento
        Point candidate = map.findRandomFreePosition(42.0, alivePositions, minTankSeparation);
        if (minDistanceToPoints(candidate.x, candidate.y, alivePositions) >= minTankSeparation) {
            return candidate;
        }

        // Respaldo maximizando la distancia al tanque más cercano
        Point bestFallback = candidate;
        double bestDist = minDistanceToPoints(candidate.x, candidate.y, alivePositions);
        for (int py = 64; py < map.getHeight() - 64; py += 36) {
            for (int px = 64; px < map.getWidth() - 64; px += 36) {
                if (map.collidesWithCircle(px, py, wallClearance)) {
                    continue;
                }
                double d = minDistanceToPoints(px, py, alivePositions);
                if (d > bestDist) {
                    bestDist = d;
                    bestFallback = new Point(px, py);
                }
            }
        }
        return bestFallback;
    }

    private double minDistanceToPoints(double x, double y, List<Point> points) {
        if (points.isEmpty()) {
            return Double.MAX_VALUE;
        }
        double min = Double.MAX_VALUE;
        for (Point p : points) {
            double d = Math.hypot(x - p.x, y - p.y);
            if (d < min) {
                min = d;
            }
        }
        return min;
    }

    /**
     * Reemplaza un tanque destruido por una nueva instancia (para respawns en Deathmatch y CTF).
     */
    public void replaceTank(Tank oldTank, Tank newTank, TankAiStrategy aiStrategy) {
        int idx = tanks.indexOf(oldTank);
        if (idx >= 0) {
            tanks.set(idx, newTank);
        } else {
            tanks.add(newTank);
        }
        botControllers.remove(oldTank);
        if (aiStrategy != null) {
            botControllers.put(newTank, aiStrategy);
        }
    }

    /**
     * Busca la estrategia de IA asignada a un tanque bot.
     */
    public TankAiStrategy getBotStrategy(Tank tank) {
        return botControllers.get(tank);
    }
    /**
     * Registra una zona de captura en el mapa compuesto (usada en Rey de la Colina).
     */
    public void setControlZone(ControlZoneElement zone) {
        this.controlZone = zone;
        if (zone != null && map != null) {
            map.addDynamicElement(zone);
        }
    }

    /**
     * Actualiza toda la simulación en un paso de tiempo {@code deltaSeconds}.
     *
     * @param deltaSeconds Tiempo transcurrido en segundos (clamped para estabilidad).
     * @param pressedKeys  Conjunto seguro de códigos de teclas actualmente presionadas.
     */
    public void update(double deltaSeconds, Set<Integer> pressedKeys) {
        if (!stateMachine.getCurrentState().canUpdateWorld()) {
            return;
        }
        double dt = Math.min(0.05, Math.max(0.0, deltaSeconds));

        // Actualizar explosiones, huellas y partículas de humo incluso durante ROUND_OVER
        updateExplosions(dt);
        updateTrackMarks(dt);
        updateSmokeParticles(dt);

        if (stateMachine.getCurrentType() != GameStateType.PLAYING) {
            return;
        }

        // 1. Procesar entradas de jugadores humanos y decisiones de bots mediante el patrón Command
        if (stateMachine.getCurrentState().canAcceptGameplayInput()) {
            processTankControls(dt, pressedKeys);
        }

        // 2. Actualizar enfriamientos de armas, humo del motor y proyectiles
        for (Tank tank : tanks) {
            tank.updateWeapon(dt);
            SmokeParticle exhaust = tank.pollEngineExhaust();
            if (exhaust != null) {
                addSmokeParticle(exhaust);
            }
        }
        updateProjectiles(dt);

        // 3. Actualizar y generar habilidades periódicamente
        updatePickups(dt);

        // 4. Delegar evaluación de reglas/victoria al modo de juego activo (Strategy)
        if (gameMode != null) {
            gameMode.update(this, dt);
        }
    }

    private void processTankControls(double dt, Set<Integer> pressedKeys) {
        InputBinding p1Keys = session.getConfig().getPlayer1Controls();
        InputBinding p2Keys = session.getConfig().getPlayer2Controls();

        for (Tank tank : tanks) {
            if (!tank.isAlive()) {
                continue;
            }
            List<TankCommand> commands;
            if (tank.isBot()) {
                TankAiStrategy ai = botControllers.get(tank);
                commands = (ai != null) ? ai.decideCommands(tank, this, dt) : List.of();
            } else {
                InputBinding binding = (tank.getPlayerId() == 1) ? p1Keys : p2Keys;
                commands = buildKeyboardCommands(binding, pressedKeys);
            }

            boolean shieldedInSafeZone = map != null && map.isTankShieldedInOwnSafeZone(tank);
            for (TankCommand cmd : commands) {
                // No permitir disparar desde dentro de zonas con escudo (5v5 o durante barrera cerrada)
                if (shieldedInSafeZone && cmd instanceof FireCommand) {
                    continue;
                }
                cmd.execute(tank, dt, map, tanks, projectiles);
            }

            if (tank.consumeTrackStampReady()) {
                if (trackMarks.size() >= MAX_TRACK_MARKS) {
                    trackMarks.removeFirst();
                }
                trackMarks.addLast(new TrackMark(tank.getX(), tank.getY(), tank.getAngle()));
            }
        }
    }

    private List<TankCommand> buildKeyboardCommands(InputBinding binding, Set<Integer> pressedKeys) {
        if (binding == null || pressedKeys == null || pressedKeys.isEmpty()) {
            return List.of();
        }
        List<TankCommand> commands = new ArrayList<>(4);
        if (pressedKeys.contains(binding.getRotateLeftKey())) {
            commands.add(new RotateCommand(-1.0));
        }
        if (pressedKeys.contains(binding.getRotateRightKey())) {
            commands.add(new RotateCommand(1.0));
        }
        if (pressedKeys.contains(binding.getForwardKey())) {
            commands.add(new MoveCommand(1.0));
        }
        if (pressedKeys.contains(binding.getBackwardKey())) {
            commands.add(new MoveCommand(-1.0));
        }
        if (pressedKeys.contains(binding.getFireKey())) {
            commands.add(new FireCommand());
        }
        return commands;
    }

    private void updateProjectiles(double dt) {
        List<SmokeParticle> rocketSmoke = new ArrayList<>();
        Iterator<Projectile> iterator = projectiles.iterator();
        while (iterator.hasNext()) {
            Projectile projectile = iterator.next();
            boolean wasExpired = projectile.isExpired();
            if (projectile instanceof HomingRocket homing) {
                homing.updateHoming(dt, map, tanks, rocketSmoke);
            }
            projectile.update(dt, map);

            if (projectile.consumeWallDestroyedFlag()) {
                explosions.add(new ExplosionEffect(projectile.getX(), projectile.getY(), 76));
                eventBus.publish(GameEvent.of(
                        GameEventType.WALL_DESTROYED,
                        "Composite",
                        "DestructibleWallElement",
                        "Bloque destructible derribado en (" + (int) projectile.getX() + ", " + (int) projectile.getY() + ")"
                ));
            }

            // Si un cohete chocó con muro y expiró, generar explosión + daño en área
            if (!wasExpired && projectile.isExpired()) {
                if (projectile.triggersExplosionEffect()) {
                    triggerSplashExplosion(projectile);
                }
                iterator.remove();
                continue;
            }

            // Si un proyectil entra en una zona con escudo de combate (5v5), se absorbe sin causar daño
            if (map != null && map.isInAnyCombatShieldZone(projectile.getX(), projectile.getY())) {
                projectile.markExpired();
                iterator.remove();
                continue;
            }

            // Verificar impacto directo contra cualquier tanque vivo (respeta escudo de zona segura en 5v5)
            Tank hitTank = null;
            for (Tank tank : tanks) {
                if (projectile.collidesWith(tank) && !(map != null && map.isTankShieldedInOwnSafeZone(tank))) {
                    hitTank = tank;
                    break;
                }
            }

            if (hitTank != null) {
                if (projectile.getSplashRadius() > 0.0) {
                    triggerSplashExplosion(projectile);
                } else {
                    boolean destroyed = hitTank.takeDamage(projectile.getDamage(), projectile.getOwner());
                    if (destroyed) {
                        explosions.add(new ExplosionEffect(hitTank.getX(), hitTank.getY(), 110));
                    }
                }
                projectile.markExpired();
                iterator.remove();
            }
        }

        for (SmokeParticle puff : rocketSmoke) {
            addSmokeParticle(puff);
        }

        for (Tank tank : tanks) {
            tank.pruneExpiredProjectiles();
        }
    }

    private void triggerSplashExplosion(Projectile projectile) {
        explosions.add(new ExplosionEffect(projectile.getX(), projectile.getY(), 104));
        String explosionKind = (projectile instanceof com.syncastra.patterns.strategy.projectile.GuidedRocket
                || projectile instanceof HomingRocket) ? "ROCKET" : "MINE";
        eventBus.publish(GameEvent.of(
                GameEventType.PROJECTILE_EXPLODED,
                "Observer",
                projectile.getClass().getSimpleName(),
                "Explosión de " + projectile.getClass().getSimpleName() + " en ("
                        + (int) projectile.getX() + ", " + (int) projectile.getY() + ")",
                explosionKind
        ));
        double radius = Math.max(projectile.getSplashRadius(), 36.0);
        for (Tank tank : tanks) {
            if (!tank.isAlive() || (map != null && map.isTankShieldedInOwnSafeZone(tank))) {
                continue;
            }
            // Sin daño en área a aliados del mismo equipo
            if (projectile.getOwner() != null && tank != projectile.getOwner() && projectile.getOwner().isAllyOf(tank)) {
                continue;
            }
            double dist = Math.hypot(tank.getX() - projectile.getX(), tank.getY() - projectile.getY());
            if (dist <= radius + tank.getCollisionRadius()) {
                boolean destroyed = tank.takeDamage(projectile.getDamage(), projectile.getOwner());
                if (destroyed) {
                    explosions.add(new ExplosionEffect(tank.getX(), tank.getY(), 116));
                }
            }
        }
    }

    private void updatePickups(double dt) {
        skillSpawnTimer += dt;
        if (skillSpawnTimer >= SKILL_SPAWN_INTERVAL_SECONDS) {
            skillSpawnTimer = 0.0;
            if (pickups.size() < MAX_ACTIVE_SKILLS) {
                spawnRandomSkill();
            }
        }

        Iterator<PickupItem> it = pickups.iterator();
        while (it.hasNext()) {
            PickupItem item = it.next();
            item.update(dt);
            for (Tank tank : tanks) {
                if (item.collidesWith(tank)) {
                    tank.applySkill(item.getEffect());
                    tank.ensureClearOfWalls(map, tanks);
                    item.markCollected();
                    it.remove();
                    break;
                }
            }
        }
    }

    private void spawnRandomSkill() {
        SkillEffect effect = skillFactory.createRandomSkill();
        if (effect == null || map == null) {
            return;
        }
        Point pos = map.findRandomFreePosition(28.0, List.of(), 0);
        if (map.isInAnySafeZone(pos.x, pos.y)) {
            return;
        }
        pickups.add(new PickupItem(pos.x, pos.y, effect));
        eventBus.publish(GameEvent.of(
                GameEventType.SKILL_SPAWNED,
                "Factory",
                skillFactory.getClass().getSimpleName(),
                "Generado power-up: " + effect.getDisplayName()
        ));
    }

    private void updateExplosions(double dt) {
        Iterator<ExplosionEffect> it = explosions.iterator();
        while (it.hasNext()) {
            ExplosionEffect fx = it.next();
            fx.update(dt);
            if (fx.isFinished()) {
                it.remove();
            }
        }
    }

    private void updateTrackMarks(double dt) {
        Iterator<TrackMark> it = trackMarks.iterator();
        while (it.hasNext()) {
            TrackMark mark = it.next();
            mark.update(dt);
            if (mark.isExpired()) {
                it.remove();
            }
        }
    }

    private void updateSmokeParticles(double dt) {
        Iterator<SmokeParticle> it = smokeParticles.iterator();
        while (it.hasNext()) {
            SmokeParticle puff = it.next();
            puff.update(dt);
            if (puff.isExpired()) {
                it.remove();
            }
        }
    }

    public void addSmokeParticle(SmokeParticle puff) {
        if (puff == null) {
            return;
        }
        if (smokeParticles.size() >= MAX_SMOKE_PARTICLES) {
            smokeParticles.removeFirst();
        }
        smokeParticles.addLast(puff);
    }

    /**
     * Transiciona a estado ROUND_OVER y publica el evento correspondiente.
     */
    public void finishRound() {
        stateMachine.transitionTo(GameStateType.ROUND_OVER);
        eventBus.publish(GameEvent.of(
                GameEventType.ROUND_ENDED,
                "State",
                GameStateMachine.class.getSimpleName(),
                session.getLastRoundSummary()
        ));
    }

    /**
     * Transiciona a estado MATCH_OVER y publica el fin de partida.
     */
    public void finishMatch() {
        stateMachine.transitionTo(GameStateType.MATCH_OVER);
        eventBus.publish(GameEvent.of(
                GameEventType.MATCH_ENDED,
                "State",
                GameStateMachine.class.getSimpleName(),
                "Fin de partida: " + session.getMatchWinnerName()
        ));
    }

    /**
     * Dibuja todos los elementos del mundo (mapa compuesto, power-ups, proyectiles, tanques y explosiones).
     */
    public void render(Graphics2D g2d) {
        if (map != null) {
            map.render(g2d);
        }
        // Huellas de orugas sobre el piso, debajo de los tanques y objetos
        for (TrackMark mark : trackMarks) {
            mark.render(g2d);
        }
        for (PickupItem item : pickups) {
            item.render(g2d);
        }
        // Partículas de humo (escape de motores y estela bicolor de cohetes perseguidores)
        for (SmokeParticle puff : smokeParticles) {
            puff.render(g2d);
        }
        for (Projectile projectile : projectiles) {
            projectile.render(g2d);
            if (debugMode && projectile instanceof ProximityMine mine) {
                mine.renderDebug(g2d);
            }
        }
        for (Tank tank : tanks) {
            tank.render(g2d);
            if (debugMode) {
                tank.renderDebug(g2d);
            }
        }
        for (ExplosionEffect fx : explosions) {
            fx.render(g2d);
        }
    }

    public int getActiveTrackMarkCount() {
        return trackMarks.size();
    }

    public int getActiveSmokeCount() {
        return smokeParticles.size();
    }

    public void toggleDebugMode() {
        this.debugMode = !this.debugMode;
    }

    public boolean isDebugMode() { return debugMode; }
    public GameSession getSession() { return session; }
    public GameEventBus getEventBus() { return eventBus; }
    public GameStateMachine getStateMachine() { return stateMachine; }
    public GameMode getGameMode() { return gameMode; }
    public GameMap getMap() { return map; }
    public ControlZoneElement getControlZone() { return controlZone; }
    public List<Tank> getTanks() { return Collections.unmodifiableList(tanks); }
    public List<Projectile> getProjectiles() { return Collections.unmodifiableList(projectiles); }
    public List<PickupItem> getPickups() { return Collections.unmodifiableList(pickups); }
}
