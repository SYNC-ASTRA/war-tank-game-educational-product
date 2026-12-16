package com.syncastra.patterns.strategy.ai;

import com.syncastra.patterns.composite.GameMap;

import java.awt.Point;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.PriorityQueue;

/**
 * Navegador de rutas basado en el algoritmo <b>A* (A-Star)</b> sobre una grilla discreta del laberinto.
 *
 * <p><b>Valor educativo:</b> Muestra a estudiantes cómo convertir un mapa continuo 2D en un grafo
 * de celdas transitables con margen de seguridad para el radio del tanque, permitiendo que los bots
 * rodeen paredes en forma de "U" y naveguen pasillos complejos sin atascarse.
 */
public class GridPathfinder {

    private static final int CELL_SIZE = 24;
    private static final double TANK_CLEARANCE_RADIUS = 21.0;

    // 8 direcciones (ortogonales + diagonales)
    private static final int[] DX = {1, -1, 0, 0, 1, 1, -1, -1};
    private static final int[] DY = {0, 0, 1, -1, 1, -1, 1, -1};
    private static final double[] STEP_COST = {1.0, 1.0, 1.0, 1.0, 1.414, 1.414, 1.414, 1.414};

    private GameMap cachedMap;
    private int cols;
    private int rows;
    private boolean[][] walkable;

    /**
     * Calcula una ruta de puntos (waypoints) libres de obstáculos desde (startX, startY) hasta (goalX, goalY).
     *
     * @param map    Mapa compuesto actual.
     * @param startX Coordenada X inicial del bot.
     * @param startY Coordenada Y inicial del bot.
     * @param goalX  Coordenada X del objetivo.
     * @param goalY  Coordenada Y del objetivo.
     * @return Lista ordenada de puntos hacia el objetivo (vacía si no existe ruta).
     */
    public List<Point> findPath(GameMap map, double startX, double startY, double goalX, double goalY) {
        if (map == null) {
            return Collections.emptyList();
        }
        ensureGrid(map);

        int startCol = clampCol((int) (startX / CELL_SIZE));
        int startRow = clampRow((int) (startY / CELL_SIZE));
        int goalCol = clampCol((int) (goalX / CELL_SIZE));
        int goalRow = clampRow((int) (goalY / CELL_SIZE));

        // Si el inicio o destino cayó en el borde de una celda no transitable, buscar la celda libre más cercana
        int[] safeStart = findNearestWalkable(startCol, startRow);
        int[] safeGoal = findNearestWalkable(goalCol, goalRow);
        if (safeStart == null || safeGoal == null) {
            return Collections.emptyList();
        }
        startCol = safeStart[0];
        startRow = safeStart[1];
        goalCol = safeGoal[0];
        goalRow = safeGoal[1];

        if (startCol == goalCol && startRow == goalRow) {
            return List.of(new Point((int) goalX, (int) goalY));
        }

        double[][] gScore = new double[rows][cols];
        int[][] parentCol = new int[rows][cols];
        int[][] parentRow = new int[rows][cols];
        boolean[][] closed = new boolean[rows][cols];

        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                gScore[r][c] = Double.POSITIVE_INFINITY;
                parentCol[r][c] = -1;
                parentRow[r][c] = -1;
            }
        }

        record Node(int col, int row, double fScore) { }
        PriorityQueue<Node> openSet = new PriorityQueue<>(Comparator.comparingDouble(Node::fScore));

        gScore[startRow][startCol] = 0.0;
        openSet.add(new Node(startCol, startRow, heuristic(startCol, startRow, goalCol, goalRow)));

        boolean found = false;
        while (!openSet.isEmpty()) {
            Node current = openSet.poll();
            int c = current.col();
            int r = current.row();

            if (closed[r][c]) {
                continue;
            }
            closed[r][c] = true;

            if (c == goalCol && r == goalRow) {
                found = true;
                break;
            }

            for (int dir = 0; dir < 8; dir++) {
                int nc = c + DX[dir];
                int nr = r + DY[dir];
                if (nc < 0 || nc >= cols || nr < 0 || nr >= rows || closed[nr][nc] || !walkable[nr][nc]) {
                    continue;
                }
                // Evitar cortar esquinas en movimientos diagonales
                if (dir >= 4 && (!walkable[r][nc] || !walkable[nr][c])) {
                    continue;
                }

                double tentativeG = gScore[r][c] + STEP_COST[dir];
                if (tentativeG < gScore[nr][nc]) {
                    gScore[nr][nc] = tentativeG;
                    parentCol[nr][nc] = c;
                    parentRow[nr][nc] = r;
                    double f = tentativeG + heuristic(nc, nr, goalCol, goalRow);
                    openSet.add(new Node(nc, nr, f));
                }
            }
        }

        if (!found) {
            return Collections.emptyList();
        }

        // Reconstruir ruta de destino a inicio y luego invertirla
        List<Point> path = new ArrayList<>();
        int curC = goalCol;
        int curR = goalRow;
        while (curC != -1 && curR != -1 && !(curC == startCol && curR == startRow)) {
            path.add(cellCenter(curC, curR));
            int pC = parentCol[curR][curC];
            int pR = parentRow[curR][curC];
            curC = pC;
            curR = pR;
        }
        Collections.reverse(path);
        return path;
    }

    /**
     * Invalida la grilla cacheada (por ejemplo, cuando se destruye un bloque destructible).
     */
    public void invalidateCache() {
        this.cachedMap = null;
    }

    private void ensureGrid(GameMap map) {
        if (cachedMap == map && walkable != null) {
            return;
        }
        this.cachedMap = map;
        this.cols = Math.max(1, map.getWidth() / CELL_SIZE);
        this.rows = Math.max(1, map.getHeight() / CELL_SIZE);
        this.walkable = new boolean[rows][cols];

        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                Point center = cellCenter(c, r);
                walkable[r][c] = !map.collidesWithCircle(center.x, center.y, TANK_CLEARANCE_RADIUS);
            }
        }
    }

    private int[] findNearestWalkable(int col, int row) {
        if (walkable[row][col]) {
            return new int[]{col, row};
        }
        for (int radius = 1; radius <= 4; radius++) {
            for (int dr = -radius; dr <= radius; dr++) {
                for (int dc = -radius; dc <= radius; dc++) {
                    int nr = row + dr;
                    int nc = col + dc;
                    if (nr >= 0 && nr < rows && nc >= 0 && nc < cols && walkable[nr][nc]) {
                        return new int[]{nc, nr};
                    }
                }
            }
        }
        return null;
    }

    private Point cellCenter(int col, int row) {
        return new Point(col * CELL_SIZE + CELL_SIZE / 2, row * CELL_SIZE + CELL_SIZE / 2);
    }

    private double heuristic(int c1, int r1, int c2, int r2) {
        return Math.hypot(c2 - c1, r2 - r1);
    }

    private int clampCol(int c) {
        return Math.max(0, Math.min(cols - 1, c));
    }

    private int clampRow(int r) {
        return Math.max(0, Math.min(rows - 1, r));
    }
}
