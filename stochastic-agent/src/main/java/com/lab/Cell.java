package com.lab;
import java.util.Objects;

public class Cell {
    
    public enum Type {
        NORMAL,
        WALL,
        TERMINAL
    }

    private final int x;
    private final int y;
    private final Type type;
    private double reward;

    public Cell(int x, int y, Type type, double reward) {
        this.x = x;
        this.y = y;
        this.type = type;
        this.reward = reward;
    }

    public int getX() {
        return x;
    }

    public int getY() {
        return y;
    }

    public Type getType() {
        return type;
    }

    public double getReward() {
        return reward;
    }

    public double setReward(double reward) {
        return this.reward = reward;
    }

    public boolean isWall() {
        return type == Type.WALL;
    }

    public boolean isTerminal() {
        return type == Type.TERMINAL;
    }

    public boolean isNormal() {
        return type == Type.NORMAL;
    }

    public boolean isPossible() {
        return type != Type.WALL;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Cell cell)) return false;
        return x == cell.x && y == cell.y;
    }
    
    @Override
    public int hashCode() {
        return Objects.hash(x, y);
    }

    @Override
    public String toString() {
        return String.format("Cell(%d, %d)[%s, R=%.2f]", x + 1, y + 1, type, reward);
    }

}
