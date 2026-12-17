package com.syncastra.patterns.strategy.ai;

import com.syncastra.patterns.composite.GameMap;

import java.awt.Point;
import java.util.Collections;
import java.util.List;

/**
 * Fachada ligera de pathfinding A* que delega al {@link TerrainAnalyzer} pre-calculado del mapa.
 *
 * <p>Al compartir un único análisis de terreno pre-partida en {@link GameMap}, los 10 bots y los
 * cohetes automáticos ahorran memoria y CPU reutilizando el mismo campo de distancias a muros.
 */
public class GridPathfinder {

    public List<Point> findPath(GameMap map, double startX, double startY, double goalX, double goalY) {
        if (map == null) {
            return Collections.emptyList();
        }
        return map.getTerrainAnalyzer().findTankPath(startX, startY, goalX, goalY);
    }

    public void invalidateCache() {
        // El TerrainAnalyzer se actualiza automáticamente mediante GameMap.getTopologyVersion()
    }
}
