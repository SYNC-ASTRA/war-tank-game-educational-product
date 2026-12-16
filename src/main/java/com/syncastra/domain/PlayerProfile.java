package com.syncastra.domain;

import java.awt.Color;

/**
 * Perfil de configuración de un participante (jugador humano o bot).
 *
 * <p>Reemplaza los antiguos campos estáticos globales de {@code TankColorData}.
 */
public class PlayerProfile {

    private final int id;
    private String name;
    private Color baseColor;
    private Color cannonColor;
    private boolean bot;
    private boolean hardAi;

    public PlayerProfile(int id, String name, Color baseColor, Color cannonColor, boolean bot, boolean hardAi) {
        this.id = id;
        this.name = (name == null || name.isBlank()) ? ("Jugador " + id) : name.trim();
        this.baseColor = baseColor != null ? baseColor : Color.GREEN;
        this.cannonColor = cannonColor != null ? cannonColor : Color.YELLOW;
        this.bot = bot;
        this.hardAi = hardAi;
    }

    public int getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        if (name != null && !name.isBlank()) {
            this.name = name.trim();
        }
    }

    public Color getBaseColor() {
        return baseColor;
    }

    public void setBaseColor(Color baseColor) {
        if (baseColor != null) {
            this.baseColor = baseColor;
        }
    }

    public Color getCannonColor() {
        return cannonColor;
    }

    public void setCannonColor(Color cannonColor) {
        if (cannonColor != null) {
            this.cannonColor = cannonColor;
        }
    }

    public boolean isBot() {
        return bot;
    }

    public void setBot(boolean bot) {
        this.bot = bot;
    }

    public boolean isHardAi() {
        return hardAi;
    }

    public void setHardAi(boolean hardAi) {
        this.hardAi = hardAi;
    }
}
