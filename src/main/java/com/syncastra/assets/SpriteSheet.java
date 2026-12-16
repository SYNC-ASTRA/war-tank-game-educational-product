package com.syncastra.assets;

import java.awt.Color;
import java.awt.image.BufferedImage;

/**
 * Representa una hoja de sprites (spritesheet) horizontal dividida en fotogramas iguales.
 *
 * <p>Permite cargar animaciones (cohete, mina parpadeante, explosión, cañón de cohete)
 * desde una sola imagen optimizada y reutilizar cada fotograma mediante el patrón Flyweight.
 */
public class SpriteSheet {

    private final BufferedImage[] frames;

    /**
     * Crea una hoja de sprites recortando una imagen horizontal en {@code frameCount} fotogramas.
     *
     * @param sheet      Imagen completa del spritesheet.
     * @param frameCount Número de fotogramas horizontales.
     */
    public SpriteSheet(BufferedImage sheet, int frameCount) {
        this(sheet, frameCount, 0);
    }

    /**
     * Crea una hoja de sprites recortando y normalizando la rotación de cada fotograma.
     *
     * @param sheet           Imagen completa del spritesheet.
     * @param frameCount      Número de fotogramas horizontales.
     * @param rotationDegrees Rotación de normalización en grados (0, 90 o 180).
     */
    public SpriteSheet(BufferedImage sheet, int frameCount, int rotationDegrees) {
        if (sheet == null || frameCount <= 0) {
            this.frames = new BufferedImage[0];
            return;
        }

        int frameWidth = sheet.getWidth() / frameCount;
        int frameHeight = sheet.getHeight();
        this.frames = new BufferedImage[frameCount];

        for (int i = 0; i < frameCount; i++) {
            BufferedImage sub = sheet.getSubimage(i * frameWidth, 0, frameWidth, frameHeight);
            // Copiar a un BufferedImage independiente para evitar retener toda la hoja en memoria
            BufferedImage copy = new BufferedImage(frameWidth, frameHeight, BufferedImage.TYPE_INT_ARGB);
            copy.getGraphics().drawImage(sub, 0, 0, null);

            if (rotationDegrees == 90) {
                copy = SpriteRecolor.rotate90Clockwise(copy);
            } else if (rotationDegrees == 180) {
                copy = SpriteRecolor.rotate180(copy);
            }

            this.frames[i] = copy;
        }
    }

    private SpriteSheet(BufferedImage[] frames) {
        this.frames = frames;
    }

    /**
     * Devuelve el fotograma en el índice especificado.
     *
     * @param index Índice del fotograma (0-based).
     * @return Imagen del fotograma o {@code null} si la hoja está vacía.
     */
    public BufferedImage getFrame(int index) {
        if (frames.length == 0) {
            return null;
        }
        int safeIndex = Math.floorMod(index, frames.length);
        return frames[safeIndex];
    }

    /**
     * Devuelve la cantidad total de fotogramas.
     *
     * @return Número de fotogramas disponibles.
     */
    public int getFrameCount() {
        return frames.length;
    }

    /**
     * Genera una copia recoloreada de todos los fotogramas de esta hoja de sprites.
     *
     * @param color Color de tinte a aplicar.
     * @return Nueva instancia de {@link SpriteSheet} con los fotogramas recoloreados.
     */
    public SpriteSheet recolor(Color color) {
        BufferedImage[] tinted = new BufferedImage[frames.length];
        for (int i = 0; i < frames.length; i++) {
            tinted[i] = SpriteRecolor.recolorPixelArt(frames[i], color);
        }
        return new SpriteSheet(tinted);
    }
}
