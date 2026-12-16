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
    private final String name;
    private final Color baseColor;
    private final Color cannonColor;
    private final boolean bot;
    private final GameEventBus eventBus;

    private double x;
    private double y;
    private double angle;
    private boolean alive = true;
    private double trackDistanceAccumulator = 0.0;
    private static final double TRACK_STAMP_STEP_PX = 9.0;

    private TankBaseState baseState;
    private WeaponStrategy weaponStrategy;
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
        this.playerId = playerId;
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
     * Actualiza el enfriamiento/animación del arma del tanque.
     */
    public void updateWeapon(double deltaSeconds) {
        if (weaponStrategy != null) {
            weaponStrategy.update(deltaSeconds);
        }
    }

    /**
     * Rota el tanque y delega el guiado de proyectiles activos (ej. cohete) a la estrategia del arma.
     *
     * @param direction    -1 para izquierda, +1 para derecha.
     * @param deltaSeconds Tiempo transcurrido en segundos.
     */
    public void rotate(double direction, double deltaSeconds) {
        if (!alive) {
            return;
        }
        double angleDelta = direction * baseState.getRotationSpeedRadPerSec() * deltaSeconds;
        this.angle += angleDelta;
        weaponStrategy.steerActiveProjectiles(angleDelta, activeProjectiles);
    }

    /**
     * Desplaza el tanque hacia adelante (+1) o atrás (-1) con deslizamiento suave contra muros.
     *
     * @param direction    +1 adelante, -1 atrás.
     * @param deltaSeconds Tiempo transcurrido en segundos.
     * @param map          Mapa compuesto para detección de colisiones.
     * @param allTanks     Todos los tanques en el campo para evitar solapamientos.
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

        if (canOccupy(targetX, targetY, map, allTanks)) {
            x = targetX;
            y = targetY;
        } else {
            // Deslizamiento por eje independiente para evitar que el tanque se atasque en esquinas
            if (canOccupy(targetX, y, map, allTanks)) {
                x = targetX;
            }
            if (canOccupy(x, targetY, map, allTanks)) {
                y = targetY;
            }
        }

        double moved = Math.hypot(x - prevX, y - prevY);
        if (moved > 0.01) {
            trackDistanceAccumulator += moved;
        }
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
        if (!alive || rawDamage <= 0) {
            return false;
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
     * Renderiza información de depuración (hitboxes y vector de dirección) al activar F1.
     */
    public void renderDebug(Graphics2D g2d) {
        if (!alive) {
            return;
        }
        int r = (int) Math.round(COLLISION_RADIUS);
        g2d.setColor(new Color(239, 68, 68, 180));
        g2d.drawOval((int) Math.round(x) - r, (int) Math.round(y) - r, r * 2, r * 2);

        // Vector de dirección frontal
        g2d.setColor(new Color(34, 197, 94, 210));
        g2d.drawLine((int) x, (int) y,
                (int) (x + Math.cos(angle) * 34),
                (int) (y + Math.sin(angle) * 34));
    }

    private boolean canOccupy(double targetX, double targetY, GameMap map, List<Tank> allTanks) {
        if (map != null && map.collidesWithCircle(targetX, targetY, COLLISION_RADIUS)) {
            return false;
        }
        if (allTanks != null) {
            double minTankDist = COLLISION_RADIUS * 2.0;
            for (Tank other : allTanks) {
                if (other != this && other.isAlive()) {
                    if (Math.hypot(targetX - other.x, targetY - other.y) < minTankDist) {
                        return false;
                    }
                }
            }
        }
        return true;
    }

    public int getPlayerId() { return playerId; }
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
    public List<Projectile> getActiveProjectiles() { return activeProjectiles; }
}
