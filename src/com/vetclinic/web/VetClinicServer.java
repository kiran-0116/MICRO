package com.vetclinic.web;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import com.vetclinic.auth.AuthManager;
import com.vetclinic.auth.AuthManager.Session;
import com.vetclinic.auth.AuthManager.UserAccount;
import com.vetclinic.model.Pet;
import com.vetclinic.store.ClinicStore;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.Executors;

public class VetClinicServer {
    private final ClinicStore store;
    private final AuthManager auth;
    private final HttpServer server;

    public VetClinicServer(ClinicStore store, AuthManager auth, int port) throws IOException {
        this.store = store;
        this.auth = auth;
        this.server = HttpServer.create(new InetSocketAddress(port), 0);
        this.server.setExecutor(Executors.newFixedThreadPool(8));
        registerRoutes();
    }

    private void registerRoutes() {
        server.createContext("/login", exchange -> {
            String method = exchange.getRequestMethod();
            if ("GET".equalsIgnoreCase(method)) {
                if (auth.getSession(exchange) != null) {
                    redirect(exchange, "/");
                    return;
                }
                Map<String, String> query = parseParams(exchange.getRequestURI().getRawQuery());
                String err = "1".equals(query.get("error")) ? "Invalid User ID / username or password." : null;
                String createdId = query.get("created");
                sendHtml(exchange, 200, HtmlTemplates.loginPage(err, createdId));
                return;
            }
            if ("POST".equalsIgnoreCase(method)) {
                Map<String, String> form = readFormBody(exchange);
                Session session = auth.authenticate(form.get("username"), form.get("password"));
                if (session == null) {
                    redirect(exchange, "/login?error=1");
                    return;
                }
                exchange.getResponseHeaders().add("Set-Cookie",
                        AuthManager.SESSION_COOKIE + "=" + session.token() + "; Path=/; HttpOnly; SameSite=Lax");
                redirect(exchange, "/");
                return;
            }
            sendMethodNotAllowed(exchange);
        });

        server.createContext("/register", exchange -> {
            String method = exchange.getRequestMethod();
            if ("GET".equalsIgnoreCase(method)) {
                if (auth.getSession(exchange) != null) {
                    redirect(exchange, "/");
                    return;
                }
                Map<String, String> query = parseParams(exchange.getRequestURI().getRawQuery());
                sendHtml(exchange, 200, HtmlTemplates.registerPage(query.get("error")));
                return;
            }
            if ("POST".equalsIgnoreCase(method)) {
                Map<String, String> form = readFormBody(exchange);
                String password = form.getOrDefault("password", "");
                String confirm = form.getOrDefault("confirmPassword", "");
                if (!password.equals(confirm)) {
                    redirect(exchange, "/register?error=" + urlEncode("Passwords do not match."));
                    return;
                }
                try {
                    UserAccount created = auth.registerUser(
                            form.get("displayName"),
                            form.get("username"),
                            password
                    );
                    redirect(exchange, "/login?created=" + urlEncode(created.userId()));
                } catch (IllegalArgumentException ex) {
                    redirect(exchange, "/register?error=" + urlEncode(ex.getMessage()));
                }
                return;
            }
            sendMethodNotAllowed(exchange);
        });

        server.createContext("/logout", exchange -> {
            auth.logout(exchange);
            exchange.getResponseHeaders().add("Set-Cookie",
                    AuthManager.SESSION_COOKIE + "=; Path=/; Max-Age=0; HttpOnly; SameSite=Lax");
            redirect(exchange, "/login");
        });

        server.createContext("/", exchange -> {
            Session session = requireAuth(exchange);
            if (session == null) return;

            String path = exchange.getRequestURI().getPath();
            if (!"/".equals(path)) {
                sendHtml(exchange, 404, HtmlTemplates.errorPage("Not Found", "Page not found: " + path, session));
                return;
            }
            if (!"GET".equalsIgnoreCase(exchange.getRequestMethod())) {
                sendMethodNotAllowed(exchange);
                return;
            }
            Map<String, String> query = parseParams(exchange.getRequestURI().getRawQuery());
            String search = query.getOrDefault("q", "");
            sendHtml(exchange, 200, HtmlTemplates.dashboardPage(store, search, session));
        });

        server.createContext("/pet", exchange -> {
            Session session = requireAuth(exchange);
            if (session == null) return;

            if (!"GET".equalsIgnoreCase(exchange.getRequestMethod())) {
                sendMethodNotAllowed(exchange);
                return;
            }
            Map<String, String> query = parseParams(exchange.getRequestURI().getRawQuery());
            String id = query.getOrDefault("id", "");
            Pet pet = store.getPet(id);
            if (pet == null) {
                sendHtml(exchange, 404, HtmlTemplates.errorPage("Not Found", "No pet found with ID: " + id, session));
                return;
            }
            sendHtml(exchange, 200, HtmlTemplates.petBookPage(store, pet, session));
        });

        server.createContext("/pets/add", exchange -> {
            Session session = requireAdmin(exchange);
            if (session == null) return;
            if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
                sendMethodNotAllowed(exchange);
                return;
            }
            Map<String, String> form = readFormBody(exchange);
            Pet created = store.addPet(
                    form.get("name"),
                    form.get("species"),
                    form.get("breed"),
                    form.get("gender"),
                    form.get("dateOfBirth"),
                    parseDouble(form.get("weightKg")),
                    form.get("ownerName"),
                    form.get("ownerPhone"),
                    form.get("notes")
            );
            redirect(exchange, "/pet?id=" + urlEncode(created.getId()));
        });

        server.createContext("/pets/update", exchange -> {
            Session session = requireAdmin(exchange);
            if (session == null) return;
            if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
                sendMethodNotAllowed(exchange);
                return;
            }
            Map<String, String> form = readFormBody(exchange);
            String petId = form.getOrDefault("petId", "");
            store.updatePet(
                    petId,
                    form.get("name"),
                    form.get("species"),
                    form.get("breed"),
                    form.get("gender"),
                    form.get("dateOfBirth"),
                    parseDouble(form.get("weightKg")),
                    form.get("ownerName"),
                    form.get("ownerPhone"),
                    form.get("notes")
            );
            redirect(exchange, "/pet?id=" + urlEncode(petId));
        });

        server.createContext("/pets/delete", exchange -> {
            Session session = requireAdmin(exchange);
            if (session == null) return;
            if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
                sendMethodNotAllowed(exchange);
                return;
            }
            Map<String, String> form = readFormBody(exchange);
            store.deletePet(form.getOrDefault("petId", ""));
            redirect(exchange, "/");
        });

        server.createContext("/treatments/add", exchange -> {
            Session session = requireAdmin(exchange);
            if (session == null) return;
            if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
                sendMethodNotAllowed(exchange);
                return;
            }
            Map<String, String> form = readFormBody(exchange);
            String petId = form.getOrDefault("petId", "");
            store.addTreatment(
                    petId,
                    form.get("visitDate"),
                    form.get("diagnosis"),
                    form.get("treatment"),
                    form.get("medication"),
                    form.get("veterinarian"),
                    form.get("followUpDate"),
                    parseDouble(form.get("cost"))
            );
            redirect(exchange, "/pet?id=" + urlEncode(petId));
        });

        server.createContext("/treatments/delete", exchange -> {
            Session session = requireAdmin(exchange);
            if (session == null) return;
            if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
                sendMethodNotAllowed(exchange);
                return;
            }
            Map<String, String> form = readFormBody(exchange);
            String petId = form.getOrDefault("petId", "");
            store.deleteTreatment(form.getOrDefault("treatmentId", ""));
            redirect(exchange, "/pet?id=" + urlEncode(petId));
        });

        server.createContext("/vaccinations/add", exchange -> {
            Session session = requireAdmin(exchange);
            if (session == null) return;
            if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
                sendMethodNotAllowed(exchange);
                return;
            }
            Map<String, String> form = readFormBody(exchange);
            String petId = form.getOrDefault("petId", "");
            store.addVaccination(
                    petId,
                    form.get("vaccineName"),
                    form.get("dateGiven"),
                    form.get("nextDueDate"),
                    form.get("batchNumber"),
                    form.get("veterinarian"),
                    form.get("notes")
            );
            redirect(exchange, "/pet?id=" + urlEncode(petId));
        });

        server.createContext("/vaccinations/delete", exchange -> {
            Session session = requireAdmin(exchange);
            if (session == null) return;
            if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
                sendMethodNotAllowed(exchange);
                return;
            }
            Map<String, String> form = readFormBody(exchange);
            String petId = form.getOrDefault("petId", "");
            store.deleteVaccination(form.getOrDefault("vaccinationId", ""));
            redirect(exchange, "/pet?id=" + urlEncode(petId));
        });
    }

    private Session requireAuth(HttpExchange exchange) throws IOException {
        Session session = auth.getSession(exchange);
        if (session == null) {
            redirect(exchange, "/login");
            return null;
        }
        return session;
    }

    private Session requireAdmin(HttpExchange exchange) throws IOException {
        Session session = requireAuth(exchange);
        if (session == null) return null;
        if (!session.isAdmin()) {
            sendHtml(exchange, 403, HtmlTemplates.errorPage(
                    "Access Denied",
                    "Only Admin accounts can add, edit, or delete clinic records.",
                    session));
            return null;
        }
        return session;
    }

    public void start() {
        server.start();
    }

    public void stop() {
        server.stop(0);
    }

    private static Map<String, String> readFormBody(HttpExchange exchange) throws IOException {
        try (InputStream is = exchange.getRequestBody()) {
            String raw = new String(is.readAllBytes(), StandardCharsets.UTF_8);
            return parseParams(raw);
        }
    }

    private static Map<String, String> parseParams(String raw) {
        Map<String, String> map = new HashMap<>();
        if (raw == null || raw.isBlank()) return map;
        for (String pair : raw.split("&")) {
            int idx = pair.indexOf('=');
            if (idx >= 0) {
                String key = URLDecoder.decode(pair.substring(0, idx), StandardCharsets.UTF_8);
                String val = URLDecoder.decode(pair.substring(idx + 1), StandardCharsets.UTF_8);
                map.put(key, val);
            }
        }
        return map;
    }

    private static double parseDouble(String s) {
        if (s == null || s.isBlank()) return 0.0;
        try {
            return Double.parseDouble(s.trim());
        } catch (NumberFormatException e) {
            return 0.0;
        }
    }

    private static String urlEncode(String s) {
        return URLEncoder.encode(s == null ? "" : s, StandardCharsets.UTF_8);
    }

    private static void sendHtml(HttpExchange exchange, int statusCode, String html) throws IOException {
        byte[] bytes = html.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "text/html; charset=UTF-8");
        exchange.sendResponseHeaders(statusCode, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }

    private static void sendMethodNotAllowed(HttpExchange exchange) throws IOException {
        byte[] bytes = "Method Not Allowed".getBytes(StandardCharsets.UTF_8);
        exchange.sendResponseHeaders(405, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }

    private static void redirect(HttpExchange exchange, String location) throws IOException {
        exchange.getResponseHeaders().set("Location", location);
        exchange.sendResponseHeaders(303, -1);
        exchange.close();
    }
}
