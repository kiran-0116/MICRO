package com.vetclinic.auth;

import com.sun.net.httpserver.HttpExchange;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class AuthManager {
    public enum Role {
        ADMIN, USER
    }

    public record UserAccount(String userId, String username, String password, Role role, String displayName) {}

    public record Session(String token, String userId, String username, Role role, String displayName) {
        public boolean isAdmin() {
            return role == Role.ADMIN;
        }
    }

    public static final String SESSION_COOKIE = "VET_SESSION";

    private final Path usersFile;
    private final Map<String, UserAccount> accountsById = new LinkedHashMap<>();
    private final Map<String, Session> sessions = new ConcurrentHashMap<>();

    public AuthManager(Path dataDir) throws IOException {
        Files.createDirectories(dataDir);
        this.usersFile = dataDir.resolve("users.db");
        loadUsers();
    }

    private synchronized void loadUsers() throws IOException {
        if (!Files.exists(usersFile)) {
            UserAccount defaultAdmin = new UserAccount(
                    "USR-1001", "admin", "admin123", Role.ADMIN, "Clinic Admin"
            );
            accountsById.put(defaultAdmin.userId(), defaultAdmin);
            saveUsers();
            return;
        }

        for (String line : Files.readAllLines(usersFile, StandardCharsets.UTF_8)) {
            if (line.isBlank()) continue;
            String[] parts = line.split("\\|", -1);
            if (parts.length >= 5) {
                UserAccount account = new UserAccount(
                        decode(parts[0]),
                        decode(parts[1]),
                        decode(parts[2]),
                        Role.valueOf(decode(parts[3])),
                        decode(parts[4])
                );
                accountsById.put(account.userId(), account);
            }
        }
    }

    private synchronized void saveUsers() throws IOException {
        List<String> lines = new ArrayList<>();
        for (UserAccount acc : accountsById.values()) {
            lines.add(String.join("|",
                    encode(acc.userId()),
                    encode(acc.username()),
                    encode(acc.password()),
                    encode(acc.role().name()),
                    encode(acc.displayName())
            ));
        }
        Files.write(usersFile, lines, StandardCharsets.UTF_8);
    }

    public synchronized UserAccount registerUser(String displayName, String username, String password) throws IOException {
        String cleanName = displayName == null ? "" : displayName.trim();
        String cleanUser = username == null ? "" : username.trim();
        if (cleanName.isEmpty() || cleanUser.isEmpty() || password == null || password.isEmpty()) {
            throw new IllegalArgumentException("All fields are required.");
        }
        for (UserAccount existing : accountsById.values()) {
            if (existing.username().equalsIgnoreCase(cleanUser)) {
                throw new IllegalArgumentException("Username is already taken.");
            }
        }

        int num = 1001 + accountsById.size();
        String userId = "USR-" + num;
        while (accountsById.containsKey(userId)) {
            num++;
            userId = "USR-" + num;
        }

        UserAccount created = new UserAccount(userId, cleanUser, password, Role.USER, cleanName);
        accountsById.put(created.userId(), created);
        saveUsers();
        return created;
    }

    public synchronized Session authenticate(String loginIdOrUsername, String password) {
        if (loginIdOrUsername == null || password == null) return null;
        String input = loginIdOrUsername.trim();
        UserAccount matched = null;
        for (UserAccount acc : accountsById.values()) {
            if (acc.userId().equalsIgnoreCase(input) || acc.username().equalsIgnoreCase(input)) {
                matched = acc;
                break;
            }
        }
        if (matched == null || !matched.password().equals(password)) {
            return null;
        }
        String token = UUID.randomUUID().toString();
        Session session = new Session(token, matched.userId(), matched.username(), matched.role(), matched.displayName());
        sessions.put(token, session);
        return session;
    }

    public Session getSession(HttpExchange exchange) {
        List<String> cookieHeaders = exchange.getRequestHeaders().get("Cookie");
        if (cookieHeaders == null) return null;

        for (String header : cookieHeaders) {
            for (String part : header.split(";")) {
                String trimmed = part.trim();
                if (trimmed.startsWith(SESSION_COOKIE + "=")) {
                    String token = trimmed.substring((SESSION_COOKIE + "=").length()).trim();
                    Session session = sessions.get(token);
                    if (session != null) {
                        return session;
                    }
                }
            }
        }
        return null;
    }

    public void logout(HttpExchange exchange) {
        Session session = getSession(exchange);
        if (session != null) {
            sessions.remove(session.token());
        }
    }

    private static String encode(String value) {
        return Base64.getEncoder().encodeToString((value == null ? "" : value).getBytes(StandardCharsets.UTF_8));
    }

    private static String decode(String encoded) {
        if (encoded == null || encoded.isEmpty()) return "";
        return new String(Base64.getDecoder().decode(encoded), StandardCharsets.UTF_8);
    }
}
