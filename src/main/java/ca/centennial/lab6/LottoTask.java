package ca.centennial.lab6;

import java.security.SecureRandom;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;

import javafx.application.Platform;

/**
 * Background task that generates a unique, sorted lotto draw with
 * {@link SecureRandom} and saves it through JDBC.
 *
 * <p>This class never touches JavaFX controls. Results are handed back through
 * {@link Platform#runLater(Runnable)}, so the listener always runs on the
 * JavaFX Application Thread.</p>
 */
public final class LottoTask implements Runnable {

    /** Callbacks are always invoked on the JavaFX Application Thread. */
    public interface Listener {
        void onDrawSaved(int runId, String numbers);

        void onDrawFailed(Throwable error);
    }

    /** SecureRandom is required by the lab; java.util.Random and Math.random() are not used. */
    private static final SecureRandom RANDOM = new SecureRandom();

    private final int minimum;
    private final int maximum;
    private final int quantity;
    private final LottoDatabase database;
    private final Listener listener;

    public LottoTask(int minimum, int maximum, int quantity,
                     LottoDatabase database, Listener listener) {
        this.minimum = minimum;
        this.maximum = maximum;
        this.quantity = quantity;
        this.database = database;
        this.listener = listener;
    }

    @Override
    public void run() {
        try {
            String numbers = generateNumbers();
            int runId = database.saveDraw(minimum, maximum, quantity, numbers);
            Platform.runLater(() -> listener.onDrawSaved(runId, numbers));
        } catch (Exception ex) {
            Platform.runLater(() -> listener.onDrawFailed(ex));
        }
    }

    /**
     * Generates {@code quantity} unique values in [minimum, maximum], sorted in
     * ascending order. A TreeSet rejects duplicates automatically and keeps the
     * values sorted.
     */
    String generateNumbers() {
        int rangeSize = maximum - minimum + 1;
        if (quantity <= 0 || quantity > rangeSize) {
            throw new IllegalArgumentException(
                    "Quantity must be between 1 and " + rangeSize + " for this range.");
        }

        Set<Integer> picked = new TreeSet<>();
        while (picked.size() < quantity) {
            picked.add(minimum + RANDOM.nextInt(rangeSize));
        }

        return picked.stream()
                .map(String::valueOf)
                .collect(Collectors.joining(", "));
    }
}
