package com.syncastra.patterns.builder;

import com.syncastra.domain.PlayerProfile;
import com.syncastra.domain.Tank;
import com.syncastra.patterns.observer.GameEvent;
import com.syncastra.patterns.observer.GameEventBus;
import com.syncastra.patterns.observer.GameEventType;
import com.syncastra.patterns.state.tank.DefaultBaseState;
import com.syncastra.patterns.state.tank.TankBaseState;
import com.syncastra.patterns.strategy.weapon.DefaultCannon;
import com.syncastra.patterns.strategy.weapon.WeaponStrategy;

import java.awt.Color;

/**
 * Constructor fluido (<b>Builder</b>) para crear instancias válidas de {@link Tank}.
 *
 * <p><b>¿Qué problema resuelve?</b>
 * Evita constructores telescópicos con 10+ parámetros difíciles de leer y garantiza valores
 * seguros por defecto para tanques humanos y bots.
 */
public class TankBuilder {

    private int playerId = 1;
    private int teamId = 0;
    private String name = "Jugador";
    private double x = 100.0;
    private double y = 100.0;
    private double angle = 0.0;
    private Color baseColor = new Color(56, 189, 108);
    private Color cannonColor = new Color(250, 204, 21);
    private boolean bot = false;
    private TankBaseState baseState = new DefaultBaseState();
    private WeaponStrategy weaponStrategy = new DefaultCannon();
    private GameEventBus eventBus;

    /**
     * Precarga identidad, colores y bandera de IA desde un {@link PlayerProfile}.
     */
    public TankBuilder fromProfile(PlayerProfile profile) {
        if (profile != null) {
            this.playerId = profile.getId();
            this.name = profile.getName();
            this.baseColor = profile.getBaseColor();
            this.cannonColor = profile.getCannonColor();
            this.bot = profile.isBot();
        }
        return this;
    }

    public TankBuilder withPlayerId(int playerId) {
        this.playerId = playerId;
        return this;
    }

    public TankBuilder withTeamId(int teamId) {
        this.teamId = teamId;
        return this;
    }

    public TankBuilder withName(String name) {
        if (name != null && !name.isBlank()) {
            this.name = name.trim();
        }
        return this;
    }

    public TankBuilder atPosition(double x, double y) {
        this.x = x;
        this.y = y;
        return this;
    }

    public TankBuilder facingAngle(double angle) {
        this.angle = angle;
        return this;
    }

    public TankBuilder withColors(Color baseColor, Color cannonColor) {
        if (baseColor != null) {
            this.baseColor = baseColor;
        }
        if (cannonColor != null) {
            this.cannonColor = cannonColor;
        }
        return this;
    }

    public TankBuilder asBot(boolean bot) {
        this.bot = bot;
        return this;
    }

    public TankBuilder withBaseState(TankBaseState baseState) {
        if (baseState != null) {
            this.baseState = baseState;
        }
        return this;
    }

    public TankBuilder withWeapon(WeaponStrategy weaponStrategy) {
        if (weaponStrategy != null) {
            this.weaponStrategy = weaponStrategy;
        }
        return this;
    }

    public TankBuilder withEventBus(GameEventBus eventBus) {
        this.eventBus = eventBus;
        return this;
    }

    /**
     * Ensambla y devuelve el {@link Tank} configurado, publicando su creación en el bus de eventos.
     */
    public Tank build() {
        Tank tank = new Tank(
                playerId,
                teamId,
                name,
                x,
                y,
                angle,
                baseColor,
                cannonColor,
                bot,
                baseState,
                weaponStrategy,
                eventBus
        );
        if (eventBus != null) {
            eventBus.publish(GameEvent.of(
                    GameEventType.TANK_SPAWNED,
                    "Builder",
                    TankBuilder.class.getSimpleName(),
                    "Tanque '" + name + "' construido (" + (bot ? "IA" : "Humano") + ")",
                    tank
            ));
        }
        return tank;
    }
}
