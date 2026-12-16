package com.syncastra.assets;

import java.awt.image.BufferedImage;

/**
 * Controlador ligero de animación basado en {@code deltaTime}.
 *
 * <p>Permite reproducir animaciones continuas (como llamas de cohete o minas parpadeantes)
 * o animaciones de un solo ciclo (como explosiones), independientemente de los FPS del equipo.
 */
public class SpriteAnimation {

    private final SpriteSheet sheet;
    private final double frameDurationSeconds;
    private final boolean loop;

    private double elapsedTime;
    private int currentFrameIndex;
    private boolean finished;

    /**
     * Crea una nueva instancia de animación sobre una hoja de sprites compartida.
     *
     * @param sheet                Hoja de sprites con los fotogramas.
     * @param frameDurationSeconds Duración de cada fotograma en segundos.
     * @param loop                 {@code true} si la animación se repite indefinidamente.
     */
    public SpriteAnimation(SpriteSheet sheet, double frameDurationSeconds, boolean loop) {
        this.sheet = sheet;
        this.frameDurationSeconds = Math.max(0.01, frameDurationSeconds);
        this.loop = loop;
        this.elapsedTime = 0.0;
        this.currentFrameIndex = 0;
        this.finished = (sheet == null || sheet.getFrameCount() == 0);
    }

    /**
     * Avanza la animación usando el tiempo transcurrido desde el último fotograma.
     *
     * @param deltaSeconds Tiempo transcurrido en segundos.
     */
    public void update(double deltaSeconds) {
        if (finished || sheet == null || sheet.getFrameCount() <= 1) {
            return;
        }

        elapsedTime += deltaSeconds;
        while (elapsedTime >= frameDurationSeconds) {
            elapsedTime -= frameDurationSeconds;
            currentFrameIndex++;
            if (currentFrameIndex >= sheet.getFrameCount()) {
                if (loop) {
                    currentFrameIndex = 0;
                } else {
                    currentFrameIndex = sheet.getFrameCount() - 1;
                    finished = true;
                    break;
                }
            }
        }
    }

    /**
     * Obtiene la imagen del fotograma actual.
     *
     * @return Fotograma actual o {@code null} si no hay fotogramas.
     */
    public BufferedImage getCurrentFrame() {
        if (sheet == null || sheet.getFrameCount() == 0) {
            return null;
        }
        return sheet.getFrame(currentFrameIndex);
    }

    /**
     * Indica si una animación no cíclica ya terminó.
     *
     * @return {@code true} si finalizó.
     */
    public boolean isFinished() {
        return finished;
    }

    /**
     * Reinicia la animación al primer fotograma.
     */
    public void reset() {
        this.elapsedTime = 0.0;
        this.currentFrameIndex = 0;
        this.finished = (sheet == null || sheet.getFrameCount() == 0);
    }
}
