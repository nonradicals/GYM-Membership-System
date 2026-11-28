package com.gym.db;

import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

public class DatabaseConnection {
    private static final Path CONFIG_FILE = Path.of("db.properties");
    private static DatabaseConnection instance;

    private final String url;
    private final String user;
    private final String password;
    private Connection connection;

    private DatabaseConnection(Properties props) {
        this.url = props.getProperty("db.url", "").trim();
        this.user = props.getProperty("db.user", "").trim();
        this.password = props.getProperty("db.password", "");
    }

    public static boolean isConfigured() {
        if (!Files.exists(CONFIG_FILE)) {
            return false;
        }
        Properties props = readConfig();
        return !props.getProperty("db.url", "").isBlank() && !props.getProperty("db.password", "").isBlank();
    }

    public static DatabaseConnection getInstance() {
        if (instance == null) {
            instance = new DatabaseConnection(readConfig());
        }
        return instance;
    }

    private static Properties readConfig() {
        Properties props = new Properties();
        try (InputStream in = new FileInputStream(CONFIG_FILE.toFile())) {
            props.load(in);
        } catch (IOException e) {
            throw new IllegalStateException("Could not read " + CONFIG_FILE.toAbsolutePath(), e);
        }
        return props;
    }

    public Connection getConnection() throws SQLException {
        if (connection == null || connection.isClosed() || !connection.isValid(5)) {
            connection = DriverManager.getConnection(url, user, password);
        }
        return connection;
    }

    public void close() {
        try {
            if (connection != null && !connection.isClosed()) {
                connection.close();
            }
        } catch (SQLException ignored) {
        }
    }
}
