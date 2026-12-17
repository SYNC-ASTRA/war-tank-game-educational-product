package com.syncastra.patterns.state.tank;

import com.syncastra.assets.AssetManager;

import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

/**
 * Estado concreto <b>Base Estándar</b> del tanque (rápido, ágil, 100 HP).
 *
 * <p><b>Patrón aplicado: State.</b>
 */
public class DefaultBaseState implements TankBaseState {

    private static final int MAX_HEALTH = 100;
    private static final double MOVE_SPEED_PX_SEC = 215.0;
    private static final double ROTATION_SPEED_RAD_SEC = 4.2;
    private static final double DAMAGE_MULTIPLIER = 0.90; // 10% resistencia base
    private static final Font NAME_FONT = new Font("SansSerif", Font.BOLD, 11);

    private int currentHealth = MAX_HEALTH;

    @Override
    public String getStateName() {
        return "Base Estándar";
    }

    @Override
    public int getCurrentHealth() {
        return currentHealth;
    }

    @Override
    public int getMaxHealth() {
        return MAX_HEALTH;
    }

    @Override
    public double getMoveSpeedPxPerSec() {
        return MOVE_SPEED_PX_SEC;
    }

    @Override
    public double getRotationSpeedRadPerSec() {
        return ROTATION_SPEED_RAD_SEC;
    }

    @Override
    public double getDamageMultiplier() {
        return DAMAGE_MULTIPLIER;
    }

    @Override
    public double getHullHalfLength() {
        return 23.5;
    }

    @Override
    public double getHullHalfWidth() {
        return 16.5;
    }

    @Override
    public int applyDamage(int rawDamage) {
        int effective = Math.max(1, (int) Math.round(rawDamage * DAMAGE_MULTIPLIER));
        currentHealth = Math.max(0, currentHealth - effective);
        return effective;
    }

    @Override
    public int heal(int amount) {
        if (amount <= 0 || currentHealth >= MAX_HEALTH) {
            return 0;
        }
        int before = currentHealth;
        currentHealth = Math.min(MAX_HEALTH, currentHealth + amount);
        return currentHealth - before;
    }

    @Override
    public BufferedImage getSprite(Color baseColor) {
        return AssetManager.getInstance().getTintedSprite(AssetManager.BASE_DEFAULT, baseColor);
    }

    @Override
    public void renderHealthBar(Graphics2D g2d, double x, double y, String playerName, Color accentColor) {
        drawBar(g2d, x, y, playerName, currentHealth, MAX_HEALTH, 46, new Color(34, 197, 94));
    }

    /**
     * Helper compartido para renderizar la barra de salud con contorno y etiqueta legible.
     */
    static void drawBar(Graphics2D g2d, double x, double y, String playerName,
                        int current, int max, int barWidth, Color fillColor) {
        int barHeight = 6;
        int bx = (int) Math.round(x - barWidth / 2.0);
        int by = (int) Math.round(y - 36);

        g2d.setColor(new Color(15, 23, 42, 210));
        g2d.fillRoundRect(bx - 1, by - 1, barWidth + 2, barHeight + 2, 4, 4);

        g2d.setColor(new Color(185, 28, 28));
        g2d.fillRoundRect(bx, by, barWidth, barHeight, 3, 3);

        int filledWidth = (int) Math.round(barWidth * Math.max(0.0, (double) current / max));
        g2d.setColor(fillColor);
        g2d.fillRoundRect(bx, by, filledWidth, barHeight, 3, 3);

        if (playerName != null && !playerName.isBlank()) {
            g2d.setFont(NAME_FONT);
            FontMetrics fm = g2d.getFontMetrics();
            int textWidth = fm.stringWidth(playerName);
            int tx = (int) Math.round(x - textWidth / 2.0);
            int ty = by - 5;

            // Sombra sutil para garantizar legibilidad sobre fondo blanco o negro
            g2d.setColor(new Color(15, 23, 42, 220));
            g2d.drawString(playerName, tx + 1, ty + 1);
            g2d.setColor(new Color(30, 41, 59));
            g2d.drawString(playerName, tx, ty);
        }
    }
}
