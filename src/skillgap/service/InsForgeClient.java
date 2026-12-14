package skillgap.service;

import skillgap.model.InsForgeException;
import skillgap.util.Json;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Map;

/**
 * Encapsulates HTTP communication with the InsForge REST API via JDK HttpClient.
 */
public class InsForgeClient {
    public static final String DEFAULT_BASE_URL = "https://sz2ur75g.us-east.insforge.app";
    public static final String DEFAULT_ANON_KEY =
            "anon_95d604af9d8e03db7bfd680ddaf5d390cc3bf3b306d65812e51cc6fc85256164";

    private final String baseUrl;
    private final String anonKey;
    private final HttpClient http;

    public InsForgeClient() {
        this(
                envOr("INSFORGE_URL", DEFAULT_BASE_URL),
                envOr("INSFORGE_ANON_KEY", DEFAULT_ANON_KEY)
        );
    }

    public InsForgeClient(String baseUrl, String anonKey) {
        this.baseUrl = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
        this.anonKey = anonKey;
        this.http = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(8))
                .build();
    }

    public Object get(String pathAndQuery, String bearerToken) {
        return send("GET", pathAndQuery, null, bearerToken, false);
    }

    public Object post(String pathAndQuery, Object body, String bearerToken, boolean returnRepresentation) {
        return send("POST", pathAndQuery, body, bearerToken, returnRepresentation);
    }

    public Object patch(String pathAndQuery, Object body, String bearerToken, boolean returnRepresentation) {
        return send("PATCH", pathAndQuery, body, bearerToken, returnRepresentation);
    }

    public void delete(String pathAndQuery, String bearerToken) {
        send("DELETE", pathAndQuery, null, bearerToken, false);
    }

    private Object send(String method, String pathAndQuery, Object body,
                        String bearerToken, boolean returnRepresentation) {
        String token = (bearerToken == null || bearerToken.isBlank()) ? anonKey : bearerToken;
        HttpRequest.Builder builder = HttpRequest.newBuilder()
                .uri(URI.create(baseUrl + pathAndQuery))
                .timeout(Duration.ofSeconds(12))
                .header("apikey", anonKey)
                .header("Authorization", "Bearer " + token)
                .header("Accept", "application/json");

        if (returnRepresentation) {
            builder.header("Prefer", "return=representation");
        }

        if (body != null) {
            builder.header("Content-Type", "application/json");
            builder.method(method, HttpRequest.BodyPublishers.ofString(Json.stringify(body)));
        } else {
            builder.method(method, HttpRequest.BodyPublishers.noBody());
        }

        try {
            HttpResponse<String> res = http.send(builder.build(), HttpResponse.BodyHandlers.ofString());
            if (res.statusCode() < 200 || res.statusCode() >= 300) {
                throw new InsForgeException(extractError(res.body(), res.statusCode()), res.statusCode());
            }
            String respBody = res.body();
            return (respBody == null || respBody.isBlank()) ? null : Json.parse(respBody);
        } catch (InsForgeException e) {
            throw e;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new InsForgeException("InsForge request interrupted", e);
        } catch (IOException e) {
            throw new InsForgeException("InsForge connection error: " + e.getMessage(), e);
        }
    }

    private String extractError(String body, int status) {
        if (body != null && !body.isBlank()) {
            try {
                Map<String, Object> obj = Json.asObject(Json.parse(body));
                String msg = Json.str(obj, "message");
                if (msg.isEmpty()) msg = Json.str(obj, "error");
                if (!msg.isEmpty()) return msg;
            } catch (RuntimeException ignored) {}
        }
        return "InsForge HTTP " + status;
    }

    private static String envOr(String name, String fallback) {
        String v = System.getenv(name);
        return (v == null || v.isBlank()) ? fallback : v.trim();
    }
}
