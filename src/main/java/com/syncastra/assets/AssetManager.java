package com.syncastra.assets;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontFormatException;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Gestor centralizado de recursos gráficos y tipográficos del juego.
 *
 * <p><b>Patrones aplicados:</b>
 * <ul>
 *   <li><b>Singleton (Initialization-on-demand holder):</b> Garantiza una única instancia segura
 *       en entornos multihilo sin penalización de sincronización.</li>
 *   <li><b>Flyweight:</b> Comparte las imágenes base, spritesheets y variantes recoloreadas en caché
 *       para evitar duplicar memoria RAM cada vez que se crea un tanque, bala o power-up.</li>
 * </ul>
 */
public final class AssetManager {

    public static final int TOTAL_MAPS = 12;

    // Claves estandarizadas de sprites estáticos
    public static final String BASE_DEFAULT = "base_default";
    public static final String BASE_ARMORED = "base_armored";
    public static final String CANNON_DEFAULT = "cannon_default";
    public static final String CANNON_SHOTGUN = "cannon_shotgun";
    public static final String CANNON_LASER = "cannon_laser";

    public static final String SKILL_ARMOR = "skill_armor";
    public static final String SKILL_SHOTGUN = "skill_shotgun";
    public static final String SKILL_LASER = "skill_laser";
    public static final String SKILL_ROCKET = "skill_rocket";
    public static final String SKILL_MINE = "skill_mine";
    public static final String APP_ICON = "app_icon";

    // Claves estandarizadas de spritesheets animados
    public static final String SHEET_CANNON_ROCKET = "sheet_cannon_rocket";
    public static final String SHEET_CANNON_MINE = "sheet_cannon_mine";
    public static final String SHEET_ROCKET = "sheet_rocket";
    public static final String SHEET_MINE = "sheet_mine";
    public static final String SHEET_EXPLOSION = "sheet_explosion";

    private final Map<String, BufferedImage> rawSprites = new ConcurrentHashMap<>();
    private final Map<String, BufferedImage> tintedSpriteCache = new ConcurrentHashMap<>();
    private final Map<String, SpriteSheet> rawSheets = new ConcurrentHashMap<>();
    private final Map<String, SpriteSheet> tintedSheetCache = new ConcurrentHashMap<>();
    private final Map<Integer, BufferedImage> mapCache = new ConcurrentHashMap<>();
    private Font arcadeBaseFont;

    private AssetManager() {
        preloadAssets();
    }

    /**
     * Holder estático (Bill Pugh Singleton) que inicializa la instancia de forma perezosa y thread-safe.
     */
    private static final class Holder {
        private static final AssetManager INSTANCE = new AssetManager();
    }

    /**
     * Devuelve la instancia única de {@link AssetManager}.
     *
     * @return Instancia global del gestor de assets.
     */
    public static AssetManager getInstance() {
        return Holder.INSTANCE;
    }

    /**
     * Precarga los recursos principales y normaliza sus orientaciones hacia el Este (0 rad).
     */
    private void preloadAssets() {
        // Bases y cañones estáticos (los diseños originales miran al Norte -> rotar 90° horario)
        loadSprite(BASE_DEFAULT, "/assets/sprites/tanks/base_default.png", 90);
        loadSprite(BASE_ARMORED, "/assets/sprites/tanks/base_armored.png", 90);
        loadSprite(CANNON_DEFAULT, "/assets/sprites/weapons/cannon_default.png", 90);
        loadSprite(CANNON_SHOTGUN, "/assets/sprites/weapons/cannon_shotgun.png", 90);
        loadSprite(CANNON_LASER, "/assets/sprites/weapons/cannon_laser.png", 90);

        // Spritesheets animados
        loadSheet(SHEET_CANNON_ROCKET, "/assets/sprites/weapons/cannon_rocket_sheet.png", 2, 90);
        loadSheet(SHEET_CANNON_MINE, "/assets/sprites/weapons/cannon_mine_sheet.png", 2, 90);
        loadSheet(SHEET_ROCKET, "/assets/sprites/projectiles/rocket_sheet.png", 6, 180);
        loadSheet(SHEET_MINE, "/assets/sprites/projectiles/mine_sheet.png", 2, 0);
        loadSheet(SHEET_EXPLOSION, "/assets/sprites/effects/explosion_sheet.png", 14, 0);

        // Iconos de habilidades e icono de ventana
        loadSprite(SKILL_ARMOR, "/assets/sprites/skills/skill_armor.png", 0);
        loadSprite(SKILL_SHOTGUN, "/assets/sprites/skills/skill_shotgun.png", 0);
        loadSprite(SKILL_LASER, "/assets/sprites/skills/skill_laser.png", 0);
        loadSprite(SKILL_ROCKET, "/assets/sprites/skills/skill_rocket.png", 0);
        loadSprite(SKILL_MINE, "/assets/sprites/skills/skill_mine.png", 0);
        loadSprite(APP_ICON, "/assets/icons/app_icon.png", 0);

        // Tipografía arcade retro (cargada una sola vez en toda la ejecución)
        arcadeBaseFont = loadFontResource("/assets/fonts/PressStart.ttf");
    }

    private void loadSprite(String key, String path, int rotationDegrees) {
        BufferedImage img = loadImageResource(path);
        if (img == null) {
            return;
        }
        if (rotationDegrees == 90) {
            img = SpriteRecolor.rotate90Clockwise(img);
        } else if (rotationDegrees == 180) {
            img = SpriteRecolor.rotate180(img);
        }
        rawSprites.put(key, img);
    }

    private void loadSheet(String key, String path, int frameCount, int rotationDegrees) {
        BufferedImage img = loadImageResource(path);
        if (img != null) {
            rawSheets.put(key, new SpriteSheet(img, frameCount, rotationDegrees));
        }
    }

    /**
     * Obtiene un sprite sin recolorear desde el caché Flyweight.
     *
     * @param key Clave del sprite.
     * @return Imagen del sprite o {@code null} si no existe.
     */
    public BufferedImage getSprite(String key) {
        return rawSprites.get(key);
    }

    /**
     * Obtiene un sprite recoloreado y cacheado por clave y color (patrón Flyweight).
     *
     * @param key   Clave del sprite base.
     * @param color Color del jugador.
     * @return Imagen recoloreada lista para renderizar.
     */
    public BufferedImage getTintedSprite(String key, Color color) {
        BufferedImage base = rawSprites.get(key);
        if (base == null || color == null) {
            return base;
        }
        String cacheKey = key + "#" + color.getRGB();
        return tintedSpriteCache.computeIfAbsent(cacheKey, k -> SpriteRecolor.recolorPixelArt(base, color));
    }

    /**
     * Obtiene una hoja de sprites sin recolorear.
     *
     * @param key Clave del spritesheet.
     * @return Hoja de sprites o {@code null} si no existe.
     */
    public SpriteSheet getSpriteSheet(String key) {
        return rawSheets.get(key);
    }

    /**
     * Obtiene una hoja de sprites recoloreada y cacheada por clave y color.
     *
     * @param key   Clave del spritesheet base.
     * @param color Color del jugador.
     * @return Hoja de sprites recoloreada.
     */
    public SpriteSheet getTintedSpriteSheet(String key, Color color) {
        SpriteSheet base = rawSheets.get(key);
        if (base == null || color == null) {
            return base;
        }
        String cacheKey = key + "#" + color.getRGB();
        return tintedSheetCache.computeIfAbsent(cacheKey, k -> base.recolor(color));
    }

    /**
     * Devuelve el desplazamiento horizontal normalizado necesario para alinear el centro circular
     * de cada torreta con el centro exacto de la base del tanque (medido sobre los assets 128x128).
     *
     * @param assetKey Clave del sprite o spritesheet del cañón.
     * @return Fracción del tamaño de renderizado a desplazar hacia adelante.
     */
    public static double getCannonPivotOffsetRatio(String assetKey) {
        if (assetKey == null) {
            return 0.0;
        }
        return switch (assetKey) {
            case CANNON_DEFAULT -> 0.200;
            case CANNON_SHOTGUN -> 0.160;
            case CANNON_LASER -> 0.230;
            case SHEET_CANNON_ROCKET -> 0.265;
            case SHEET_CANNON_MINE -> 0.0;
            default -> 0.15;
        };
    }

    /**
     * Carga y cachea uno de los mapas de laberinto disponibles (1 a {@link #TOTAL_MAPS}).
     *
     * @param mapNumber Número de mapa (1..12).
     * @return Imagen del mapa.
     */
    public BufferedImage getMapImage(int mapNumber) {
        int clamped = Math.max(1, Math.min(TOTAL_MAPS, mapNumber));
        return mapCache.computeIfAbsent(clamped, num -> {
            String path = String.format("/assets/maps/maze_%02d.png", num);
            return loadImageResource(path);
        });
    }

    /**
     * Devuelve la fuente arcade retro en el tamaño solicitado.
     *
     * @param size Tamaño de la fuente en puntos.
     * @return Fuente lista para usar en Swing o Graphics2D.
     */
    public Font getArcadeFont(float size) {
        if (arcadeBaseFont != null) {
            return arcadeBaseFont.deriveFont(size);
        }
        return new Font("Monospaced", Font.BOLD, Math.round(size));
    }

    /**
     * Carga segura de una imagen desde el classpath.
     *
     * @param resourcePath Ruta absoluta dentro de {@code src/main/resources}.
     * @return Imagen cargada o {@code null} si ocurrió un error.
     */
    public BufferedImage loadImageResource(String resourcePath) {
        try (InputStream is = getClass().getResourceAsStream(resourcePath)) {
            if (is == null) {
                System.err.println("[AssetManager] Recurso no encontrado: " + resourcePath);
                return null;
            }
            return ImageIO.read(is);
        } catch (IOException e) {
            System.err.println("[AssetManager] Error leyendo imagen " + resourcePath + ": " + e.getMessage());
            return null;
        }
    }

    private Font loadFontResource(String resourcePath) {
        try (InputStream is = getClass().getResourceAsStream(resourcePath)) {
            if (is == null) {
                return null;
            }
            return Font.createFont(Font.TRUETYPE_FONT, is);
        } catch (FontFormatException | IOException e) {
            System.err.println("[AssetManager] No se pudo cargar la fuente " + resourcePath + ": " + e.getMessage());
            return null;
        }
    }
}
