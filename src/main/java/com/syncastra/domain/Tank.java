package com.syncastra.domain;

import com.syncastra.patterns.composite.GameMap;
import com.syncastra.patterns.factory.SkillEffect;
import com.syncastra.patterns.observer.GameEvent;
import com.syncastra.patterns.observer.GameEventBus;
import com.syncastra.patterns.observer.GameEventType;
import com.syncastra.patterns.state.tank.TankBaseState;
import com.syncastra.patterns.strategy.projectile.Projectile;
import com.syncastra.patterns.strategy.weapon.WeaponStrategy;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;

/**
 * Entidad principal del dominio que representa un tanque en combate.
 *
 * <p><b>Patrones integrados limpiamente:</b>
 * <ul>
 *   <li><b>State ({@link TankBaseState}):</b> Delega vida, velocidad, resistencia y sprite del chasis.</li>
 *   <li><b>Strategy ({@link WeaponStrategy}):</b> Delega cadencia, proyectiles y dirección guiada del arma.</li>
 *   <li><b>Builder ({@code TankBuilder}):</b> Se construye paso a paso con validaciones.</li>
 *   <li><b>Observer ({@link GameEventBus}):</b> Notifica daño, destrucción, cambios de arma/estado sin acoplarse a la UI ni al audio.</li>
 * </ul>
 */
public class Tank {

    public static final int RENDER_SIZE = 58;
    public static final double COLLISION_RADIUS = 20.0;

    private final int playerId;
    private final int teamId; // 0 = Todos contra todos (FFA), 1 = Equipo Rojo, 2 = Equipo Azul
    private final String name;
    private final Color baseColor;
    private final Color cannonColor;
    private final boolean bot;
    private final GameEventBus eventBus;

    private double x;
    private double y;
    private double angle;
    private boolean alive = true;
    private boolean movedThisTick = false;
    private boolean movingAudioFlag = false;
    private double exhaustTimer = 0.0;
    private double trackDistanceAccumulator = 0.0;
    private static final double TRACK_STAMP_STEP_PX = 9.0;

    private TankBaseState baseState;
    private WeaponStrategy weaponStrategy;
    private Tank lastAttacker;
    private final List<Projectile> activeProjectiles = new ArrayList<>();

    public Tank(
            int playerId,
            String name,
            double startX,
            double startY,
            double startAngle,
            Color baseColor,
            Color cannonColor,
            boolean bot,
            TankBaseState initialBaseState,
            WeaponStrategy initialWeapon,
            GameEventBus eventBus
    ) {
        this(playerId, 0, name, startX, startY, startAngle, baseColor, cannonColor, bot, initialBaseState, initialWeapon, eventBus);
    }

    public Tank(
            int playerId,
            int teamId,
            String name,
            double startX,
            double startY,
            double startAngle,
            Color baseColor,
            Color cannonColor,
            boolean bot,
            TankBaseState initialBaseState,
            WeaponStrategy initialWeapon,
            GameEventBus eventBus
    ) {
        this.playerId = playerId;
        this.teamId = teamId;
        this.name = name;
        this.x = startX;
        this.y = startY;
        this.angle = startAngle;
        this.baseColor = baseColor;
        this.cannonColor = cannonColor;
        this.bot = bot;
        this.baseState = initialBaseState;
        this.weaponStrategy = initialWeapon;
        this.eventBus = eventBus;
    }

    /**
     * Indica si otro tanque pertenece al mismo equipo (evita fuego amigo y fijación de IA aliada).
     */
    public boolean isAllyOf(Tank other) {
        if (other == null || other == this) {
            return true;
        }
        return this.teamId > 0 && this.teamId == other.teamId;
    }

    /**
     * Actualiza el enfriamiento/animación del arma del tanque y el temporizador del humo de escape.
     */
    public void updateWeapon(double deltaSeconds) {
        if (weaponStrategy != null) {
            weaponStrategy.update(deltaSeconds);
        }
        exhaustTimer += deltaSeconds;
    }

    /**
     * Genera una partícula de humo de escape en la parte trasera del tanque cuando corresponde,
     * dando sensación de motor encendido (más denso al avanzar, suave en reposo).
     */
    public SmokeParticle pollEngineExhaust() {
        if (!alive) {
            movedThisTick = false;
            return null;
        }
        double interval = movedThisTick ? 0.085 : 0.28;
        if (exhaustTimer < interval) {
            movedThisTick = false;
            return null;
        }
        exhaustTimer = 0.0;
        boolean wasMoving = movedThisTick;
        movedThisTick = false;

        // Parte trasera del chasis (alternando levemente entre tubo de escape izquierdo y derecho)
        double rearDist = baseState.getHullHalfLength() + 3.0;
        double lateral = (Math.random() < 0.5 ? -8.0 : 8.0);
        double cos = Math.cos(angle);
        double sin = Math.sin(angle);
        double ex = x - rearDist * cos - lateral * sin;
        double ey = y - rearDist * sin + lateral * cos;
        return SmokeParticle.createEngineExhaust(ex, ey, angle, wasMoving);
    }

    /**
     * Rota el tanque sin validar colisiones de mapa (útil en pruebas unitarias sin laberinto).
     */
    public void rotate(double direction, double deltaSeconds) {
        rotate(direction, deltaSeconds, null, null);
    }

    /**
     * Rota el tanque validando que ni las esquinas del chasis ni el cañón que sobresale
     * atraviesen muros u otros tanques. Si rozan un muro al girar, intenta un pequeño deslizamiento
     * de empuje para mantener una sensación física suave.
     *
     * @param direction    -1 para izquierda, +1 para derecha.
     * @param deltaSeconds Tiempo transcurrido en segundos.
     * @param map          Mapa compuesto para validar el contorno orientado.
     * @param allTanks     Lista de tanques activos.
     */
    public void rotate(double direction, double deltaSeconds, GameMap map, List<Tank> allTanks) {
        if (!alive) {
            return;
        }
        double angleDelta = direction * baseState.getRotationSpeedRadPerSec() * deltaSeconds;
        double candidateAngle = this.angle + angleDelta;

        // Primero guiar proyectiles teledirigidos independientemente de si el chasis topa una pared
        weaponStrategy.steerActiveProjectiles(angleDelta, activeProjectiles);

        if (canOccupyPose(x, y, candidateAngle, map, allTanks)) {
            this.angle = candidateAngle;
            movingAudioFlag = true;
            return;
        }

        // Si el cañón o una esquina roza un muro al girar, intentar un micro-deslizamiento hacia atrás o lateral
        double[][] nudges = {
                {-Math.cos(candidateAngle) * 2.5, -Math.sin(candidateAngle) * 2.5},
                {-Math.cos(candidateAngle) * 5.0, -Math.sin(candidateAngle) * 5.0},
                {-Math.sin(candidateAngle) * 2.5, Math.cos(candidateAngle) * 2.5},
                {Math.sin(candidateAngle) * 2.5, -Math.cos(candidateAngle) * 2.5}
        };
        for (double[] nudge : nudges) {
            double nx = x + nudge[0];
            double ny = y + nudge[1];
            if (canOccupyPose(nx, ny, candidateAngle, map, allTanks)) {
                x = nx;
                y = ny;
                this.angle = candidateAngle;
                return;
            }
        }
    }

    /**
     * Desplaza el tanque hacia adelante (+1) o atrás (-1) respetando el contorno completo
     * (chasis rectangular + cañón sobresaliente) con deslizamiento suave contra muros.
     */
    public void move(double direction, double deltaSeconds, GameMap map, List<Tank> allTanks) {
        if (!alive) {
            return;
        }
        double prevX = x;
        double prevY = y;
        double distance = direction * baseState.getMoveSpeedPxPerSec() * deltaSeconds;
        double targetX = x + Math.cos(angle) * distance;
        double targetY = y + Math.sin(angle) * distance;

        if (canOccupyPose(targetX, targetY, angle, map, allTanks)) {
            x = targetX;
            y = targetY;
        } else {
            // Deslizamiento por eje independiente para evitar que el tanque se atasque en esquinas
            if (canOccupyPose(targetX, y, angle, map, allTanks)) {
                x = targetX;
            }
            if (canOccupyPose(x, targetY, angle, map, allTanks)) {
                y = targetY;
            }
        }

        double moved = Math.hypot(x - prevX, y - prevY);
        if (moved > 0.01) {
            movedThisTick = true;
            movingAudioFlag = true;
            trackDistanceAccumulator += moved;
        }
    }

    /**
     * Indica si el tanque se movió o giró en el último frame (para el audio continuo de orugas).
     */
    public boolean consumeMovingAudioFlag() {
        boolean val = movingAudioFlag;
        movingAudioFlag = false;
        return val;
    }

    /**
     * Indica si el tanque recorrió suficiente distancia para estampar una nueva huella de oruga en el piso.
     */
    public boolean consumeTrackStampReady() {
        if (trackDistanceAccumulator >= TRACK_STAMP_STEP_PX) {
            trackDistanceAccumulator %= TRACK_STAMP_STEP_PX;
            return true;
        }
        return false;
    }

    /**
     * Ejecuta un disparo usando la estrategia de arma actualmente equipada.
     *
     * @return Lista de proyectiles creados (vacía si está en cooldown o límite máximo).
     */
    public List<Projectile> fire() {
        return fire(null);
    }

    /**
     * Ejecuta un disparo validando la boca del cañón contra los muros del mapa actual.
     */
    public List<Projectile> fire(GameMap map) {
        if (!alive || weaponStrategy == null) {
            return List.of();
        }
        List<Projectile> spawned = weaponStrategy.fire(this, map, activeProjectiles, eventBus);
        if (!spawned.isEmpty()) {
            activeProjectiles.addAll(spawned);
        }
        return spawned;
    }

    /**
     * Cambia el estado de la base del tanque (Patrón State).
     */
    public void changeBaseState(TankBaseState newState) {
        if (newState == null) {
            return;
        }
        this.baseState = newState;
        if (eventBus != null) {
            eventBus.publish(GameEvent.of(
                    GameEventType.BASE_STATE_CHANGED,
                    "State",
                    newState.getClass().getSimpleName(),
                    name + " activó " + newState.getStateName(),
                    this
            ));
        }
    }

    /**
     * Equipa una nueva estrategia de arma (Patrón Strategy).
     */
    public void equipWeapon(WeaponStrategy newWeapon) {
        if (newWeapon == null) {
            return;
        }
        this.weaponStrategy = newWeapon;
        if (eventBus != null) {
            eventBus.publish(GameEvent.of(
                    GameEventType.WEAPON_CHANGED,
                    "Strategy",
                    newWeapon.getClass().getSimpleName(),
                    name + " equipó " + newWeapon.getDisplayName(),
                    this
            ));
        }
    }

    /**
     * Aplica un power-up recogido del mapa mediante polimorfismo puro.
     */
    public void applySkill(SkillEffect skill) {
        if (skill == null || !alive) {
            return;
        }
        skill.applyTo(this);
        if (eventBus != null) {
            eventBus.publish(GameEvent.of(
                    GameEventType.SKILL_COLLECTED,
                    "Factory",
                    skill.getClass().getSimpleName(),
                    name + " recogió " + skill.getDisplayName(),
                    skill
            ));
        }
    }

    /**
     * Aplica daño delegando el cálculo de mitigación al {@link TankBaseState} activo.
     *
     * @param rawDamage Daño entrante.
     * @return {@code true} si el tanque fue destruido con este golpe.
     */
    public boolean takeDamage(int rawDamage) {
        return takeDamage(rawDamage, null);
    }

    /**
     * Aplica daño registrando quién fue el último atacante (para conteo de bajas en Deathmatch).
     */
    public boolean takeDamage(int rawDamage, Tank attacker) {
        if (!alive || rawDamage <= 0) {
            return false;
        }
        if (attacker != null && attacker != this) {
            this.lastAttacker = attacker;
        }
        int effective = baseState.applyDamage(rawDamage);
        if (baseState.getCurrentHealth() <= 0) {
            alive = false;
            if (eventBus != null) {
                eventBus.publish(GameEvent.of(
                        GameEventType.TANK_DESTROYED,
                        "Observer",
                        getClass().getSimpleName(),
                        name + " fue destruido (-" + effective + " HP)",
                        this
                ));
            }
            return true;
        }
        if (eventBus != null) {
            eventBus.publish(GameEvent.of(
                    GameEventType.TANK_DAMAGED,
                    "State",
                    baseState.getClass().getSimpleName(),
                    name + " recibió " + effective + " daño (" + baseState.getCurrentHealth() + "/" + baseState.getMaxHealth() + " HP)",
                    this
            ));
        }
        return false;
    }

    /**
     * Restaura puntos de vida del tanque sin superar el máximo de su {@link TankBaseState}.
     */
    public int heal(int amount) {
        if (!alive || amount <= 0) {
            return 0;
        }
        return baseState.heal(amount);
    }

    /**
     * Elimina referencias locales de proyectiles expirados (mantiene exacto el contador por arma).
     */
    public void pruneExpiredProjectiles() {
        activeProjectiles.removeIf(Projectile::isExpired);
    }

    /**
     * Dibuja la base, el cañón y la barra de vida del tanque.
     */
    public void render(Graphics2D g2d) {
        if (!alive) {
            return;
        }
        Graphics2D copy = (Graphics2D) g2d.create();
        copy.translate(x, y);

        // Anillo sutil de equipo en modos Rojo (1) vs Azul (2) para identificación instantánea
        if (teamId == 1 || teamId == 2) {
            Color teamRing = (teamId == 1) ? new Color(239, 68, 68, 165) : new Color(56, 189, 248, 165);
            copy.setColor(teamRing);
            copy.drawOval(-28, -28, 56, 56);
        }

        copy.rotate(angle);

        BufferedImage baseSprite = baseState.getSprite(baseColor);
        if (baseSprite != null) {
            copy.drawImage(baseSprite, -RENDER_SIZE / 2, -RENDER_SIZE / 2, RENDER_SIZE, RENDER_SIZE, null);
        }

        weaponStrategy.render(copy, cannonColor, RENDER_SIZE, !activeProjectiles.isEmpty());
        copy.dispose();

        baseState.renderHealthBar(g2d, x, y, name, baseColor);
    }

    /**
     * Renderiza la silueta convexa orientada de colisión (chasis + nariz biselada del cañón) al activar F1.
     */
    public void renderDebug(Graphics2D g2d) {
        if (!alive) {
            return;
        }
        Graphics2D copy = (Graphics2D) g2d.create();
        copy.translate(x, y);
        copy.rotate(angle);

        double halfL = baseState.getHullHalfLength();
        double halfW = baseState.getHullHalfWidth();
        double barrelTip = weaponStrategy != null ? weaponStrategy.getBarrelTipOffset() : 0.0;
        double barrelHW = weaponStrategy != null ? weaponStrategy.getBarrelHalfWidth() : 0.0;

        if (barrelTip > halfL && barrelHW > 0.0) {
            // Contorno convexo (hexágono) que evita muescas cóncavas donde se enganchen paredes delgadas
            int[] xs = {
                    (int) Math.round(-halfL),
                    (int) Math.round(halfL),
                    (int) Math.round(barrelTip),
                    (int) Math.round(barrelTip),
                    (int) Math.round(halfL),
                    (int) Math.round(-halfL)
            };
            int[] ys = {
                    (int) Math.round(-halfW),
                    (int) Math.round(-halfW),
                    (int) Math.round(-barrelHW),
                    (int) Math.round(barrelHW),
                    (int) Math.round(halfW),
                    (int) Math.round(halfW)
            };
            copy.setColor(new Color(239, 68, 68, 210));
            copy.drawPolygon(xs, ys, 6);
        } else {
            copy.setColor(new Color(239, 68, 68, 210));
            copy.drawRect((int) Math.round(-halfL), (int) Math.round(-halfW),
                    (int) Math.round(halfL * 2), (int) Math.round(halfW * 2));
        }

        // Centro de pivote
        copy.setColor(new Color(56, 189, 248));
        copy.fillOval(-2, -2, 4, 4);
        copy.dispose();
    }

    /**
     * Calcula el semiancho local del contorno convexo del tanque en la coordenada frontal {@code localX}.
     * En el cuerpo es {@code halfW}, y desde el frente del chasis hasta la punta del cañón se estrecha
     * en diagonal (sin muesca de 90°), impidiendo que un muro delgado quede atrapado entre chasis y cañón.
     */
    private double contourHalfWidthAt(double localX, double halfL, double halfW, double barrelTip, double barrelHW) {
        if (localX <= halfL) {
            return halfW;
        }
        if (barrelTip <= halfL || barrelHW <= 0.0) {
            return 0.0;
        }
        double t = Math.max(0.0, Math.min(1.0, (localX - halfL) / (barrelTip - halfL)));
        return halfW + (barrelHW - halfW) * t;
    }

    /**
     * Comprueba si un punto del mundo cae dentro del contorno convexo del tanque (chasis + nariz del cañón).
     */
    public boolean containsPoint(double worldX, double worldY, double padding) {
        double dx = worldX - x;
        double dy = worldY - y;
        double cos = Math.cos(-angle);
        double sin = Math.sin(-angle);
        double localX = dx * cos - dy * sin;
        double localY = dx * sin + dy * cos;

        double halfL = baseState.getHullHalfLength();
        double halfW = baseState.getHullHalfWidth();
        double barrelTip = weaponStrategy != null ? weaponStrategy.getBarrelTipOffset() : 0.0;
        double barrelHW = weaponStrategy != null ? weaponStrategy.getBarrelHalfWidth() : 0.0;
        double maxFront = Math.max(halfL, barrelTip);

        if (localX < -halfL - padding || localX > maxFront + padding) {
            return false;
        }
        double clampedX = Math.max(-halfL, Math.min(maxFront, localX));
        double allowedY = contourHalfWidthAt(clampedX, halfL, halfW, barrelTip, barrelHW) + padding;
        return Math.abs(localY) <= allowedY;
    }

    /**
     * Verifica si el contorno convexo completo del tanque (chasis + frente biselado del cañón)
     * puede ocupar la pose {@code (targetX, targetY, targetAngle)} sin tocar muros ni otros tanques.
     */
    public boolean canOccupyPose(double targetX, double targetY, double targetAngle, GameMap map, List<Tank> allTanks) {
        double cos = Math.cos(targetAngle);
        double sin = Math.sin(targetAngle);
        double halfL = baseState.getHullHalfLength();
        double halfW = baseState.getHullHalfWidth();
        double barrelTip = weaponStrategy != null ? weaponStrategy.getBarrelTipOffset() : 0.0;
        double barrelHW = weaponStrategy != null ? weaponStrategy.getBarrelHalfWidth() : 0.0;
        double maxFront = Math.max(halfL, barrelTip);

        if (map != null) {
            // Escaneo fino cada 4 px sobre el contorno convexo completo (sin muescas cóncavas)
            double stepX = 4.0;
            double stepY = 4.0;
            for (double lx = -halfL; lx <= maxFront + 0.01; lx = nextStep(lx, maxFront, stepX)) {
                double hw = contourHalfWidthAt(lx, halfL, halfW, barrelTip, barrelHW);
                boolean isFrontOrBackCap = (lx <= -halfL + 0.5) || (lx >= maxFront - 0.5);
                for (double ly = -hw; ly <= hw + 0.01; ly = nextStep(ly, hw, stepY)) {
                    boolean onEdge = isFrontOrBackCap || Math.abs(ly) >= hw - 0.5;
                    boolean onAxis = Math.abs(lx) < stepX || Math.abs(ly) < stepY;
                    if (!onEdge && !onAxis) {
                        continue;
                    }
                    double wx = targetX + lx * cos - ly * sin;
                    double wy = targetY + lx * sin + ly * cos;
                    if (map.isWall(wx, wy)) {
                        return false;
                    }
                }
            }
        }

        // 3. Colisión contorno vs contorno con otros tanques vivos
        if (allTanks != null) {
            double maxReach = Math.max(Math.hypot(halfL, halfW), barrelTip);
            for (Tank other : allTanks) {
                if (other == this || !other.isAlive()) {
                    continue;
                }
                double otherMaxReach = Math.max(
                        Math.hypot(other.baseState.getHullHalfLength(), other.baseState.getHullHalfWidth()),
                        other.weaponStrategy != null ? other.weaponStrategy.getBarrelTipOffset() : 0.0
                );
                // Descarte rápido por distancia máxima
                if (Math.hypot(targetX - other.x, targetY - other.y) > maxReach + otherMaxReach + 2.0) {
                    continue;
                }
                if (overlapsOtherTank(targetX, targetY, cos, sin, halfL, halfW, barrelTip, barrelHW, other)) {
                    return false;
                }
            }
        }
        return true;
    }

    private boolean overlapsOtherTank(double cx, double cy, double cos, double sin,
                                      double halfL, double halfW, double barrelTip, double barrelHW,
                                      Tank other) {
        // Verificar esquinas y puntos clave de este tanque dentro del contorno del otro
        double[][] samplePoints = {
                {-halfL, -halfW}, {-halfL, halfW}, {halfL, -halfW}, {halfL, halfW},
                {0.0, -halfW}, {0.0, halfW}, {-halfL, 0.0}, {halfL, 0.0}, {0.0, 0.0}
        };
        for (double[] pt : samplePoints) {
            double wx = cx + pt[0] * cos - pt[1] * sin;
            double wy = cy + pt[0] * sin + pt[1] * cos;
            if (other.containsPoint(wx, wy, 1.0)) {
                return true;
            }
        }
        if (barrelTip > halfL && barrelHW > 0.0) {
            double midBarrel = (halfL + barrelTip) * 0.5;
            double[][] barrelPts = {
                    {midBarrel, 0.0}, {barrelTip, -barrelHW}, {barrelTip, 0.0}, {barrelTip, barrelHW}
            };
            for (double[] pt : barrelPts) {
                double wx = cx + pt[0] * cos - pt[1] * sin;
                double wy = cy + pt[0] * sin + pt[1] * cos;
                if (other.containsPoint(wx, wy, 1.0)) {
                    return true;
                }
            }
        }
        return false;
    }

    private double nextStep(double current, double max, double step) {
        if (current >= max) {
            return max + 1.0;
        }
        return Math.min(max, current + step);
    }

    /**
     * Si el tanque cambió a un arma más larga o base más ancha justo pegado a una pared,
     * intenta desplazarlo suavemente unos píxeles hacia un espacio libre para no quedar rozando el muro.
     */
    public void ensureClearOfWalls(GameMap map, List<Tank> allTanks) {
        if (map == null || canOccupyPose(x, y, angle, map, allTanks)) {
            return;
        }
        double[] radii = {4.0, 8.0, 12.0, 16.0};
        for (double dist : radii) {
            for (int i = 0; i < 8; i++) {
                double dir = angle + Math.PI + (i * Math.PI / 4.0);
                double nx = x + Math.cos(dir) * dist;
                double ny = y + Math.sin(dir) * dist;
                if (canOccupyPose(nx, ny, angle, map, allTanks)) {
                    x = nx;
                    y = ny;
                    return;
                }
            }
        }
    }

    public int getPlayerId() { return playerId; }
    public int getTeamId() { return teamId; }
    public String getName() { return name; }
    public Color getBaseColor() { return baseColor; }
    public Color getCannonColor() { return cannonColor; }
    public boolean isBot() { return bot; }
    public double getX() { return x; }
    public double getY() { return y; }
    public double getAngle() { return angle; }
    public void setAngle(double angle) { this.angle = angle; }
    public boolean isAlive() { return alive; }
    public double getCollisionRadius() { return COLLISION_RADIUS; }
    public TankBaseState getBaseState() { return baseState; }
    public WeaponStrategy getWeaponStrategy() { return weaponStrategy; }
    public Tank getLastAttacker() { return lastAttacker; }
    public List<Projectile> getActiveProjectiles() { return activeProjectiles; }
}
