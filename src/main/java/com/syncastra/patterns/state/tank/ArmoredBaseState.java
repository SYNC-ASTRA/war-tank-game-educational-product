package com.syncastra.patterns.state.tank;

import com.syncastra.assets.AssetManager;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

/**
 * Estado concreto <b>Base Blindada</b> del tanque (200 HP, 35% de mitigación de daño, más pesada).
 *
 * <p><b>Patrón aplicado: State.</b>
 * Se activa cuando el tanque recoge el power-up de Armadura ({@code ArmorSkill}).
 */
public class ArmoredBaseState implements TankBaseState {

    private static final int MAX_HEALTH = 200;
    private static final double MOVE_SPEED_PX_SEC = 175.0;
    private static final double ROTATION_SPEED_RAD_SEC = 3.5;
    private static final double DAMAGE_MULTIPLIER = 0.65; // 35% resistencia real al daño

    private int currentHealth = MAX_HEALTH;

    @Override
    public String getStateName() {
        return "Base Blindada";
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
        return 25.0;
    }

    @Override
    public double getHullHalfWidth() {
        return 18.5;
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
        return AssetManager.getInstance().getTintedSprite(AssetManager.BASE_ARMORED, baseColor);
    }

    @Override
    public void renderHealthBar(Graphics2D g2d, double x, double y, String playerName, Color accentColor) {
        DefaultBaseState.drawBar(g2d, x, y, playerName, currentHealth, MAX_HEALTH, 68, new Color(56, 189, 248));
    }
}
