package com.lab;
public enum Action {
    UP(0, 1, "↑"),
    DOWN(0, -1, "↓"),
    LEFT(-1, 0, "←"),
    RIGHT(1, 0, "→");

    private final int dx;
    private final int dy;
    private final String symbol;

    Action(int dx, int dy, String symbol) {
        this.dx = dx;
        this.dy = dy;
        this.symbol = symbol;
    }

    public int getDx() {
        return dx;
    }

    public int getDy() {
        return dy;
    }

    public String getSymbol() {
        return symbol;
    }

    public Action turnLeft() {
        return switch (this) {
            case UP -> LEFT;
            case LEFT -> DOWN;
            case DOWN -> RIGHT;
            case RIGHT -> UP;
        };
    }

    public Action turnRight() {
        return switch (this) {
            case UP -> RIGHT;
            case LEFT -> UP;
            case DOWN -> LEFT;
            case RIGHT -> DOWN;
        };
    }

}
