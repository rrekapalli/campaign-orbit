package com.campaignorbit;

import com.campaignorbit.identity.Role;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.math.BigDecimal;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Testcontainers(disabledWithoutDocker = true)
class CampaignFlowTest {
    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @DynamicPropertySource
    static void db(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
        registry.add("campaign.admin-email", () -> "admin@example.com");
        registry.add("campaign.admin-password", () -> "password-1");
    }

    @LocalServerPort
    int port;

    @Autowired
    JdbcTemplate jdbc;

    private final HttpClient http = HttpClient.newHttpClient();

    @Test
    void contributorCannotReadAnotherLeadAndWonAmountLandsOnTheDashboard() throws Exception {
        String admin = token("admin@example.com", "password-1");
        String contributorId = createUser(admin, "rep@example.com", "CONTRIBUTOR");
        String otherId = createUser(admin, "other@example.com", "CONTRIBUTOR");
        String campaign = createCampaign(admin, contributorId);
        activate(admin, campaign);
        String lead = createLead(admin, campaign, contributorId);
        HttpResponse<String> hidden = send("GET", "/api/v1/leads/" + lead, token("other@example.com", temporaryPassword(otherId)), null);
        assertEquals(404, hidden.statusCode());
        HttpResponse<String> won = send("PATCH", "/api/v1/leads/" + lead, admin,
                "{\"status\":\"WON\",\"wonAmount\":1500.00}");
        assertEquals(200, won.statusCode(), won.body());
        HttpResponse<String> dash = send("GET", "/api/v1/dashboard", admin, null);
        assertEquals(200, dash.statusCode(), dash.body());
        assertTrue(dash.body().contains("1500"));
        BigDecimal remaining = jdbc.queryForObject(
                "select budget_amount - coalesce((select sum(amount) from expense where campaign_id = ?),0) from campaign where id = ?",
                BigDecimal.class, UUID.fromString(campaign), UUID.fromString(campaign));
        assertEquals(0, new BigDecimal("1000.00").compareTo(remaining));
    }

    private String createUser(String admin, String email, String role) throws Exception {
        HttpResponse<String> response = send("POST", "/api/v1/users", admin,
                "{\"name\":\"Rep\",\"email\":\"" + email + "\",\"role\":\"" + role + "\",\"password\":\"temp-pass-1\"}");
        assertEquals(200, response.statusCode(), response.body());
        return between(response.body(), "\"id\":\"", "\"");
    }

    private String temporaryPassword(String userId) {
        return "temp-pass-1";
    }

    private String createCampaign(String admin, String owner) throws Exception {
        String body = """
                {"code":"HYD-Q1","title":"Hyderabad","startsOn":"2026-01-01","endsOn":"2026-03-31","budgetAmount":1000.00,"ownerUserId":"%s","destinationType":"FORM"}
                """.formatted(owner);
        HttpResponse<String> response = send("POST", "/api/v1/campaigns", admin, body);
        assertEquals(200, response.statusCode(), response.body());
        return between(response.body(), "\"id\":\"", "\"");
    }

    private void activate(String admin, String campaign) throws Exception {
        HttpResponse<String> response = send("POST", "/api/v1/campaigns/" + campaign + "/status", admin, "{\"status\":\"ACTIVE\"}");
        assertEquals(200, response.statusCode(), response.body());
    }

    private String createLead(String admin, String campaign, String owner) throws Exception {
        String body = """
                {"campaignId":"%s","name":"Asha","phone":"999","ownerUserId":"%s"}
                """.formatted(campaign, owner);
        HttpResponse<String> response = send("POST", "/api/v1/leads", admin, body);
        assertEquals(200, response.statusCode(), response.body());
        return between(response.body(), "\"id\":\"", "\"");
    }

    private String token(String email, String password) throws Exception {
        HttpResponse<String> response = send("POST", "/api/v1/auth/login", null,
                "{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}");
        assertEquals(200, response.statusCode(), response.body());
        return between(response.body(), "\"token\":\"", "\"");
    }

    private HttpResponse<String> send(String method, String path, String token, String json) throws Exception {
        HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path));
        if (token != null) builder.header("Authorization", "Bearer " + token);
        if (json != null) {
            builder.header("Content-Type", MediaType.APPLICATION_JSON_VALUE);
            builder.method(method, HttpRequest.BodyPublishers.ofString(json));
        } else if ("POST".equals(method)) {
            builder.POST(HttpRequest.BodyPublishers.noBody());
        } else {
            builder.GET();
        }
        return http.send(builder.build(), HttpResponse.BodyHandlers.ofString());
    }

    private static String between(String body, String start, String end) {
        int from = body.indexOf(start);
        if (from < 0) return "";
        int value = from + start.length();
        int to = body.indexOf(end, value);
        return body.substring(value, to);
    }
}
