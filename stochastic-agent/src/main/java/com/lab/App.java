package com.lab;

import javafx.application.Application;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.geometry.VPos;
import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Separator;
import javafx.scene.control.Spinner;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.TextAlignment;
import javafx.stage.Stage;

public class App extends Application {

    private static final double CANVAS_WIDTH = 760;
    private static final double CANVAS_HEIGHT = 540;
    private static final double AXIS_MARGIN = 32;

    private Environment environment;
    private Agent agent;

    private Canvas canvas;
    private Spinner<Integer> widthSpinner;
    private Spinner<Integer> heightSpinner;
    private Button stepButton;
    private Label statsLabel;
    private Label eventLabel;

    private int stepCount;

    @Override
    public void start(Stage stage) {
        BorderPane root = new BorderPane();
        root.setStyle("-fx-background-color: #f4f6f9;");

        root.setTop(createControlPanel());
        root.setCenter(createCanvasPane());
        root.setBottom(createStatusBar());

        createNewWorld();

        Scene scene = new Scene(root, 840, 680);
        stage.setTitle("Стохастическая среда — Policy Iteration");
        stage.setScene(scene);
        stage.setResizable(false);
        stage.show();
    }

    private HBox createControlPanel() {
        widthSpinner = new Spinner<>(2, 15, 4);
        widthSpinner.setPrefWidth(65);
        widthSpinner.setEditable(true);

        heightSpinner = new Spinner<>(2, 15, 3);
        heightSpinner.setPrefWidth(65);
        heightSpinner.setEditable(true);

        Button generateButton = new Button("Новая карта");
        generateButton.setOnAction(e -> createNewWorld());

        stepButton = new Button("Шаг");
        stepButton.setPrefWidth(80);
        stepButton.setOnAction(e -> performSingleStep());

        Button resetButton = new Button("Сброс агента");
        resetButton.setOnAction(e -> resetAgentOnly());

        HBox panel = new HBox(10,
                new Label("Ширина:"), widthSpinner,
                new Label("Высота:"), heightSpinner,
                generateButton,
                new Separator(),
                stepButton, resetButton
        );
        panel.setAlignment(Pos.CENTER_LEFT);
        panel.setPadding(new Insets(12, 16, 12, 16));
        panel.setStyle("-fx-background-color: #ffffff; -fx-border-color: #dcdfe6; -fx-border-width: 0 0 1 0;");
        return panel;
    }

    private StackPane createCanvasPane() {
        canvas = new Canvas(CANVAS_WIDTH, CANVAS_HEIGHT);
        StackPane pane = new StackPane(canvas);
        pane.setPadding(new Insets(12));
        return pane;
    }

    private HBox createStatusBar() {
        statsLabel = new Label();
        statsLabel.setFont(Font.font("System", FontWeight.SEMI_BOLD, 13));

        eventLabel = new Label();
        eventLabel.setStyle("-fx-text-fill: #4b5563;");

        HBox statusBar = new HBox(24, statsLabel, eventLabel);
        statusBar.setAlignment(Pos.CENTER_LEFT);
        statusBar.setPadding(new Insets(10, 16, 10, 16));
        statusBar.setStyle("-fx-background-color: #ffffff; -fx-border-color: #dcdfe6; -fx-border-width: 1 0 0 0;");
        return statusBar;
    }

    private void createNewWorld() {
        int width = widthSpinner.getValue();
        int height = heightSpinner.getValue();

        environment = new Environment(width, height);
        agent = new Agent(environment);
        agent.findOptimalPolicy();
        stepCount = 0;

        eventLabel.setText("Стратегия рассчитана за " + agent.getIterationsCount() + " итераций.");
        updateControls();
        updateStats();
        drawWorld();
    }

    private void resetAgentOnly() {
        agent.resetPosition();
        stepCount = 0;

        eventLabel.setText("Агент возвращён на старт (1, 1).");
        updateControls();
        updateStats();
        drawWorld();
    }

    private void performSingleStep() {
        if (agent.isFinished()) {
            return;
        }

        Cell from = agent.getCurrentCell();
        Cell to = agent.move();
        Action chosen = agent.getLastAction();
        stepCount++;

        Cell intended = getIntendedCell(from, chosen);
        String driftNote = !to.equals(intended) ? " (снос ветром!)" : "";

        if (agent.isFinished()) {
            String outcome = to.getReward() > 0 ? "Цель +1 достигнута!" : "Попадание в ловушку -1!";
            eventLabel.setText(String.format("Ход %s → (%d,%d)%s — %s",
                    chosen.getSymbol(), to.getX() + 1, to.getY() + 1, driftNote, outcome));
        } else {
            eventLabel.setText(String.format("Ход %s: (%d,%d) → (%d,%d)%s",
                    chosen.getSymbol(),
                    from.getX() + 1, from.getY() + 1,
                    to.getX() + 1, to.getY() + 1,
                    driftNote));
        }

        updateControls();
        updateStats();
        drawWorld();
    }

    private Cell getIntendedCell(Cell from, Action action) {
        int nx = from.getX() + action.getDx();
        int ny = from.getY() + action.getDy();
        if (nx < 0 || nx >= environment.getWidth() || ny < 0 || ny >= environment.getHeight()) {
            return from;
        }
        Cell target = environment.getCell(nx, ny);
        return target.isWall() ? from : target;
    }

    private void updateControls() {
        stepButton.setDisable(agent == null || agent.isFinished());
    }

    private void updateStats() {
        Cell cur = agent.getCurrentCell();
        statsLabel.setText(String.format("Шагов: %d  |  Позиция: (%d, %d)  |  Суммарная награда: %.2f",
                stepCount, cur.getX() + 1, cur.getY() + 1, agent.getTotalReward()));
    }

    private void drawWorld() {
        GraphicsContext gc = canvas.getGraphicsContext2D();
        gc.clearRect(0, 0, CANVAS_WIDTH, CANVAS_HEIGHT);

        int cols = environment.getWidth();
        int rows = environment.getHeight();

        double availW = CANVAS_WIDTH - AXIS_MARGIN - 16;
        double availH = CANVAS_HEIGHT - AXIS_MARGIN - 16;
        double cellSize = Math.min(availW / cols, availH / rows);

        double gridW = cellSize * cols;
        double gridH = cellSize * rows;
        double offsetX = AXIS_MARGIN + (availW - gridW) / 2.0;
        double offsetY = 8 + (availH - gridH) / 2.0;

        for (int x = 0; x < cols; x++) {
            for (int y = 0; y < rows; y++) {
                Cell cell = environment.getCell(x, y);
                double px = offsetX + x * cellSize;
                double py = offsetY + (rows - 1 - y) * cellSize; // y=0 снизу

                drawCell(gc, cell, px, py, cellSize);
            }
        }

        gc.setFill(Color.web("#4b5563"));
        gc.setFont(Font.font("System", FontWeight.BOLD, 13));
        gc.setTextAlign(TextAlignment.CENTER);
        gc.setTextBaseline(VPos.CENTER);

        for (int x = 0; x < cols; x++) {
            double cx = offsetX + x * cellSize + cellSize / 2.0;
            gc.fillText(String.valueOf(x + 1), cx, offsetY + gridH + 16);
        }
        for (int y = 0; y < rows; y++) {
            double cy = offsetY + (rows - 1 - y) * cellSize + cellSize / 2.0;
            gc.fillText(String.valueOf(y + 1), offsetX - 16, cy);
        }

        Cell current = agent.getCurrentCell();
        double agentCx = offsetX + current.getX() * cellSize + cellSize / 2.0;
        double agentCy = offsetY + (rows - 1 - current.getY()) * cellSize + cellSize / 2.0;
        double radius = cellSize * 0.22;

        gc.setFill(Color.web("#2563eb"));
        gc.fillOval(agentCx - radius, agentCy - radius, radius * 2, radius * 2);
        gc.setStroke(Color.WHITE);
        gc.setLineWidth(Math.max(2, cellSize * 0.04));
        gc.strokeOval(agentCx - radius, agentCy - radius, radius * 2, radius * 2);
    }

    private void drawCell(GraphicsContext gc, Cell cell, double px, double py, double size) {
        if (cell.isWall()) {
            gc.setFill(Color.web("#334155"));
        } else if (cell.isTerminal()) {
            gc.setFill(cell.getReward() > 0 ? Color.web("#dcfce7") : Color.web("#fee2e2"));
        } else if (agent.getPathHistory().contains(cell)) {
            gc.setFill(Color.web("#dbeafe"));
        } else {
            gc.setFill(Color.WHITE);
        }
        gc.fillRect(px, py, size, size);

        gc.setStroke(Color.web("#94a3b8"));
        gc.setLineWidth(1.5);
        gc.strokeRect(px, py, size, size);

        double cx = px + size / 2.0;
        double cy = py + size / 2.0;
        gc.setTextAlign(TextAlignment.CENTER);
        gc.setTextBaseline(VPos.CENTER);

        if (cell.isWall()) {
            return;
        }

        if (cell.isTerminal()) {
            boolean positive = cell.getReward() > 0;
            Color accent = positive ? Color.web("#16a34a") : Color.web("#dc2626");

            gc.setFill(accent);
            gc.setFont(Font.font("System", FontWeight.BOLD, Math.max(14, size * 0.28)));
            gc.fillText(positive ? "+1" : "-1", cx, cy);
            return;
        }

        if (cell.equals(environment.getStartCell())) {
            gc.setFill(Color.web("#1d4ed8"));
            gc.setFont(Font.font("System", FontWeight.BOLD, Math.max(9, size * 0.12)));
            gc.fillText("START", cx, py + size * 0.14);
        }

        Action action = agent.getPolicyAction(cell);
        if (action != null) {
            gc.setFill(Color.web("#1e293b"));
            gc.setFont(Font.font("System", FontWeight.BOLD, Math.max(14, size * 0.34)));
            gc.fillText(action.getSymbol(), cx, cy - size * 0.06);
        }

        double utility = agent.getUtility(cell);
        gc.setFill(Color.web("#475569"));
        gc.setFont(Font.font("Monospaced", FontWeight.SEMI_BOLD, Math.max(10, size * 0.15)));
        gc.fillText(String.format("%.3f", utility), cx, py + size * 0.82);
    }

    public static void main(String[] args) {
        launch();
    }
}