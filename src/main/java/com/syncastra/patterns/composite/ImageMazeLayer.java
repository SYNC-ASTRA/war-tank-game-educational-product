package com.syncastra.patterns.composite;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

/**
 * Hoja (Leaf) del patrón <b>Composite</b> que representa la capa base de muros de un laberinto PNG.
 *
 * <p><b>Optimización clave:</b> Al construirse, precalcula una matriz booleana {@code wallGrid[y][x]}
 * en memoria, logrando detección de colisiones en tiempo constante <b>O(1)</b> sin instanciar
 * objetos {@link Color} durante el game loop.
 */
public class ImageMazeLayer implements MapElement {

    private static final int DARK_THRESHOLD = 60;

    private final BufferedImage mapImage;
    private final int width;
    private final int height;
    private final boolean[][] wallGrid;

    /**
     * Construye una capa de laberinto a partir de una imagen PNG.
     *
     * @param mapImage Imagen del laberinto donde los píxeles oscuros representan muros.
     */
    public ImageMazeLayer(BufferedImage mapImage) {
        if (mapImage == null) {
            // Mapa de respaldo vacío de 1280x720 con bordes sólidos
            this.width = 1280;
            this.height = 720;
            this.mapImage = createFallbackMap(width, height);
        } else {
            this.mapImage = mapImage;
            this.width = mapImage.getWidth();
            this.height = mapImage.getHeight();
        }
        this.wallGrid = buildWallGrid(this.mapImage);
    }

    private BufferedImage createFallbackMap(int w, int h) {
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, w, h);
        g.setColor(Color.BLACK);
        g.fillRect(0, 0, w, 16);
        g.fillRect(0, h - 16, w, 16);
        g.fillRect(0, 0, 16, h);
        g.fillRect(w - 16, 0, 16, h);
        g.dispose();
        return img;
    }

    private boolean[][] buildWallGrid(BufferedImage img) {
        boolean[][] grid = new boolean[height][width];
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int argb = img.getRGB(x, y);
                int r = (argb >>> 16) & 0xFF;
                int g = (argb >>> 8) & 0xFF;
                int b = argb & 0xFF;
                grid[y][x] = (r < DARK_THRESHOLD && g < DARK_THRESHOLD && b < DARK_THRESHOLD);
            }
        }
        return grid;
    }

    @Override
    public void render(Graphics2D g2d) {
        g2d.drawImage(mapImage, 0, 0, null);
    }

    @Override
    public boolean collidesWithPoint(double x, double y) {
        int px = (int) Math.round(x);
        int py = (int) Math.round(y);
        if (px < 0 || px >= width || py < 0 || py >= height) {
            return true;
        }
        return wallGrid[py][px];
    }

    @Override
    public boolean collidesWithCircle(double centerX, double centerY, double radius) {
        // Escaneo exhaustivo dentro del círculo con paso de 2 px (los muros miden >= 6 px).
        // Garantiza que ningún muro delgado quede entre puntos de muestreo al spawnear o moverse.
        int minX = (int) Math.floor(centerX - radius);
        int maxX = (int) Math.ceil(centerX + radius);
        int minY = (int) Math.floor(centerY - radius);
        int maxY = (int) Math.ceil(centerY + radius);
        double rSquared = radius * radius;

        if (minX < 0 || maxX >= width || minY < 0 || maxY >= height) {
            return true;
        }

        for (int py = minY; py <= maxY; py += 2) {
            double dy = py - centerY;
            double dy2 = dy * dy;
            for (int px = minX; px <= maxX; px += 2) {
                double dx = px - centerX;
                if (dx * dx + dy2 <= rSquared && wallGrid[py][px]) {
                    return true;
                }
            }
        }
        return collidesWithPoint(centerX, centerY);
    }

    public int getWidth() {
        return width;
    }

    public int getHeight() {
        return height;
    }
}
