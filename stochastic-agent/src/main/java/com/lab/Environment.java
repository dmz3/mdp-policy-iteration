package com.lab;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.Random;

public class Environment {

    public static final double DEFAULT_STEP_REWARD = -0.04;
    private static final double WALL_DENSITY = 0.1;

    private final int width;
    private final int height;
    private final Cell[][] grid;
    private Cell startCell;

    private double stepReward;
    private final double intendedProb;
    private final double driftProb;
    private final Random random;

    public Environment(int width, int height) {
        this(width, height, DEFAULT_STEP_REWARD, 0.8, 0.1);
    }

    public Environment(int width, int height, double stepReward, double intendedProb, double driftProb) {
        if (width < 2 || height < 2) {
            throw new IllegalArgumentException("Минимальный размер поля — 2x2");
        }
        this.width = width;
        this.height = height;
        this.stepReward = stepReward;
        this.intendedProb = intendedProb;
        this.driftProb = driftProb;
        this.random = new Random();
        this.grid = new Cell[width][height];

        generateRandomGrid();
    }

    /**
     * Генерирует новую случайную карту:
     * старт в (1, 1), случайные +1, -1 и стены с гарантией проходимости.
     */
    public void generateRandomGrid() {
        for (int x = 0; x < width; x++) {
            for (int y = 0; y < height; y++) {
                grid[x][y] = new Cell(x, y, Cell.Type.NORMAL, stepReward);
            }
        }
        startCell = grid[0][0];

        // Список всех клеток-кандидатов, кроме стартовой (0, 0)
        List<int[]> candidates = new ArrayList<>();
        for (int x = 0; x < width; x++) {
            for (int y = 0; y < height; y++) {
                if (x == 0 && y == 0) {
                    continue;
                }
                candidates.add(new int[]{x, y});
            }
        }
        Collections.shuffle(candidates, random);

        // 1. Ставим цель +1
        int[] goalPos = candidates.remove(0);
        Cell goalCell = new Cell(goalPos[0], goalPos[1], Cell.Type.TERMINAL, 1.0);
        grid[goalPos[0]][goalPos[1]] = goalCell;

        // 2. Ставим ловушку -1
        int[] trapPos = candidates.remove(0);
        grid[trapPos[0]][trapPos[1]] = new Cell(trapPos[0], trapPos[1], Cell.Type.TERMINAL, -1.0);

        // 3. Расставляем стены (число зависит от площади поля)
        int maxPossibleWalls = width * height - 3; // оставляем место для старта, +1 и -1
        int targetWalls = Math.min((int) (width * height * WALL_DENSITY), maxPossibleWalls);
        int placedWalls = 0;

        for (int[] pos : candidates) {
            if (placedWalls >= targetWalls) {
                break;
            }
            int x = pos[0];
            int y = pos[1];
            Cell previous = grid[x][y];
            grid[x][y] = new Cell(x, y, Cell.Type.WALL, 0.0);

            if (canAllNormalReachGoal(goalCell)) {
                placedWalls++;
            } else {
                // Если стена перекрывает путь или создает закрытый карман — отменяем
                grid[x][y] = previous;
            }
        }
    }

    /**
     * Проверяет через BFS (поиск в ширину), что из любой обычной клетки
     * можно добраться до цели +1, не проходя через стены и ловушку -1.
     */
    private boolean canAllNormalReachGoal(Cell goal) {
        int expectedCount = 1; // сама клетка +1
        for (int x = 0; x < width; x++) {
            for (int y = 0; y < height; y++) {
                if (grid[x][y].getType() == Cell.Type.NORMAL) {
                    expectedCount++;
                }
            }
        }

        boolean[][] visited = new boolean[width][height];
        Queue<Cell> queue = new ArrayDeque<>();
        queue.add(goal);
        visited[goal.getX()][goal.getY()] = true;
        int visitedCount = 1;

        while (!queue.isEmpty()) {
            Cell current = queue.poll();
            for (Action dir : Action.values()) {
                int nx = current.getX() + dir.getDx();
                int ny = current.getY() + dir.getDy();

                if (nx >= 0 && nx < width && ny >= 0 && ny < height && !visited[nx][ny]) {
                    Cell neighbor = grid[nx][ny];
                    if (neighbor.getType() == Cell.Type.NORMAL) {
                        visited[nx][ny] = true;
                        visitedCount++;
                        queue.add(neighbor);
                    }
                }
            }
        }

        return visitedCount == expectedCount;
    }

    public Map<Cell, Double> getTransitions(Cell from, Action action) {
        Map<Cell, Double> transitions = new LinkedHashMap<>();
        if (from.isWall() || from.isTerminal()) {
            return transitions;
        }

        transitions.merge(moveOrStay(from, action), intendedProb, Double::sum);
        transitions.merge(moveOrStay(from, action.turnLeft()), driftProb, Double::sum);
        transitions.merge(moveOrStay(from, action.turnRight()), driftProb, Double::sum);

        return transitions;
    }

    public Cell executeAction(Cell from, Action action) {
        if (from.isWall() || from.isTerminal()) {
            return from;
        }

        double roll = random.nextDouble();
        if (roll < intendedProb) {
            return moveOrStay(from, action);
        } else if (roll < intendedProb + driftProb) {
            return moveOrStay(from, action.turnLeft());
        } else {
            return moveOrStay(from, action.turnRight());
        }
    }

    private Cell moveOrStay(Cell from, Action direction) {
        int nextX = from.getX() + direction.getDx();
        int nextY = from.getY() + direction.getDy();

        if (nextX < 0 || nextX >= width || nextY < 0 || nextY >= height) {
            return from;
        }

        Cell target = grid[nextX][nextY];
        return target.isWall() ? from : target;
    }

    public void setStepReward(double reward) {
        this.stepReward = reward;
        for (int x = 0; x < width; x++) {
            for (int y = 0; y < height; y++) {
                if (grid[x][y].getType() == Cell.Type.NORMAL) {
                    grid[x][y].setReward(reward);
                }
            }
        }
    }

    public int getWidth() {
        return width;
    }

    public int getHeight() {
        return height;
    }

    public Cell getCell(int x, int y) {
        return grid[x][y];
    }

    public Cell getStartCell() {
        return startCell;
    }

    public List<Cell> getAllCells() {
        List<Cell> cells = new ArrayList<>(width * height);
        for (int x = 0; x < width; x++) {
            for (int y = 0; y < height; y++) {
                cells.add(grid[x][y]);
            }
        }
        return cells;
    }
}