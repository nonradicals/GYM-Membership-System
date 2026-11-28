package com.gym.db;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

public class DatabaseInitializer {
    private static final Path SCHEMA = Path.of("database", "schema.sql");
    private static final Path SEED = Path.of("database", "seed.sql");

    public static void initialize(Connection conn) throws SQLException, IOException {
        runScript(conn, SCHEMA);
        if (isEmpty(conn)) {
            runScript(conn, SEED);
        }
    }

    private static boolean isEmpty(Connection conn) throws SQLException {
        try (Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM members")) {
            rs.next();
            return rs.getInt(1) == 0;
        }
    }

    private static void runScript(Connection conn, Path file) throws SQLException, IOException {
        StringBuilder sql = new StringBuilder();
        for (String line : Files.readAllLines(file)) {
            if (!line.trim().startsWith("--")) {
                sql.append(line).append('\n');
            }
        }
        boolean oldAutoCommit = conn.getAutoCommit();
        conn.setAutoCommit(false);
        try (Statement st = conn.createStatement()) {
            for (String statement : sql.toString().split(";")) {
                if (!statement.isBlank()) {
                    st.addBatch(statement);
                }
            }
            st.executeBatch();
            conn.commit();
        } catch (SQLException e) {
            conn.rollback();
            throw e;
        } finally {
            conn.setAutoCommit(oldAutoCommit);
        }
    }
}
