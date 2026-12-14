package ca.centennial.lab6;

import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Properties;

/**
 * All JDBC work for the lotto application.
 *
 * <p>Every public method here is called from {@link LottoTask}'s background
 * thread, never from the JavaFX Application Thread.</p>
 */
public final class LottoDatabase {

    private static final String INSERT_SQL =
            "INSERT INTO lotto_results "
          + "(minimum_number, maximum_number, quantity, generated_numbers) "
          + "VALUES (?, ?, ?, ?)";

    private final String url;
    private final String user;
    private final String password;

    public LottoDatabase() {
        Properties properties = new Properties();
        try (InputStream input = LottoDatabase.class.getResourceAsStream("/db.properties")) {
            if (input == null) {
                throw new IllegalStateException("db.properties was not found on the classpath.");
            }
            properties.load(input);
        } catch (IOException ex) {
            throw new IllegalStateException("Could not read db.properties: " + ex.getMessage(), ex);
        }

        this.url = properties.getProperty("db.url");
        this.user = properties.getProperty("db.user");
        this.password = properties.getProperty("db.password", "");

        if (url == null || url.isBlank() || user == null || user.isBlank()) {
            throw new IllegalStateException(
                    "db.properties must contain non-blank db.url and db.user values.");
        }
    }

    /**
     * Inserts one completed draw and returns the database-generated run_id.
     *
     * @throws SQLException if the connection or insert fails
     */
    public int saveDraw(int minimum, int maximum, int quantity, String generatedNumbers)
            throws SQLException {

        try (Connection connection = DriverManager.getConnection(url, user, password);
             PreparedStatement statement = connection.prepareStatement(
                     INSERT_SQL, Statement.RETURN_GENERATED_KEYS)) {

            statement.setInt(1, minimum);
            statement.setInt(2, maximum);
            statement.setInt(3, quantity);
            statement.setString(4, generatedNumbers);

            int affectedRows = statement.executeUpdate();
            if (affectedRows != 1) {
                throw new SQLException(
                        "The draw insert affected " + affectedRows + " rows instead of 1.");
            }

            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getInt(1);
                }
            }
            throw new SQLException(
                    "The draw was inserted but the database did not return a run_id.");
        }
    }
}
