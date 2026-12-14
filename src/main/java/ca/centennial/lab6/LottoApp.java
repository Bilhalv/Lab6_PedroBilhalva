package ca.centennial.lab6;

import java.sql.SQLException;
import java.util.Hashtable;

import javafx.application.Application;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

/**
 * Week 13 Lab 6 - JavaFX Lotto Number Generator.
 *
 * <p>The JavaFX Application Thread only handles input, validation and control
 * updates. Number generation and JDBC work are delegated to {@link LottoTask},
 * which runs on a background Thread and reports back with Platform.runLater.</p>
 */
public class LottoApp extends Application implements LottoTask.Listener {

    private static final int MAX_RUNS = 5;
    private static final int MIN_ALLOWED = 0;
    private static final int MAX_ALLOWED = 100;

    private final Hashtable<Integer, String> runResults = new Hashtable<>();

    private int completedRuns = 0;
    private boolean runInProgress = false;
    private LottoDatabase database;

    private TextField minimumField;
    private TextField maximumField;
    private TextField quantityField;
    private Button generateButton;
    private Label latestResultLabel;
    private TextArea historyArea;
    private Label statusLabel;
    private ProgressIndicator progressIndicator;

    @Override
    public void start(Stage stage) {
        minimumField = new TextField("1");
        maximumField = new TextField("49");
        quantityField = new TextField("6");

        generateButton = new Button("Generate Lotto Numbers");
        generateButton.setDefaultButton(true);
        generateButton.setOnAction(event -> handleGenerate());

        progressIndicator = new ProgressIndicator();
        progressIndicator.setPrefSize(22, 22);
        progressIndicator.setVisible(false);
        progressIndicator.setManaged(false);

        latestResultLabel = new Label("No draw yet.");
        latestResultLabel.setWrapText(true);
        latestResultLabel.setMaxWidth(Double.MAX_VALUE);
        latestResultLabel.setPadding(new Insets(12));
        latestResultLabel.setAlignment(Pos.CENTER_LEFT);
        latestResultLabel.setStyle(
                "-fx-font-size: 22px; -fx-font-weight: bold; -fx-text-fill: #0b4f8a;"
              + "-fx-background-color: white; -fx-border-color: #cbd5e1;"
              + "-fx-border-radius: 6px; -fx-background-radius: 6px;");

        historyArea = new TextArea();
        historyArea.setEditable(false);
        historyArea.setWrapText(false);
        historyArea.setPrefRowCount(8);
        historyArea.setStyle("-fx-font-family: 'monospace'; -fx-font-size: 13px;");

        statusLabel = new Label("Ready.");
        statusLabel.setWrapText(true);
        statusLabel.setStyle("-fx-font-weight: bold; -fx-text-fill: #1d4ed8;");

        Label title = new Label("Lotto Number Generator");
        title.setStyle("-fx-font-size: 24px; -fx-font-weight: bold; -fx-text-fill: #1f2937;");

        Label formCaption = new Label("Enter the draw settings");
        formCaption.setStyle("-fx-font-size: 14px; -fx-font-weight: bold; -fx-text-fill: #334155;");

        GridPane form = new GridPane();
        form.setHgap(10);
        form.setVgap(8);
        ColumnConstraints labelColumn = new ColumnConstraints();
        labelColumn.setMinWidth(150);
        form.getColumnConstraints().add(labelColumn);
        form.add(new Label("Minimum Number (0-100):"), 0, 0);
        form.add(minimumField, 1, 0);
        form.add(new Label("Maximum Number (0-100):"), 0, 1);
        form.add(maximumField, 1, 1);
        form.add(new Label("Quantity of Balls:"), 0, 2);
        form.add(quantityField, 1, 2);

        HBox actionRow = new HBox(12, generateButton, progressIndicator);
        actionRow.setAlignment(Pos.CENTER_LEFT);

        Label latestCaption = new Label("Latest Result");
        latestCaption.setStyle("-fx-font-size: 14px; -fx-font-weight: bold; -fx-text-fill: #334155;");

        Label historyCaption = new Label("Run History (this session)");
        historyCaption.setStyle("-fx-font-size: 14px; -fx-font-weight: bold; -fx-text-fill: #334155;");

        Label statusCaption = new Label("Status Message");
        statusCaption.setStyle("-fx-font-size: 14px; -fx-font-weight: bold; -fx-text-fill: #334155;");

        VBox root = new VBox(10,
                title,
                formCaption,
                form,
                actionRow,
                latestCaption,
                latestResultLabel,
                historyCaption,
                historyArea,
                statusCaption,
                statusLabel);
        root.setPadding(new Insets(18));
        root.setStyle("-fx-background-color: #f8fafc;");
        VBox.setVgrow(historyArea, Priority.ALWAYS);

        Scene scene = new Scene(root, 760, 680);
        stage.setTitle("Lotto Number Generator - Lab 6 - Pedro Bilhalva");
        stage.setScene(scene);
        stage.setMinWidth(680);
        stage.setMinHeight(600);
        stage.show();

        try {
            database = new LottoDatabase();
        } catch (RuntimeException ex) {
            database = null;
            generateButton.setDisable(true);
            setStatus("Configuration error: " + describe(ex), StatusType.ERROR);
        }
    }

    private void handleGenerate() {
        if (runInProgress) {
            setStatus("A draw is already in progress. Please wait for it to finish.", StatusType.INFO);
            return;
        }
        if (completedRuns >= MAX_RUNS) {
            setStatus("Session limit reached: only 5 successful runs are allowed. "
                    + "Restart the app to start a new session.", StatusType.ERROR);
            return;
        }
        if (database == null) {
            setStatus("The database configuration is not available. "
                    + "Check db.properties and restart the app.", StatusType.ERROR);
            return;
        }

        final int minimum;
        final int maximum;
        final int quantity;
        try {
            minimum = parseWholeNumber(minimumField, "Minimum Number");
            maximum = parseWholeNumber(maximumField, "Maximum Number");
            quantity = parseWholeNumber(quantityField, "Quantity of Balls");
            validateInput(minimum, maximum, quantity);
        } catch (IllegalArgumentException ex) {
            setStatus(ex.getMessage(), StatusType.ERROR);
            return;
        }

        runInProgress = true;
        generateButton.setDisable(true);
        setWorking(true);
        setStatus("Generating unique numbers and saving the draw to the database...",
                StatusType.INFO);

        Thread worker = new Thread(
                new LottoTask(minimum, maximum, quantity, database, this),
                "lotto-worker");
        worker.setDaemon(true);
        worker.start();
    }

    private static int parseWholeNumber(TextField field, String label) {
        String text = field.getText() == null ? "" : field.getText().trim();
        if (text.isEmpty()) {
            throw new IllegalArgumentException(label + " cannot be blank.");
        }
        if (!text.matches("[+-]?\\d+")) {
            throw new IllegalArgumentException(
                    label + " must be a whole number (no letters or decimals).");
        }
        try {
            return Integer.parseInt(text);
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException(
                    label + " is too large to be a valid whole number.");
        }
    }

    private static void validateInput(int minimum, int maximum, int quantity) {
        if (minimum < MIN_ALLOWED || minimum > MAX_ALLOWED) {
            throw new IllegalArgumentException("Minimum Number must be between 0 and 100.");
        }
        if (maximum < MIN_ALLOWED || maximum > MAX_ALLOWED) {
            throw new IllegalArgumentException("Maximum Number must be between 0 and 100.");
        }
        if (minimum > maximum) {
            throw new IllegalArgumentException(
                    "Minimum Number cannot be greater than Maximum Number.");
        }
        if (quantity <= 0) {
            throw new IllegalArgumentException(
                    "Quantity of Balls must be a positive whole number.");
        }

        int availableValues = maximum - minimum + 1;
        if (quantity > availableValues) {
            throw new IllegalArgumentException(
                    "Quantity of Balls cannot exceed the " + availableValues
                    + " available value(s) between " + minimum + " and " + maximum + ".");
        }
    }

    @Override
    public void onDrawSaved(int runId, String numbers) {
        runInProgress = false;
        completedRuns++;
        runResults.put(completedRuns, numbers);

        latestResultLabel.setText(numbers);
        refreshHistory();
        setWorking(false);
        generateButton.setDisable(completedRuns >= MAX_RUNS);

        int remaining = MAX_RUNS - completedRuns;
        if (remaining > 0) {
            setStatus("Run " + completedRuns + " saved successfully (database run_id "
                    + runId + "). " + remaining + " run(s) remaining this session.",
                    StatusType.SUCCESS);
        } else {
            setStatus("Run " + completedRuns + " saved successfully (database run_id "
                    + runId + "). Session limit reached: restart the app to start a new session.",
                    StatusType.SUCCESS);
        }
    }

    @Override
    public void onDrawFailed(Throwable error) {
        runInProgress = false;
        setWorking(false);
        generateButton.setDisable(completedRuns >= MAX_RUNS);

        String message;
        if (error instanceof SQLException) {
            message = "Database error: " + describe(error)
                    + " The draw was not saved and was not counted.";
        } else {
            message = "Draw failed: " + describe(error) + " The draw was not counted.";
        }
        setStatus(message, StatusType.ERROR);
    }

    private void refreshHistory() {
        StringBuilder builder = new StringBuilder();
        runResults.keySet().stream().sorted().forEach(runNumber ->
                builder.append("Run ").append(runNumber).append(": ")
                        .append(runResults.get(runNumber))
                        .append(System.lineSeparator()));
        historyArea.setText(builder.toString());
    }

    private void setWorking(boolean working) {
        progressIndicator.setVisible(working);
        progressIndicator.setManaged(working);
    }

    private void setStatus(String message, StatusType type) {
        String color = switch (type) {
            case INFO -> "#1d4ed8";
            case SUCCESS -> "#15803d";
            case ERROR -> "#b91c1c";
        };
        statusLabel.setText(message);
        statusLabel.setStyle("-fx-font-weight: bold; -fx-text-fill: " + color + ";");
    }

    private static String describe(Throwable error) {
        String message = error.getMessage();
        return message == null || message.isBlank()
                ? error.getClass().getSimpleName()
                : message;
    }

    private enum StatusType {
        INFO, SUCCESS, ERROR
    }

    public static void main(String[] args) {
        launch(args);
    }
}
