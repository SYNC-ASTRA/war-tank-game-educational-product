package com.syncastra.patterns.composite;

import com.syncastra.assets.AssetManager;
import com.syncastra.domain.Tank;
import com.syncastra.patterns.strategy.ai.TerrainAnalyzer;

import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.image.BufferedImage;
import java.util.List;
import java.util.Random;

/**
 * Fachada sobre la jerarquía <b>Composite</b> del mapa de juego ({@link MapGroup}).
 *
 * <p>Combina la capa base de laberinto ({@link ImageMazeLayer}) con elementos dinámicos como
 * muros destructibles ({@link DestructibleWallElement}), zonas de captura ({@link ControlZoneElement}),
 * banderas ({@link FlagElement}) y zonas seguras de equipo ({@link TeamSafeZoneElement}).
 */
public class GameMap {

    private final int mapNumber;
    private final ImageMazeLayer baseLayer;
    private final MapGroup rootGroup;
    private final MapGroup dynamicElementsGroup;
    private final Random random;
    private final TerrainAnalyzer terrainAnalyzer;
    private int topologyVersion = 0;

    public GameMap(int mapNumber, Random random) {
        this(mapNumber, false, random);
    }

    /**
     * Crea un mapa cargando una de las 12 plantillas PNG originales disponibles.
     *
     * @param mapNumber    Número de mapa (1..12) o 0 para aleatorio.
     * @param classicStyle {@code true} para blanco/negro original, {@code false} para estilo táctico con relieve.
     * @param random       Generador aleatorio.
     */
    public GameMap(int mapNumber, boolean classicStyle, Random random) {
        this.random = random != null ? random : new Random();
        this.mapNumber = (mapNumber >= 1 && mapNumber <= AssetManager.TOTAL_MAPS)
                ? mapNumber
                : (1 + this.random.nextInt(AssetManager.TOTAL_MAPS));

        BufferedImage image = AssetManager.getInstance().getMapImage(this.mapNumber);
        this.baseLayer = new ImageMazeLayer(image, MapTheme.forMapNumber(this.mapNumber), classicStyle);

        this.rootGroup = new MapGroup("MapRoot");
        this.dynamicElementsGroup = new MapGroup("DynamicElements");
        this.rootGroup.add(baseLayer);
        this.rootGroup.add(dynamicElementsGroup);
        this.terrainAnalyzer = new TerrainAnalyzer(this);
    }

    /**
     * Constructor para pruebas unitarias con una imagen personalizada en memoria.
     */
    public GameMap(BufferedImage customMapImage, Random random) {
        this.random = random != null ? random : new Random();
        this.mapNumber = 0;
        this.baseLayer = new ImageMazeLayer(customMapImage);
        this.rootGroup = new MapGroup("MapRoot");
        this.dynamicElementsGroup = new MapGroup("DynamicElements");
        this.rootGroup.add(baseLayer);
        this.rootGroup.add(dynamicElementsGroup);
        this.terrainAnalyzer = new TerrainAnalyzer(this);
    }

    /**
     * Devuelve el analizador de terreno pre-calculado (campo de distancias + A*) compartido por IA y cohetes.
     */
    public TerrainAnalyzer getTerrainAnalyzer() {
        return terrainAnalyzer;
    }

    /**
     * Agrega un elemento dinámico (muro destructible, zona de captura, etc.) al Composite.
     */
    public void addDynamicElement(MapElement element) {
        dynamicElementsGroup.add(element);
    }

    /**
     * Despeja muros internos en las franjas laterales del laberinto para las zonas seguras de 5 vs 5.
     */
    public void clearSideSpawnStrips(int stripWidth) {
        baseLayer.clearInteriorVerticalStrips(stripWidth, 22);
        topologyVersion++;
    }

    /**
     * Indica si unas coordenadas caen dentro de una franja que bloquea balas (5v5 o durante cuenta regresiva).
     */
    public boolean isInAnyCombatShieldZone(double x, double y) {
        for (MapElement child : dynamicElementsGroup.getChildren()) {
            if (child instanceof TeamSafeZoneElement zone
                    && (zone.isBlocksCombat() || zone.isGateClosed())
                    && zone.containsPoint(x, y)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Indica si un tanque está dentro de su franja Y además esa franja bloquea disparos/daño (5v5 o barrera cerrada).
     */
    public boolean isTankShieldedInOwnSafeZone(Tank tank) {
        if (tank == null || tank.getTeamId() <= 0) {
            return false;
        }
        for (MapElement child : dynamicElementsGroup.getChildren()) {
            if (child instanceof TeamSafeZoneElement zone
                    && zone.getTeamId() == tank.getTeamId()
                    && (zone.isBlocksCombat() || zone.isGateClosed())
                    && zone.containsPoint(tank.getX(), tank.getY())) {
                return true;
            }
        }
        return false;
    }

    /**
     * Indica si unas coordenadas caen dentro de cualquier franja de equipo (sin importar si permite combate).
     */
    public boolean isInAnySafeZone(double x, double y) {
        for (MapElement child : dynamicElementsGroup.getChildren()) {
            if (child instanceof TeamSafeZoneElement zone && zone.containsPoint(x, y)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Indica si un tanque se encuentra actualmente protegido dentro de la zona segura de su propio equipo.
     */
    public boolean isTankInOwnSafeZone(Tank tank) {
        if (tank == null || tank.getTeamId() <= 0) {
            return false;
        }
        for (MapElement child : dynamicElementsGroup.getChildren()) {
            if (child instanceof TeamSafeZoneElement zone
                    && zone.getTeamId() == tank.getTeamId()
                    && zone.containsPoint(tank.getX(), tank.getY())) {
                return true;
            }
        }
        return false;
    }

    /**
     * Devuelve la zona segura del equipo especificado, o {@code null} si no existe en este modo.
     */
    public TeamSafeZoneElement getTeamSafeZone(int teamId) {
        for (MapElement child : dynamicElementsGroup.getChildren()) {
            if (child instanceof TeamSafeZoneElement zone && zone.getTeamId() == teamId) {
                return zone;
            }
        }
        return null;
    }

    /**
     * Genera bloques destructibles en posiciones libres del laberinto.
     *
     * @param count Cantidad de bloques a intentar colocar.
     */
    public void populateDestructibleWalls(int count) {
        double blockSize = 44.0;
        for (int i = 0; i < count; i++) {
            Point p = findRandomFreePosition(34.0, List.of(), 0);
            if (!isInAnySafeZone(p.x, p.y)) {
                dynamicElementsGroup.add(new DestructibleWallElement(p.x, p.y, blockSize, 90));
            }
        }
        topologyVersion++;
        terrainAnalyzer.analyzeTerrain();
    }

    public boolean isWall(double x, double y) {
        return rootGroup.collidesWithPoint(x, y);
    }

    /**
     * Verifica colisión únicamente contra los muros permanentes del laberinto (ignorando cajas destructibles).
     */
    public boolean isStaticWall(double x, double y) {
        return baseLayer.collidesWithPoint(x, y);
    }

    public boolean collidesWithCircle(double centerX, double centerY, double radius) {
        return rootGroup.collidesWithCircle(centerX, centerY, radius);
    }

    /**
     * Verifica colisión circular únicamente contra los muros permanentes del laberinto.
     */
    public boolean collidesStaticWithCircle(double centerX, double centerY, double radius) {
        return baseLayer.collidesWithCircle(centerX, centerY, radius);
    }

    /**
     * Busca si existe una caja destructible directamente delante de un punto en la dirección indicada.
     * Usado por la IA para detectar cajas que bloquean su camino y dispararles para destruirlas.
     */
    public DestructibleWallElement findDestructibleWallInFront(double x, double y, double angle, double maxDistance) {
        double cos = Math.cos(angle);
        double sin = Math.sin(angle);
        for (double d = 16.0; d <= maxDistance; d += 8.0) {
            double px = x + cos * d;
            double py = y + sin * d;
            if (baseLayer.collidesWithPoint(px, py)) {
                return null; // Un muro permanente está antes que cualquier caja
            }
            for (MapElement child : dynamicElementsGroup.getChildren()) {
                if (child.isActive() && child instanceof DestructibleWallElement crate
                        && crate.collidesWithPoint(px, py)) {
                    return crate;
                }
            }
        }
        return null;
    }

    /**
     * Intenta dañar un elemento destructible en las coordenadas dadas y purga los destruidos.
     *
     * @return {@code true} si se destruyó al menos un bloque con este impacto.
     */
    public boolean damageDestructibleAt(double x, double y, int damage) {
        boolean hit = dynamicElementsGroup.damageAt(x, y, damage);
        if (hit) {
            int removed = dynamicElementsGroup.pruneInactive();
            if (removed > 0) {
                topologyVersion++;
                return true;
            }
        }
        return false;
    }

    public int getTopologyVersion() {
        return topologyVersion;
    }

    /**
     * Busca una posición libre de colisiones, opcionalmente alejada de puntos existentes (otros tanques).
     */
    public Point findRandomFreePosition(double clearanceRadius, List<Point> avoidPoints, double minDistance) {
        int margin = (int) Math.ceil(clearanceRadius) + 20;
        int usableW = Math.max(1, getWidth() - margin * 2);
        int usableH = Math.max(1, getHeight() - margin * 2);

        for (int attempt = 0; attempt < 600; attempt++) {
            int px = margin + random.nextInt(usableW);
            int py = margin + random.nextInt(usableH);

            if (collidesWithCircle(px, py, clearanceRadius)) {
                continue;
            }

            boolean tooClose = false;
            if (avoidPoints != null && minDistance > 0) {
                for (Point other : avoidPoints) {
                    if (other.distance(px, py) < minDistance) {
                        tooClose = true;
                        break;
                    }
                }
            }
            if (!tooClose) {
                return new Point(px, py);
            }
        }

        // Segundo intento relajando la distancia mínima entre jugadores
        for (int attempt = 0; attempt < 500; attempt++) {
            int px = margin + random.nextInt(usableW);
            int py = margin + random.nextInt(usableH);
            if (!collidesWithCircle(px, py, clearanceRadius)) {
                return new Point(px, py);
            }
        }

        // Respaldo determinista: búsqueda en grilla para garantizar NUNCA spawnear sobre un muro
        for (int py = margin; py < getHeight() - margin; py += 16) {
            for (int px = margin; px < getWidth() - margin; px += 16) {
                if (!collidesWithCircle(px, py, clearanceRadius)) {
                    return new Point(px, py);
                }
            }
        }
        return new Point(getWidth() / 2, getHeight() / 2);
    }

    /**
     * Comprueba mediante raycast simple si hay línea de visión directa sin muros entre dos puntos.
     * Usado por las estrategias de IA para decidir cuándo disparar.
     */
    public boolean hasLineOfSight(double x1, double y1, double x2, double y2) {
        double dx = x2 - x1;
        double dy = y2 - y1;
        double distance = Math.hypot(dx, dy);
        if (distance < 1.0) {
            return true;
        }
        double step = 8.0;
        int steps = (int) (distance / step);
        for (int i = 1; i < steps; i++) {
            double t = (double) i / steps;
            if (isWall(x1 + dx * t, y1 + dy * t)) {
                return false;
            }
        }
        return true;
    }

    public void render(Graphics2D g2d) {
        rootGroup.render(g2d);
    }

    public int getWidth() {
        return baseLayer.getWidth();
    }

    public int getHeight() {
        return baseLayer.getHeight();
    }

    public int getMapNumber() {
        return mapNumber;
    }

    public MapTheme getTheme() {
        return baseLayer.getTheme();
    }

    public MapGroup getRootGroup() {
        return rootGroup;
    }
}
