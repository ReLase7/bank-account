package kz.lab.bank;

import kz.lab.bank.web.BankWebApp;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Clock;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;

/** Integration test over HTTP: web layer + service + repository. */
@Tag("regression")
class BankWebApiIT {
    private static BankWebApp app;
    private static String base;
    private static final HttpClient http = HttpClient.newHttpClient();

    @BeforeAll
    static void start() throws Exception {
        app = new BankWebApp(new AccountService(new InMemoryAccountRepository(), Clock.systemUTC()));
        app.start(0);
        base = "http://localhost:" + app.port();
    }

    @AfterAll
    static void stop() {
        app.stop();
    }

    private static HttpResponse<String> post(String path, String form) throws Exception {
        return http.send(HttpRequest.newBuilder(URI.create(base + path))
                .header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString(form)).build(), HttpResponse.BodyHandlers.ofString());
    }

    private static HttpResponse<String> get(String path) throws Exception {
        return http.send(HttpRequest.newBuilder(URI.create(base + path)).GET().build(),
                HttpResponse.BodyHandlers.ofString());
    }

    private static String field(String json, String name) {
        Matcher m = Pattern.compile("\"" + name + "\":\"([^\"]*)\"").matcher(json);
        assertThat(m.find()).as("field %s in %s", name, json).isTrue();
        return m.group(1);
    }

    @Test
    void createDepositAndTransferThroughApi() throws Exception {
        HttpResponse<String> created = post("/api/accounts", "owner=Asel&type=CURRENT");
        assertThat(created.statusCode()).isEqualTo(201);
        String a = field(created.body(), "id");
        String b = field(post("/api/accounts", "owner=Marat&type=CURRENT").body(), "id");

        assertThat(field(post("/api/deposit", "id=" + a + "&amount=30000").body(), "balance")).isEqualTo("30000.00");
        HttpResponse<String> transfer = post("/api/transfer", "id=" + a + "&to=" + b + "&amount=20000");
        assertThat(transfer.statusCode()).isEqualTo(200);
        assertThat(field(transfer.body(), "balance")).isEqualTo("9900.00");
        assertThat(field(get("/api/accounts/" + b).body(), "balance")).isEqualTo("20000.00");
    }

    @Test
    void businessErrorReturns400() throws Exception {
        String a = field(post("/api/accounts", "owner=Asel&type=CURRENT").body(), "id");
        HttpResponse<String> r = post("/api/withdraw", "id=" + a + "&amount=1");
        assertThat(r.statusCode()).isEqualTo(400);
        assertThat(r.body()).contains("Insufficient funds");
    }

    @Test
    void unknownPageReturns404() throws Exception {
        assertThat(get("/missing").statusCode()).isEqualTo(404);
    }

    @Test
    void homePageIsServed() throws Exception {
        HttpResponse<String> r = get("/");
        assertThat(r.statusCode()).isEqualTo(200);
        assertThat(r.body()).contains("Open an account");
    }
}
