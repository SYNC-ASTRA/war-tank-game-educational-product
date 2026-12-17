package com.syncastra.patterns.composite;

import java.awt.Color;

/**
 * Biomas visuales diferenciados para el suelo y los muros de los 12 laberintos.
 *
 * <p>Cada mapa tiene no solo un trazado único de muros, sino también un suelo y paleta
 * propios (Concreto, Desierto, Ártico, Campo Militar, Industrial, Cyber) manteniendo
 * alto contraste para tanques, huellas de orugas, proyectiles y explosiones.
 */
public enum MapTheme {
    URBAN_CONCRETE(
            "Concreto",
            new Color(216, 212, 202), new Color(200, 196, 186), new Color(208, 204, 194),
            new Color(165, 160, 150), new Color(51, 65, 85), new Color(100, 116, 139), new Color(15, 23, 42),
            0 // Losas 32x32
    ),
    DESERT_SAND(
            "Desierto",
            new Color(235, 214, 174), new Color(220, 196, 152), new Color(228, 205, 163),
            new Color(184, 158, 118), new Color(120, 74, 42), new Color(166, 112, 68), new Color(68, 38, 18),
            1 // Ondas de arena
    ),
    ARCTIC_ICE(
            "Ártico",
            new Color(218, 234, 246), new Color(196, 218, 236), new Color(208, 226, 241),
            new Color(152, 178, 202), new Color(36, 62, 88), new Color(96, 140, 178), new Color(15, 32, 52),
            2 // Patrón cristalino diagonal
    ),
    MILITARY_FOREST(
            "Selva",
            new Color(188, 206, 170), new Color(170, 190, 152), new Color(179, 198, 161),
            new Color(132, 148, 118), new Color(54, 72, 52), new Color(96, 118, 88), new Color(24, 36, 24),
            3 // Trama orgánica
    ),
    INDUSTRIAL_STEEL(
            "Industrial",
            new Color(194, 198, 206), new Color(174, 180, 190), new Color(184, 189, 198),
            new Color(136, 140, 150), new Color(68, 64, 60), new Color(180, 128, 56), new Color(28, 25, 23),
            4 // Placas alternadas tipo ladrillo metálico
    ),
    CYBER_LAB(
            "Cyber",
            new Color(196, 208, 224), new Color(172, 190, 214), new Color(186, 200, 218),
            new Color(136, 152, 174), new Color(30, 41, 59), new Color(56, 189, 248), new Color(15, 23, 42),
            5 // Cuadrícula tecnológica 40x40
    );

    private final String displayName;
    private final int floorBase;
    private final int floorAccent;
    private final int floorGrain;
    private final int shadowColor;
    private final int wallMain;
    private final int wallHighlight;
    private final int wallBorder;
    private final int patternStyle;

    MapTheme(String displayName, Color floorBase, Color floorAccent, Color floorGrain,
             Color shadowColor, Color wallMain, Color wallHighlight, Color wallBorder, int patternStyle) {
        this.displayName = displayName;
        this.floorBase = floorBase.getRGB();
        this.floorAccent = floorAccent.getRGB();
        this.floorGrain = floorGrain.getRGB();
        this.shadowColor = shadowColor.getRGB();
        this.wallMain = wallMain.getRGB();
        this.wallHighlight = wallHighlight.getRGB();
        this.wallBorder = wallBorder.getRGB();
        this.patternStyle = patternStyle;
    }

    /**
     * Selecciona un bioma consistente según el número de mapa (1..12).
     */
    public static MapTheme forMapNumber(int mapNumber) {
        MapTheme[] values = values();
        if (mapNumber <= 0) {
            return URBAN_CONCRETE;
        }
        return values[(mapNumber - 1) % values.length];
    }

    public String getDisplayName() { return displayName; }
    public int getFloorBase() { return floorBase; }
    public int getFloorAccent() { return floorAccent; }
    public int getFloorGrain() { return floorGrain; }
    public int getShadowColor() { return shadowColor; }
    public int getWallMain() { return wallMain; }
    public int getWallHighlight() { return wallHighlight; }
    public int getWallBorder() { return wallBorder; }
    public int getPatternStyle() { return patternStyle; }
}
