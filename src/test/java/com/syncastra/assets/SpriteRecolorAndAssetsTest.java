package com.syncastra.assets;

import org.junit.jupiter.api.Test;

import java.awt.Color;
import java.awt.image.BufferedImage;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Pruebas unitarias para el gestor de assets (Flyweight) y el recoloreo pixel-art.
 */
class SpriteRecolorAndAssetsTest {

    @Test
    void recolorPreservesTransparentAndColoredLedPixels() {
        BufferedImage img = new BufferedImage(3, 1, BufferedImage.TYPE_INT_ARGB);
        img.setRGB(0, 0, new Color(0, 0, 0, 0).getRGB());       // Transparente
        img.setRGB(1, 0, new Color(220, 220, 220, 255).getRGB()); // Gris claro (debe teñirse)
        img.setRGB(2, 0, new Color(0, 255, 0, 255).getRGB());     // LED verde (debe preservarse)

        BufferedImage tinted = SpriteRecolor.recolorPixelArt(img, Color.BLUE);

        // El píxel transparente debe seguir teniendo alfa 0
        assertEquals(0, (tinted.getRGB(0, 0) >>> 24) & 0xFF);

        // El píxel gris claro debe teñirse de azul preservando la luminancia
        Color tintedPixel = new Color(tinted.getRGB(1, 0), true);
        assertTrue(tintedPixel.getBlue() > 180 && tintedPixel.getRed() < 30);

        // El LED verde saturado no debe alterarse
        assertEquals(Color.GREEN.getRGB(), tinted.getRGB(2, 0));
    }

    @Test
    void assetManagerLoadsAllNewSpritesAndUsesFlyweightCache() {
        AssetManager assets = AssetManager.getInstance();

        assertNotNull(assets.getSprite(AssetManager.BASE_DEFAULT));
        assertNotNull(assets.getSprite(AssetManager.BASE_ARMORED));
        assertNotNull(assets.getSprite(AssetManager.CANNON_DEFAULT));
        assertNotNull(assets.getSprite(AssetManager.CANNON_LASER));
        assertNotNull(assets.getSprite(AssetManager.CANNON_SHOTGUN));
        assertNotNull(assets.getSprite(AssetManager.SKILL_MINE));

        // Verificar cantidad exacta de fotogramas en los nuevos spritesheets
        assertEquals(2, assets.getSpriteSheet(AssetManager.SHEET_CANNON_ROCKET).getFrameCount());
        assertEquals(2, assets.getSpriteSheet(AssetManager.SHEET_CANNON_MINE).getFrameCount());
        assertEquals(6, assets.getSpriteSheet(AssetManager.SHEET_ROCKET).getFrameCount());
        assertEquals(2, assets.getSpriteSheet(AssetManager.SHEET_MINE).getFrameCount());
        assertEquals(14, assets.getSpriteSheet(AssetManager.SHEET_EXPLOSION).getFrameCount());

        // Verificar patrón Flyweight: misma referencia de imagen para el mismo color
        BufferedImage first = assets.getTintedSprite(AssetManager.BASE_DEFAULT, Color.CYAN);
        BufferedImage second = assets.getTintedSprite(AssetManager.BASE_DEFAULT, Color.CYAN);
        assertSame(first, second, "AssetManager debe reutilizar la instancia cacheada (Flyweight)");
    }
}
