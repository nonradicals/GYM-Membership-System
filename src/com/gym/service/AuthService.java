package com.gym.service;

import com.gym.exception.AuthenticationException;
import com.gym.exception.AuthenticationException.Field;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Username and password login backed by a plain text file, demo-accounts.txt.
 *
 * DEMO ONLY: passwords are stored in plain text so they can be read out during the
 * capstone presentation. A real system would store salted hashes in the database.
 *
 * File format, one account per line:  Role | username | password | accountId
 */
public class AuthService {
    public static final Path FILE = Path.of("demo-accounts.txt");
    private static final int MAX_ATTEMPTS = 3;
    private static final Duration LOCK_TIME = Duration.ofSeconds(30);

    /** One line of the accounts file. */
    public record Credential(String role, String username, String password, String accountId) { }

    private final Path file;
    private final Map<String, Credential> byUsername = new LinkedHashMap<>();
    private int failedAttempts;
    private Instant lockedUntil = Instant.MIN;

    public AuthService() {
        this(FILE);
    }

    public AuthService(Path file) {
        this.file = file;
        if (!Files.exists(file)) {
            writeDefaults();
        }
        load(file);
        Path local = registrationFile();
        if (!local.equals(file) && Files.exists(local)) load(local);
    }

    private Path registrationFile() {
        return FILE.equals(file) ? Path.of("local-accounts.txt") : file;
    }

    /**
     * Checks the username and password for the chosen role.
     * Returns the account id (e.g. M001) the credentials belong to.
     */
    public String authenticate(String role, String username, String password) throws AuthenticationException {
        Instant now = Instant.now();
        if (now.isBefore(lockedUntil)) {
            long seconds = Duration.between(now, lockedUntil).getSeconds() + 1;
            throw new AuthenticationException("Too many failed attempts. Try again in " + seconds + " seconds.", Field.NONE);
        }
        if (username == null || username.isBlank()) {
            throw new AuthenticationException("Enter your username.", Field.USERNAME);
        }
        if (password == null || password.isEmpty()) {
            throw new AuthenticationException("Enter your password.", Field.PASSWORD);
        }

        Credential c = byUsername.get(username.trim().toLowerCase(Locale.ROOT));
        if (c == null || !c.password().equals(password)) {
            failedAttempts++;
            if (failedAttempts >= MAX_ATTEMPTS) {
                failedAttempts = 0;
                lockedUntil = now.plus(LOCK_TIME);
                throw new AuthenticationException("Too many failed attempts. Login is locked for "
                        + LOCK_TIME.getSeconds() + " seconds.", Field.NONE);
            }
            int left = MAX_ATTEMPTS - failedAttempts;
            throw new AuthenticationException("Incorrect username or password. " + left
                    + (left == 1 ? " attempt" : " attempts") + " left.", Field.PASSWORD);
        }
        if (!c.role().equalsIgnoreCase(role)) {
            throw new AuthenticationException("This is a " + c.role() + " account. Choose " + c.role()
                    + " above to log in.", Field.NONE);
        }
        failedAttempts = 0;
        return c.accountId();
    }

    public boolean isUsernameTaken(String username) {
        return username != null && byUsername.containsKey(username.trim().toLowerCase(Locale.ROOT));
    }

    /** Adds a login for a newly registered account and saves it to the file. */
    public void addAccount(String role, String username, String password, String accountId) {
        Credential c = new Credential(role, username.trim(), password, accountId);
        Path file = registrationFile();
        try {
            Files.writeString(file, format(c) + System.lineSeparator(), StandardCharsets.UTF_8,
                    java.nio.file.StandardOpenOption.CREATE, java.nio.file.StandardOpenOption.APPEND);
            byUsername.put(c.username().toLowerCase(Locale.ROOT), c);
        } catch (IOException e) {
            throw new UncheckedIOException("Could not save the new login to " + file, e);
        }
    }

    public List<Credential> getAccounts() {
        return new ArrayList<>(byUsername.values());
    }

    private void load(Path file) {
        try {
            for (String line : Files.readAllLines(file, StandardCharsets.UTF_8)) {
                String t = line.trim();
                if (t.isEmpty() || t.startsWith("#")) {
                    continue;
                }
                String[] p = t.split("\\|");
                if (p.length != 4) {
                    continue;
                }
                Credential c = new Credential(p[0].trim(), p[1].trim(), p[2].trim(), p[3].trim());
                byUsername.put(c.username().toLowerCase(Locale.ROOT), c);
            }
        } catch (IOException e) {
            throw new UncheckedIOException("Could not read " + file, e);
        }
    }

    private void writeDefaults() {
        List<String> lines = List.of(
                "# Demo login accounts for the Gym Membership System.",
                "# DEMO ONLY: passwords are plain text so they can be shown in the presentation.",
                "# Format: Role | username | password | accountId",
                "# New member logins are stored separately in local-accounts.txt.",
                "",
                format(new Credential("Member", "juan", "juan123", "M001")),
                format(new Credential("Member", "ana", "ana123", "M002")),
                format(new Credential("Trainer", "maria", "maria123", "T001")),
                format(new Credential("Trainer", "carlo", "carlo123", "T002")),
                format(new Credential("Admin", "admin", "admin123", "A001")),
                format(new Credential("Admin", "ops", "ops123", "A002")));
        try {
            Files.write(file, lines, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException("Could not create " + file, e);
        }
    }

    private static String format(Credential c) {
        return String.format("%-8s| %-10s| %-12s| %s", c.role(), c.username(), c.password(), c.accountId());
    }
}
