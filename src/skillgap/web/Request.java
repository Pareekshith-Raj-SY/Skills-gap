package skillgap.web;

import com.sun.net.httpserver.HttpExchange;

import java.io.IOException;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Encapsulates an incoming HTTP request's path, query parameters, form body, and cookies.
 */
public class Request {
    private final String method;
    private final String path;
    private final Map<String, String> params = new LinkedHashMap<>();
    private final Map<String, String> cookies = new LinkedHashMap<>();

    public Request(HttpExchange ex) throws IOException {
        this.method = ex.getRequestMethod();
        this.path = ex.getRequestURI().getPath();
        parsePairs(ex.getRequestURI().getRawQuery(), params);
        if (isPost()) {
            String body = new String(ex.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            parsePairs(body, params);
        }
        List<String> cookieHeaders = ex.getRequestHeaders().get("Cookie");
        if (cookieHeaders != null) {
            for (String header : cookieHeaders) {
                for (String part : header.split(";")) {
                    int eq = part.indexOf('=');
                    if (eq > 0) {
                        cookies.put(part.substring(0, eq).trim(), part.substring(eq + 1).trim());
                    }
                }
            }
        }
    }

    public String method() {
        return method;
    }

    public String path() {
        return path;
    }

    public boolean isPost() {
        return "POST".equalsIgnoreCase(method);
    }

    public String param(String name) {
        return params.getOrDefault(name, "");
    }

    public int intParam(String name, int fallback) {
        try {
            return Integer.parseInt(param(name).trim());
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    public List<String> indexedParams(String prefix) {
        return params.entrySet().stream()
                .filter(e -> e.getKey().startsWith(prefix))
                .map(Map.Entry::getValue)
                .toList();
    }

    public String cookie(String name) {
        return cookies.getOrDefault(name, "");
    }

    private static void parsePairs(String raw, Map<String, String> target) {
        if (raw == null || raw.isBlank()) return;
        for (String pair : raw.split("&")) {
            int eq = pair.indexOf('=');
            String k = decode(eq < 0 ? pair : pair.substring(0, eq));
            String v = eq < 0 ? "" : decode(pair.substring(eq + 1));
            if (!k.isEmpty()) {
                target.put(k, v);
            }
        }
    }

    private static String decode(String s) {
        return URLDecoder.decode(s, StandardCharsets.UTF_8);
    }
}
