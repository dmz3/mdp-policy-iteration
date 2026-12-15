package com.lab;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class Agent {

    private static final double EPSILON = 1e-6;
    private static final int MAX_EVAL_ITERATIONS = 200;
    private static final int MAX_POLICY_ITERATIONS = 100;

    private final Environment environment;
    private double gamma;

    private Cell currentCell;
    private Action lastAction;
    private double totalReward;
    private int iterationsCount;

    private final Map<Cell, Double> utilities = new HashMap<>();
    private final Map<Cell, Action> policy = new HashMap<>();
    private final List<Cell> pathHistory = new ArrayList<>();

    public Agent(Environment environment) {
        this(environment, 1.0);
    }

    public Agent(Environment environment, double gamma) {
        this.environment = environment;
        this.gamma = gamma;
        initStrategyAndUtilities();
        resetPosition();
    }

    /**
     * Задает начальные полезности и стартовую (произвольную) стратегию.
     */
    private void initStrategyAndUtilities() {
        utilities.clear();
        policy.clear();

        for (Cell cell : environment.getAllCells()) {
            if (cell.isTerminal()) {
                utilities.put(cell, cell.getReward());
            } else if (cell.getType() == Cell.Type.NORMAL) {
                utilities.put(cell, 0.0);
                policy.put(cell, Action.UP);
            }
        }
    }

    /**
     * Основной алгоритм итерации по стратегиям (Policy Iteration):
     * чередует оценку стратегии и её улучшение до сходимости.
     */
    public void findOptimalPolicy() {
        initStrategyAndUtilities();
        iterationsCount = 0;

        boolean policyChanged;
        do {
            evaluatePolicy();
            policyChanged = improvePolicy();
            iterationsCount++;
        } while (policyChanged && iterationsCount < MAX_POLICY_ITERATIONS);
    }

    /**
     * Фаза 1: Оценка стратегии (Policy Evaluation).
     * Вычисляет полезности состояний U(s) для текущей стратегии pi.
     */
    public void evaluatePolicy() {
        for (int i = 0; i < MAX_EVAL_ITERATIONS; i++) {
            double maxDelta = 0.0;
            Map<Cell, Double> nextUtilities = new HashMap<>(utilities);

            for (Cell cell : environment.getAllCells()) {
                if (cell.getType() != Cell.Type.NORMAL) {
                    continue;
                }

                Action action = policy.get(cell);
                double expectedUtility = calculateExpectedUtility(cell, action);
                double newUtility = cell.getReward() + gamma * expectedUtility;

                maxDelta = Math.max(maxDelta, Math.abs(newUtility - utilities.get(cell)));
                nextUtilities.put(cell, newUtility);
            }

            utilities.clear();
            utilities.putAll(nextUtilities);

            if (maxDelta < EPSILON) {
                break;
            }
        }
    }

    /**
     * Фаза 2: Улучшение стратегии (Policy Improvement).
     * Для каждой клетки выбирает действие с максимальной ожидаемой полезностью.
     */
    public boolean improvePolicy() {
        boolean policyChanged = false;

        for (Cell cell : environment.getAllCells()) {
            if (cell.getType() != Cell.Type.NORMAL) {
                continue;
            }

            Action currentAction = policy.get(cell);
            double bestValue = calculateExpectedUtility(cell, currentAction);
            Action bestAction = currentAction;

            for (Action candidate : Action.values()) {
                double candidateValue = calculateExpectedUtility(cell, candidate);
                if (candidateValue > bestValue + 1e-9) {
                    bestValue = candidateValue;
                    bestAction = candidate;
                }
            }

            if (bestAction != currentAction) {
                policy.put(cell, bestAction);
                policyChanged = true;
            }
        }

        return policyChanged;
    }

    /**
     * Считает сумму T(s, a, s') * U(s') для заданной клетки и действия.
     */
    public double calculateExpectedUtility(Cell cell, Action action) {
        double sum = 0.0;
        Map<Cell, Double> transitions = environment.getTransitions(cell, action);

        for (Map.Entry<Cell, Double> entry : transitions.entrySet()) {
            Cell nextCell = entry.getKey();
            double probability = entry.getValue();
            sum += probability * utilities.getOrDefault(nextCell, 0.0);
        }

        return sum;
    }

    /**
     * Принятие решения о направлении движения в текущей клетке.
     */
    public Action decideAction() {
        return policy.get(currentCell);
    }

    /**
     * Перемещение агента на один шаг в стохастической среде.
     */
    public Cell move() {
        if (isFinished()) {
            return currentCell;
        }

        Action action = decideAction();
        lastAction = action;
        currentCell = environment.executeAction(currentCell, action);
        pathHistory.add(currentCell);
        totalReward += currentCell.getReward();
        return currentCell;
    }

    public void resetPosition() {
        this.currentCell = environment.getStartCell();
        this.lastAction = null;
        this.pathHistory.clear();
        this.pathHistory.add(currentCell);
        this.totalReward = currentCell.getReward();
    }

    public boolean isFinished() {
        return currentCell.isTerminal();
    }

    public Cell getCurrentCell() {
        return currentCell;
    }

    public Action getLastAction() {
        return lastAction;
    }

    public double getTotalReward() {
        return totalReward;
    }

    public int getIterationsCount() {
        return iterationsCount;
    }

    public double getGamma() {
        return gamma;
    }

    public void setGamma(double gamma) {
        this.gamma = gamma;
    }

    public double getUtility(Cell cell) {
        return utilities.getOrDefault(cell, 0.0);
    }

    public Action getPolicyAction(Cell cell) {
        return policy.get(cell);
    }

    public List<Cell> getPathHistory() {
        return Collections.unmodifiableList(pathHistory);
    }
}