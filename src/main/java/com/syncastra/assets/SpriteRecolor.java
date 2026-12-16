package com.syncastra.assets;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;

/**
 * Utilidad de procesamiento de sprites pixel-art.
 *
 * <p>Aplica recoloreo preservando sombras, brillos y luces de acento (LEDs verdes o rojos)
 * mediante análisis de saturación y luminancia en lugar de reemplazar píxeles planos.
 * También normaliza la orientación de los assets para que todos apunten hacia el Este (0 rad).
 */
public final class SpriteRecolor {

    // Umbral máximo de saturación para considerar que un píxel es escala de grises teñible
    private static final float MAX_RECOLOR_SATURATION = 0.18f;
    // Umbral mínimo de luminancia para no teñir bordes negros ni contornos oscuros
    private static final float MIN_RECOLOR_LUMINANCE = 0.22f;

    private SpriteRecolor() {
        // Clase utilitaria no instanciable
    }

    /**
     * Recolorea las zonas en escala de grises de un sprite pixel-art manteniendo el sombreado
     * original y respetando tanto la transparencia como los detalles de color (luces/LEDs).
     *
     * @param source   Imagen original en formato ARGB.
     * @param tintColor Color elegido por el jugador.
     * @return Nueva imagen recoloreada, o {@code null} si la imagen origen es nula.
     */
    public static BufferedImage recolorPixelArt(BufferedImage source, Color tintColor) {
        if (source == null || tintColor == null) {
            return source;
        }

        int width = source.getWidth();
        int height = source.getHeight();
        BufferedImage result = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);

        float[] hsb = new float[3];
        int tintR = tintColor.getRed();
        int tintG = tintColor.getGreen();
        int tintB = tintColor.getBlue();

        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int argb = source.getRGB(x, y);
                int alpha = (argb >>> 24) & 0xFF;

                // Mantener píxeles completamente transparentes sin cambios
                if (alpha == 0) {
                    result.setRGB(x, y, argb);
                    continue;
                }

                int r = (argb >>> 16) & 0xFF;
                int g = (argb >>> 8) & 0xFF;
                int b = argb & 0xFF;

                Color.RGBtoHSB(r, g, b, hsb);
                float saturation = hsb[1];
                float luminance = (0.299f * r + 0.587f * g + 0.114f * b) / 255.0f;

                // Solo teñir píxeles neutrales (grises/blancos) por encima del contorno negro
                if (saturation <= MAX_RECOLOR_SATURATION && luminance >= MIN_RECOLOR_LUMINANCE) {
                    // Multiplicar el color elegido por la luminancia para conservar el sombreado pixel-art
                    int newR = clampChannel(Math.round(tintR * luminance));
                    int newG = clampChannel(Math.round(tintG * luminance));
                    int newB = clampChannel(Math.round(tintB * luminance));

                    int finalArgb = (alpha << 24) | (newR << 16) | (newG << 8) | newB;
                    result.setRGB(x, y, finalArgb);
                } else {
                    // Preservar contornos negros y detalles de color (LEDs rojos, brillos verdes, etc.)
                    result.setRGB(x, y, argb);
                }
            }
        }

        return result;
    }

    /**
     * Rota una imagen 90 grados en sentido horario.
     * Se usa para normalizar sprites dibujados mirando hacia arriba (-90°) para que apunten a 0°.
     *
     * @param source Imagen original.
     * @return Nueva imagen rotada 90° en sentido horario.
     */
    public static BufferedImage rotate90Clockwise(BufferedImage source) {
        if (source == null) {
            return null;
        }
        int width = source.getWidth();
        int height = source.getHeight();
        BufferedImage rotated = new BufferedImage(height, width, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2d = rotated.createGraphics();
        AffineTransform transform = new AffineTransform();
        transform.translate(height, 0);
        transform.rotate(Math.PI / 2.0);
        g2d.drawImage(source, transform, null);
        g2d.dispose();
        return rotated;
    }

    /**
     * Rota una imagen 180 grados.
     * Se usa para normalizar sprites dibujados mirando hacia la izquierda (180°) hacia 0°.
     *
     * @param source Imagen original.
     * @return Nueva imagen rotada 180°.
     */
    public static BufferedImage rotate180(BufferedImage source) {
        if (source == null) {
            return null;
        }
        int width = source.getWidth();
        int height = source.getHeight();
        BufferedImage rotated = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2d = rotated.createGraphics();
        AffineTransform transform = new AffineTransform();
        transform.translate(width, height);
        transform.rotate(Math.PI);
        g2d.drawImage(source, transform, null);
        g2d.dispose();
        return rotated;
    }

    private static int clampChannel(int value) {
        return Math.max(0, Math.min(255, value));
    }
}
