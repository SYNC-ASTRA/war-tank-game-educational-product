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

    private BufferedImage styledMapImage;
    private final BufferedImage rawMapImage;
    private final int width;
    private final int height;
    private final boolean[][] wallGrid;
    private final MapTheme theme;
    private final boolean classicStyle;

    /**
     * Construye una capa de laberinto a partir de una imagen PNG, precalculando la matriz O(1)
     * y generando la apariencia visual (bioma táctico con relieve o clásico original).
     */
    public ImageMazeLayer(BufferedImage mapImage) {
        this(mapImage, MapTheme.URBAN_CONCRETE, false);
    }

    public ImageMazeLayer(BufferedImage mapImage, boolean classicStyle) {
        this(mapImage, MapTheme.URBAN_CONCRETE, classicStyle);
    }

    public ImageMazeLayer(BufferedImage mapImage, MapTheme theme, boolean classicStyle) {
        this.theme = theme != null ? theme : MapTheme.URBAN_CONCRETE;
        this.classicStyle = classicStyle;
        if (mapImage == null) {
            this.width = 1280;
            this.height = 720;
            this.rawMapImage = createFallbackMap(width, height);
        } else {
            this.rawMapImage = mapImage;
            this.width = mapImage.getWidth();
            this.height = mapImage.getHeight();
        }
        this.wallGrid = buildWallGrid(this.rawMapImage);
        this.styledMapImage = buildRenderedMapImage();
    }

    /**
     * Despeja muros interiores dentro de las franjas verticales laterales (izquierda y derecha)
     * preservando intacto el marco exterior y todo el laberinto central. Usado en Batalla 5 vs 5.
     */
    public void clearInteriorVerticalStrips(int stripEndX, int borderThickness) {
        int safeBorder = Math.max(16, borderThickness);
        int leftEnd = Math.min(width / 3, stripEndX);
        int rightStart = Math.max((2 * width) / 3, width - stripEndX);

        for (int y = safeBorder; y < height - safeBorder; y++) {
            for (int x = safeBorder; x <= leftEnd; x++) {
                wallGrid[y][x] = false;
            }
            for (int x = rightStart; x < width - safeBorder; x++) {
                wallGrid[y][x] = false;
            }
        }
        this.styledMapImage = buildRenderedMapImage();
    }

    private BufferedImage buildRenderedMapImage() {
        if (classicStyle) {
            BufferedImage classic = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
            int white = Color.WHITE.getRGB();
            int black = Color.BLACK.getRGB();
            for (int y = 0; y < height; y++) {
                for (int x = 0; x < width; x++) {
                    classic.setRGB(x, y, wallGrid[y][x] ? black : white);
                }
            }
            return classic;
        }
        return buildStyledMapImage();
    }

    private BufferedImage buildStyledMapImage() {
        BufferedImage styled = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);

        int floorBase = theme.getFloorBase();
        int floorAccent = theme.getFloorAccent();
        int floorGrain = theme.getFloorGrain();
        int shadowColor = theme.getShadowColor();
        int wallMain = theme.getWallMain();
        int wallHighlight = theme.getWallHighlight();
        int wallBorder = theme.getWallBorder();
        int pattern = theme.getPatternStyle();

        // Renderizar suelo según el patrón propio del bioma del mapa + muros biselados con sombra
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                if (wallGrid[y][x]) {
                    boolean topEdge = (y == 0 || !wallGrid[y - 1][x]);
                    boolean leftEdge = (x == 0 || !wallGrid[y][x - 1]);
                    boolean bottomEdge = (y == height - 1 || !wallGrid[y + 1][x]);
                    boolean rightEdge = (x == width - 1 || !wallGrid[y][x + 1]);

                    if (bottomEdge || rightEdge) {
                        styled.setRGB(x, y, wallBorder);
                    } else if (topEdge || leftEdge) {
                        styled.setRGB(x, y, wallHighlight);
                    } else {
                        styled.setRGB(x, y, wallMain);
                    }
                } else {
                    boolean inShadow = (y >= 3 && x >= 3 && wallGrid[y - 3][x - 3])
                            || (y >= 2 && x >= 2 && wallGrid[y - 2][x - 2]);
                    if (inShadow) {
                        styled.setRGB(x, y, shadowColor);
                    } else if (isBiomeAccentPixel(x, y, pattern)) {
                        styled.setRGB(x, y, floorAccent);
                    } else if (((x * 31 + y * 17) & 15) == 0) {
                        styled.setRGB(x, y, floorGrain);
                    } else {
                        styled.setRGB(x, y, floorBase);
                    }
                }
            }
        }
        return styled;
    }

    private boolean isBiomeAccentPixel(int x, int y, int pattern) {
        return switch (pattern) {
            case 1 -> ((y + (int) (Math.sin(x * 0.03) * 6)) % 28) == 0; // Dunas de arena
            case 2 -> ((x + y) % 44 == 0) || ((x - y + 2000) % 64 == 0); // Grietas/cristales de hielo
            case 3 -> (((x / 16) + (y / 16)) % 2 == 0) && ((x % 16 == 0) || (y % 16 == 0)); // Trama selva/militar
            case 4 -> (y % 24 == 0) || (((x + ((y / 24) % 2) * 24) % 48) == 0); // Placas metálicas escalonadas
            case 5 -> (x % 40 == 0) || (y % 40 == 0) || (x % 40 == 20 && y % 40 == 20); // Cuadrícula cyber
            default -> (x % 32 == 0) || (y % 32 == 0); // Losas de concreto urbano
        };
    }

    public MapTheme getTheme() {
        return theme;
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
        g2d.drawImage(styledMapImage, 0, 0, null);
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
