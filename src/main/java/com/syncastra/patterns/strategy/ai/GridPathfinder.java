package com.syncastra.patterns.strategy.ai;

import com.syncastra.patterns.composite.GameMap;

import java.awt.Point;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.PriorityQueue;

/**
 * Navegador de rutas inteligente basado en <b>A* (A-Star)</b> con costos diferenciados.
 *
 * <p><b>Mejora clave:</b> Distingue entre muros permanentes (intransitables) y <b>cajas destructibles</b>
 * (transitables con costo extra de demolición), permitiendo que los bots calculen el verdadero
 * camino más corto y decidan derribar cajas cuando abren un atajo hacia el adversario.
 */
public class GridPathfinder {

    private static final int CELL_SIZE = 24;
    private static final double STATIC_WALL_CLEARANCE = 29.0;
    private static final double CRATE_CLEARANCE = 23.0;
    private static final double CRATE_TRAVERSAL_COST = 3.2;
    private static final double WALL_HUG_PENALTY = 1.8;

    private static final int[] DX = {1, -1, 0, 0, 1, 1, -1, -1};
    private static final int[] DY = {0, 0, 1, -1, 1, -1, 1, -1};
    private static final double[] STEP_COST = {1.0, 1.0, 1.0, 1.0, 1.414, 1.414, 1.414, 1.414};

    private GameMap cachedMap;
    private int cachedTopologyVersion = -1;
    private int cols;
    private int rows;
    private double[][] cellCost;

    /**
     * Calcula la ruta más corta en waypoints desde (startX, startY) hasta (goalX, goalY).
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

        int[] safeStart = findNearestPassable(startCol, startRow);
        int[] safeGoal = findNearestPassable(goalCol, goalRow);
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
                if (nc < 0 || nc >= cols || nr < 0 || nr >= rows || closed[nr][nc] || !isPassable(nc, nr)) {
                    continue;
                }
                // Evitar cortar esquinas diagonales pegadas a muros
                if (dir >= 4 && (!isPassable(nc, r) || !isPassable(c, nr))) {
                    continue;
                }

                double tentativeG = gScore[r][c] + STEP_COST[dir] * cellCost[nr][nc];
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

    public void invalidateCache() {
        this.cachedMap = null;
        this.cachedTopologyVersion = -1;
    }

    private void ensureGrid(GameMap map) {
        if (cachedMap == map && cachedTopologyVersion == map.getTopologyVersion() && cellCost != null) {
            return;
        }
        this.cachedMap = map;
        this.cachedTopologyVersion = map.getTopologyVersion();
        this.cols = Math.max(1, map.getWidth() / CELL_SIZE);
        this.rows = Math.max(1, map.getHeight() / CELL_SIZE);
        this.cellCost = new double[rows][cols];

        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                Point center = cellCenter(c, r);
                if (map.collidesStaticWithCircle(center.x, center.y, STATIC_WALL_CLEARANCE)) {
                    cellCost[r][c] = Double.POSITIVE_INFINITY; // Muro permanente intransitable (con margen para el cañón)
                } else if (map.collidesWithCircle(center.x, center.y, CRATE_CLEARANCE)) {
                    cellCost[r][c] = CRATE_TRAVERSAL_COST; // Bloqueado solo por caja destructible
                } else {
                    cellCost[r][c] = 1.0; // Camino despejado
                }
            }
        }

        // Penalizar ligeramente las celdas pegadas a un muro para que los bots naveguen por el CENTRO de los pasillos
        for (int r = 1; r < rows - 1; r++) {
            for (int c = 1; c < cols - 1; c++) {
                if (cellCost[r][c] == 1.0) {
                    if (!isPassable(c - 1, r) || !isPassable(c + 1, r) || !isPassable(c, r - 1) || !isPassable(c, r + 1)) {
                        cellCost[r][c] += WALL_HUG_PENALTY;
                    }
                }
            }
        }
    }

    private boolean isPassable(int c, int r) {
        return Double.isFinite(cellCost[r][c]);
    }

    private int[] findNearestPassable(int col, int row) {
        if (isPassable(col, row)) {
            return new int[]{col, row};
        }
        for (int radius = 1; radius <= 5; radius++) {
            for (int dr = -radius; dr <= radius; dr++) {
                for (int dc = -radius; dc <= radius; dc++) {
                    int nr = row + dr;
                    int nc = col + dc;
                    if (nr >= 0 && nr < rows && nc >= 0 && nc < cols && isPassable(nc, nr)) {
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

    private int clampCol(int c) { return Math.max(0, Math.min(cols - 1, c)); }
    private int clampRow(int r) { return Math.max(0, Math.min(rows - 1, r)); }
}
