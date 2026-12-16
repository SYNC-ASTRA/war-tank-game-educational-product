package com.syncastra.patterns.command;

import java.awt.event.KeyEvent;

/**
 * Configuración de teclas asignadas a un jugador.
 *
 * <p>Al desacoplar las teclas físicas de las acciones mediante el patrón <b>Command</b>,
 * los usuarios pueden reconfigurar sus controles desde la pantalla de Ajustes sin tocar
 * la lógica de movimiento del tanque.
 */
public class InputBinding {

    private int forwardKey;
    private int backwardKey;
    private int rotateLeftKey;
    private int rotateRightKey;
    private int fireKey;

    public InputBinding(int forwardKey, int backwardKey, int rotateLeftKey, int rotateRightKey, int fireKey) {
        this.forwardKey = forwardKey;
        this.backwardKey = backwardKey;
        this.rotateLeftKey = rotateLeftKey;
        this.rotateRightKey = rotateRightKey;
        this.fireKey = fireKey;
    }

    /**
     * Controles por defecto para el Jugador 1 (WASD + Q).
     */
    public static InputBinding defaultPlayer1() {
        return new InputBinding(KeyEvent.VK_W, KeyEvent.VK_S, KeyEvent.VK_A, KeyEvent.VK_D, KeyEvent.VK_Q);
    }

    /**
     * Controles por defecto para el Jugador 2 (Flechas + M).
     */
    public static InputBinding defaultPlayer2() {
        return new InputBinding(KeyEvent.VK_UP, KeyEvent.VK_DOWN, KeyEvent.VK_LEFT, KeyEvent.VK_RIGHT, KeyEvent.VK_M);
    }

    public int getForwardKey() { return forwardKey; }
    public void setForwardKey(int forwardKey) { this.forwardKey = forwardKey; }

    public int getBackwardKey() { return backwardKey; }
    public void setBackwardKey(int backwardKey) { this.backwardKey = backwardKey; }

    public int getRotateLeftKey() { return rotateLeftKey; }
    public void setRotateLeftKey(int rotateLeftKey) { this.rotateLeftKey = rotateLeftKey; }

    public int getRotateRightKey() { return rotateRightKey; }
    public void setRotateRightKey(int rotateRightKey) { this.rotateRightKey = rotateRightKey; }

    public int getFireKey() { return fireKey; }
    public void setFireKey(int fireKey) { this.fireKey = fireKey; }

    public String formatSummary() {
        return KeyEvent.getKeyText(forwardKey) + "/" +
                KeyEvent.getKeyText(backwardKey) + "/" +
                KeyEvent.getKeyText(rotateLeftKey) + "/" +
                KeyEvent.getKeyText(rotateRightKey) + " | Disparo: " +
                KeyEvent.getKeyText(fireKey);
    }
}
