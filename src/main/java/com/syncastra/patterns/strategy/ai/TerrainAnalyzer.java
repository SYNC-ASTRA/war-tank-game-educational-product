package com.syncastra.patterns.strategy.ai;

import com.syncastra.patterns.composite.GameMap;

import java.awt.Point;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.PriorityQueue;
import java.util.Queue;

/**
 * <b>Analizador Pre-Partida del Terreno (Navigation Grid + Campo de Distancias a Muros)</b>.
 *
 * <p>Se calcula <b>una sola vez antes de iniciar cada ronda</b> (y se actualiza solo si cambia la
 * topología al romperse una caja o despejar franjas). Tanto los <b>bots de IA</b> como los
 * <b>cohetes perseguidores automáticos</b> ({@code HomingRocket}) comparten este análisis para:
 * <ul>
 *   <li>Conocer en O(1) qué tan lejos está cada zona de los muros (campo de distancias BFS).</li>
 *   <li>Trazar rutas A* por el centro exacto de los pasillos evitando esquinas y paredes.</li>
 *   <li>Permitir que los cohetes perseguidores rodeen muros y atraviesen puertas hacia su objetivo.</li>
 * </ul>
 */
public class TerrainAnalyzer {

    private static final int CELL_SIZE = 20;
    private static final int[] DX = {1, -1, 0, 0, 1, 1, -1, -1};
    private static final int[] DY = {0, 0, 1, -1, 1, -1, 1, -1};
    private static final double[] STEP_COST = {1.0, 1.0, 1.0, 1.0, 1.414, 1.414, 1.414, 1.414};

    private final GameMap map;
    private final int cols;
    private final int rows;

    private int analyzedTopologyVersion = -1;
    // Distancia en celdas desde cada celda hasta el muro permanente más cercano (0 = muro)
    private int[][] staticWallDistance;
    // Celdas libres de muros fijos pero ocupadas por una caja destructible
    private boolean[][] crateBlocked;

    public TerrainAnalyzer(GameMap map) {
        this.map = map;
        this.cols = Math.max(1, map.getWidth() / CELL_SIZE);
        this.rows = Math.max(1, map.getHeight() / CELL_SIZE);
        this.staticWallDistance = new int[rows][cols];
        this.crateBlocked = new boolean[rows][cols];
        analyzeTerrain();
    }

    /**
     * Analiza todo el mapa construyendo un campo de distancias BFS desde los muros permanentes
     * y detectando las cajas destructibles activas.
     */
    public final void analyzeTerrain() {
        Queue<int[]> bfs = new ArrayDeque<>();
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                Point center = cellCenter(c, r);
                boolean staticWall = map.collidesStaticWithCircle(center.x, center.y, 9.0);
                if (staticWall) {
                    staticWallDistance[r][c] = 0;
                    crateBlocked[r][c] = false;
                    bfs.add(new int[]{c, r});
                } else {
                    staticWallDistance[r][c] = Integer.MAX_VALUE;
                    crateBlocked[r][c] = map.collidesWithCircle(center.x, center.y, 18.0);
                }
            }
        }

        // Transformada de distancia BFS multi-fuente (O(cols * rows))
        while (!bfs.isEmpty()) {
            int[] cur = bfs.poll();
            int c = cur[0];
            int r = cur[1];
            int nextDist = staticWallDistance[r][c] + 1;
            for (int d = 0; d < 4; d++) {
                int nc = c + DX[d];
                int nr = r + DY[d];
                if (nc >= 0 && nc < cols && nr >= 0 && nr < rows && staticWallDistance[nr][nc] > nextDist) {
                    staticWallDistance[nr][nc] = nextDist;
                    bfs.add(new int[]{nc, nr});
                }
            }
        }
        analyzedTopologyVersion = map.getTopologyVersion();
    }

    private void ensureUpToDate() {
        if (analyzedTopologyVersion != map.getTopologyVersion()) {
            analyzeTerrain();
        }
    }

    /**
     * Calcula la ruta más corta y centrada para un <b>tanque bot</b> (prefiere pasillos amplios
     * con margen >= 2 celdas y recurre a pasillos estrechos >= 1 celda si es el único paso).
     */
    public List<Point> findTankPath(double startX, double startY, double goalX, double goalY) {
        ensureUpToDate();
        List<Point> widePath = runAStar(startX, startY, goalX, goalY, 2, true);
        if (!widePath.isEmpty()) {
            return widePath;
        }
        return runAStar(startX, startY, goalX, goalY, 1, true);
    }

    /**
     * Calcula la ruta más corta para un <b>cohete perseguidor automático</b> esquivando muros del laberinto.
     */
    public List<Point> findRocketPath(double startX, double startY, double goalX, double goalY) {
        ensureUpToDate();
        return runAStar(startX, startY, goalX, goalY, 1, false);
    }

    /**
     * Devuelve la distancia en celdas al muro permanente más cercano para una coordenada del mundo.
     */
    public int getWallClearanceCellsAt(double worldX, double worldY) {
        ensureUpToDate();
        int c = clampCol((int) (worldX / CELL_SIZE));
        int r = clampRow((int) (worldY / CELL_SIZE));
        return staticWallDistance[r][c];
    }

    private List<Point> runAStar(double startX, double startY, double goalX, double goalY,
                                 int minWallDistCells, boolean allowCrates) {
        int startCol = clampCol((int) (startX / CELL_SIZE));
        int startRow = clampRow((int) (startY / CELL_SIZE));
        int goalCol = clampCol((int) (goalX / CELL_SIZE));
        int goalRow = clampRow((int) (goalY / CELL_SIZE));

        int[] safeStart = findNearestPassable(startCol, startRow, minWallDistCells, allowCrates);
        int[] safeGoal = findNearestPassable(goalCol, goalRow, minWallDistCells, allowCrates);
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
        openSet.add(new Node(startCol, startRow, Math.hypot(goalCol - startCol, goalRow - startRow)));

        boolean found = false;
        while (!openSet.isEmpty()) {
            Node cur = openSet.poll();
            int c = cur.col();
            int r = cur.row();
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
                if (nc < 0 || nc >= cols || nr < 0 || nr >= rows || closed[nr][nc]) {
                    continue;
                }
                if (!isCellPassable(nc, nr, minWallDistCells, allowCrates)) {
                    continue;
                }
                if (dir >= 4 && (!isCellPassable(nc, r, minWallDistCells, allowCrates)
                        || !isCellPassable(c, nr, minWallDistCells, allowCrates))) {
                    continue;
                }

                // Costo adaptativo: premia el centro de pasillos (mayor distancia a muros) y penaliza cajas
                double weight = 1.0;
                if (crateBlocked[nr][nc]) {
                    weight += 2.6;
                }
                int wallDist = staticWallDistance[nr][nc];
                if (wallDist == minWallDistCells) {
                    weight += 1.4; // Preferir mantenerse más centrado que pegado a la esquina
                } else if (wallDist == minWallDistCells + 1) {
                    weight += 0.35;
                }

                double tentativeG = gScore[r][c] + STEP_COST[dir] * weight;
                if (tentativeG < gScore[nr][nc]) {
                    gScore[nr][nc] = tentativeG;
                    parentCol[nr][nc] = c;
                    parentRow[nr][nc] = r;
                    double f = tentativeG + Math.hypot(goalCol - nc, goalRow - nr);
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

    private boolean isCellPassable(int c, int r, int minWallDistCells, boolean allowCrates) {
        if (staticWallDistance[r][c] < minWallDistCells) {
            return false;
        }
        return allowCrates || !crateBlocked[r][c];
    }

    private int[] findNearestPassable(int col, int row, int minWallDistCells, boolean allowCrates) {
        if (isCellPassable(col, row, minWallDistCells, allowCrates)) {
            return new int[]{col, row};
        }
        for (int radius = 1; radius <= 6; radius++) {
            for (int dr = -radius; dr <= radius; dr++) {
                for (int dc = -radius; dc <= radius; dc++) {
                    int nr = row + dr;
                    int nc = col + dc;
                    if (nr >= 0 && nr < rows && nc >= 0 && nc < cols
                            && isCellPassable(nc, nr, minWallDistCells, allowCrates)) {
                        return new int[]{nc, nr};
                    }
                }
            }
        }
        // Respaldo relajado si un pasillo es muy estrecho
        if (minWallDistCells > 1) {
            return findNearestPassable(col, row, 1, allowCrates);
        }
        return null;
    }

    private Point cellCenter(int col, int row) {
        return new Point(col * CELL_SIZE + CELL_SIZE / 2, row * CELL_SIZE + CELL_SIZE / 2);
    }

    private int clampCol(int c) { return Math.max(0, Math.min(cols - 1, c)); }
    private int clampRow(int r) { return Math.max(0, Math.min(rows - 1, r)); }
}
