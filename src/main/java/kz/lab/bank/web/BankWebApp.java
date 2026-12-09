package kz.lab.bank.web;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import kz.lab.bank.Account;
import kz.lab.bank.AccountService;
import kz.lab.bank.AccountType;
import kz.lab.bank.BankException;
import kz.lab.bank.InMemoryAccountRepository;
import kz.lab.bank.Transaction;

import java.io.IOException;
import java.io.OutputStream;
import java.math.BigDecimal;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.util.HashMap;
import java.util.Map;

/**
 * Small web UI over AccountService, built on the JDK HTTP server (no extra dependencies).
 * Used by the Selenium UI tests and by the HTTP integration tests.
 * Run: mvn exec:java   (port from APP_PORT, default 8081)
 */
public class BankWebApp {
    private final AccountService service;
    private HttpServer server;

    public BankWebApp(AccountService service) {
        this.service = service;
    }

    public static void main(String[] args) throws IOException {
        int port = Integer.parseInt(System.getenv().getOrDefault("APP_PORT", "8081"));
        BankWebApp app = new BankWebApp(new AccountService(new InMemoryAccountRepository(), Clock.systemDefaultZone()));
        app.start(port);
        System.out.println("Bank app started: http://localhost:" + app.port() + "/");
    }

    /** Starts the server; port 0 picks a free port. */
    public void start(int port) throws IOException {
        server = HttpServer.create(new InetSocketAddress(port), 0);
        server.createContext("/", this::route);
        server.start();
    }

    public int port() {
        return server.getAddress().getPort();
    }

    public void stop() {
        if (server != null) {
            server.stop(0);
        }
    }

    private void route(HttpExchange ex) throws IOException {
        String path = ex.getRequestURI().getPath();
        String method = ex.getRequestMethod();
        Map<String, String> query = parse(ex.getRequestURI().getRawQuery());
        try {
            if (method.equals("GET") && path.equals("/")) {
                html(ex, 200, homePage(query));
            } else if (method.equals("GET") && path.equals("/accounts")) {
                html(ex, 200, accountsPage());
            } else if (method.equals("GET") && path.equals("/account")) {
                html(ex, 200, accountPage(query));
            } else if (method.equals("POST") && path.equals("/open")) {
                Map<String, String> form = form(ex);
                Account acc = service.open(form.get("owner"), AccountType.valueOf(form.getOrDefault("type", "CURRENT")));
                redirect(ex, "/account?id=" + acc.getId() + "&ok=" + enc("Account created"));
            } else if (method.equals("POST") && path.startsWith("/account/")) {
                accountAction(ex, path.substring("/account/".length()), form(ex));
            } else if (method.equals("GET") && path.startsWith("/api/accounts/")) {
                Account acc = service.get(path.substring("/api/accounts/".length()));
                json(ex, 200, toJson(acc));
            } else if (method.equals("POST") && path.equals("/api/accounts")) {
                Map<String, String> form = form(ex);
                Account acc = service.open(form.get("owner"), AccountType.valueOf(form.getOrDefault("type", "CURRENT")));
                json(ex, 201, toJson(acc));
            } else if (method.equals("POST") && path.startsWith("/api/")) {
                apiAction(ex, path, form(ex));
            } else {
                html(ex, 404, page("Not found", "<p id=\"message\" class=\"error\">Page not found</p>"));
            }
        } catch (BankException | IllegalArgumentException e) {
            if (path.startsWith("/api/")) {
                json(ex, 400, "{\"error\":\"" + jsonEsc(e.getMessage()) + "\"}");
            } else if (path.startsWith("/account/") || path.equals("/open")) {
                String id = query.getOrDefault("id", "");
                String target = id.isEmpty() ? "/" : "/account?id=" + enc(id);
                redirect(ex, target + (target.contains("?") ? "&" : "?") + "err=" + enc(e.getMessage()));
            } else {
                html(ex, 400, page("Error", "<p id=\"message\" class=\"error\">" + esc(e.getMessage()) + "</p>"));
            }
        }
    }

    private void accountAction(HttpExchange ex, String action, Map<String, String> form) throws IOException {
        String id = form.get("id");
        String back = "/account?id=" + enc(id);
        try {
            String msg = switch (action) {
                case "deposit" -> "Deposited " + service.deposit(id, amount(form)).toPlainString();
                case "withdraw" -> "Withdrawn. Balance " + service.withdraw(id, amount(form)).toPlainString();
                case "transfer" -> "Transfer done. Fee " + service.transfer(id, form.get("to"), amount(form)).toPlainString();
                default -> throw new BankException("Unknown action " + action);
            };
            redirect(ex, back + "&ok=" + enc(msg));
        } catch (BankException | IllegalArgumentException e) {
            redirect(ex, back + "&err=" + enc(e.getMessage()));
        }
    }

    private void apiAction(HttpExchange ex, String path, Map<String, String> form) throws IOException {
        String id = form.get("id");
        switch (path) {
            case "/api/deposit" -> service.deposit(id, amount(form));
            case "/api/withdraw" -> service.withdraw(id, amount(form));
            case "/api/transfer" -> service.transfer(id, form.get("to"), amount(form));
            default -> throw new BankException("Unknown API " + path);
        }
        json(ex, 200, toJson(service.get(id)));
    }

    private static BigDecimal amount(Map<String, String> form) {
        String raw = form.getOrDefault("amount", "").trim();
        if (raw.isEmpty()) {
            throw new BankException("Amount is required");
        }
        try {
            return new BigDecimal(raw);
        } catch (NumberFormatException e) {
            throw new BankException("Amount must be a number");
        }
    }

    // ---------- pages ----------

    private String homePage(Map<String, String> q) {
        return page("Bank", message(q)
                + "<h1>Open an account</h1>"
                + "<form id=\"open-form\" method=\"post\" action=\"/open\">"
                + "<label>Owner <input id=\"owner\" name=\"owner\" required></label> "
                + "<label>Type <select id=\"type\" name=\"type\">"
                + "<option value=\"CURRENT\">Current</option><option value=\"SAVINGS\">Savings</option></select></label> "
                + "<button id=\"open-btn\" type=\"submit\">Open</button></form>"
                + "<p><a id=\"accounts-link\" href=\"/accounts\">All accounts</a></p>");
    }

    private String accountsPage() {
        StringBuilder rows = new StringBuilder();
        for (Account a : service.all()) {
            rows.append("<tr><td><a href=\"/account?id=").append(enc(a.getId())).append("\">")
                    .append(esc(a.getId())).append("</a></td><td>").append(esc(a.getOwner()))
                    .append("</td><td>").append(a.getType()).append("</td><td class=\"balance\">")
                    .append(a.getBalance().toPlainString()).append("</td></tr>");
        }
        return page("Accounts", "<h1>Accounts</h1><table id=\"accounts\"><tr><th>ID</th><th>Owner</th>"
                + "<th>Type</th><th>Balance</th></tr>" + rows + "</table><p><a href=\"/\">Home</a></p>");
    }

    private String accountPage(Map<String, String> q) {
        Account a = service.get(q.getOrDefault("id", ""));
        String id = esc(a.getId());
        StringBuilder history = new StringBuilder();
        for (Transaction t : service.statement(a.getId())) {
            history.append("<li>").append(t.type()).append(" ").append(t.amount().toPlainString()).append("</li>");
        }
        return page("Account " + a.getId(), message(q)
                + "<h1 id=\"owner-name\">" + esc(a.getOwner()) + "</h1>"
                + "<p>Account: <span id=\"account-id\">" + id + "</span> &middot; Type: <span id=\"account-type\">"
                + a.getType() + "</span> &middot; Status: <span id=\"status\">" + (a.isBlocked() ? "BLOCKED" : "ACTIVE") + "</span></p>"
                + "<p class=\"big\">Balance: <span id=\"balance\">" + a.getBalance().toPlainString() + "</span> KZT</p>"
                + actionForm("deposit", id, "Deposit", "")
                + actionForm("withdraw", id, "Withdraw", "")
                + actionForm("transfer", id, "Transfer",
                "<input id=\"transfer-to\" name=\"to\" placeholder=\"to account\" required> ")
                + "<h2>History</h2><ul id=\"history\">" + history + "</ul>"
                + "<p><a href=\"/\">Home</a> &middot; <a href=\"/accounts\">All accounts</a></p>");
    }

    private static String actionForm(String action, String id, String label, String extra) {
        return "<form id=\"" + action + "-form\" method=\"post\" action=\"/account/" + action + "?id=" + id + "\">"
                + "<input type=\"hidden\" name=\"id\" value=\"" + id + "\">" + extra
                + "<input id=\"" + action + "-amount\" name=\"amount\" placeholder=\"amount\"> "
                + "<button id=\"" + action + "-btn\" type=\"submit\">" + label + "</button></form>";
    }

    private static String message(Map<String, String> q) {
        if (q.containsKey("err")) {
            return "<p id=\"message\" class=\"error\">" + esc(q.get("err")) + "</p>";
        }
        if (q.containsKey("ok")) {
            return "<p id=\"message\" class=\"success\">" + esc(q.get("ok")) + "</p>";
        }
        return "";
    }

    private static String page(String title, String body) {
        return "<!DOCTYPE html><html lang=\"en\"><head><meta charset=\"UTF-8\"><title>" + esc(title) + "</title>"
                + "<style>body{font-family:sans-serif;max-width:720px;margin:2em auto}form{margin:.6em 0}"
                + ".error{color:#b00020}.success{color:#1b5e20}.big{font-size:1.4em}"
                + "table{border-collapse:collapse}td,th{border:1px solid #ccc;padding:4px 8px}</style>"
                + "</head><body>" + body + "</body></html>";
    }

    // ---------- HTTP helpers ----------

    private static String toJson(Account a) {
        return "{\"id\":\"" + jsonEsc(a.getId()) + "\",\"owner\":\"" + jsonEsc(a.getOwner()) + "\",\"type\":\""
                + a.getType() + "\",\"balance\":\"" + a.getBalance().toPlainString() + "\",\"blocked\":" + a.isBlocked() + "}";
    }

    private static Map<String, String> form(HttpExchange ex) throws IOException {
        return parse(new String(ex.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
    }

    private static Map<String, String> parse(String raw) {
        Map<String, String> map = new HashMap<>();
        if (raw == null || raw.isEmpty()) {
            return map;
        }
        for (String pair : raw.split("&")) {
            int i = pair.indexOf('=');
            String k = i < 0 ? pair : pair.substring(0, i);
            String v = i < 0 ? "" : pair.substring(i + 1);
            map.put(URLDecoder.decode(k, StandardCharsets.UTF_8), URLDecoder.decode(v, StandardCharsets.UTF_8));
        }
        return map;
    }

    private static void html(HttpExchange ex, int status, String body) throws IOException {
        send(ex, status, "text/html; charset=utf-8", body);
    }

    private static void json(HttpExchange ex, int status, String body) throws IOException {
        send(ex, status, "application/json; charset=utf-8", body);
    }

    private static void redirect(HttpExchange ex, String location) throws IOException {
        ex.getResponseHeaders().set("Location", location);
        ex.sendResponseHeaders(303, -1);
        ex.close();
    }

    private static void send(HttpExchange ex, int status, String type, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().set("Content-Type", type);
        ex.sendResponseHeaders(status, bytes.length);
        try (OutputStream os = ex.getResponseBody()) {
            os.write(bytes);
        }
    }

    private static String enc(String s) {
        return URLEncoder.encode(s == null ? "" : s, StandardCharsets.UTF_8);
    }

    static String esc(String s) {
        if (s == null) {
            return "";
        }
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
    }

    private static String jsonEsc(String s) {
        return s == null ? "" : s.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}
