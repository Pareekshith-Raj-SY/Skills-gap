package skillgap.web;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import skillgap.model.UserSession;
import skillgap.util.Html;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Abstract HTTP controller (Abstraction + Template Method) managing session cookies,
 * exception boundaries, and response helpers for concrete route controllers.
 */
public abstract class BaseController implements HttpHandler {
    private static final String SESSION_COOKIE = "skillgap_sid";
    private final Map<String, UserSession> sessions = new ConcurrentHashMap<>();

    @Override
    public final void handle(HttpExchange ex) throws IOException {
        try {
            Request req = new Request(ex);
            UserSession session = resolveSession(ex, req);
            synchronized (session) {
                handleRequest(ex, req, session);
            }
        } catch (Exception e) {
            e.printStackTrace();
            sendText(ex, 500, "text/plain; charset=utf-8", "Internal error: " + e.getMessage());
        } finally {
            ex.close();
        }
    }

    /** Implemented by concrete controllers to route HTTP requests. */
    protected abstract void handleRequest(HttpExchange ex, Request req, UserSession session) throws IOException;

    private UserSession resolveSession(HttpExchange ex, Request req) {
        String sid = req.cookie(SESSION_COOKIE);
        if (sid.isBlank() || !sessions.containsKey(sid)) {
            sid = UUID.randomUUID().toString();
            sessions.put(sid, new UserSession(sid));
            ex.getResponseHeaders().add(
                    "Set-Cookie",
                    SESSION_COOKIE + "=" + sid + "; Path=/; HttpOnly; SameSite=Lax"
            );
        }
        return sessions.get(sid);
    }

    protected void sendText(HttpExchange ex, int status, String contentType, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().set("Content-Type", contentType);
        ex.sendResponseHeaders(status, bytes.length);
        ex.getResponseBody().write(bytes);
    }

    protected void redirectWithFlash(HttpExchange ex, String path, String message, String type) throws IOException {
        String sep = path.contains("?") ? "&" : "?";
        String target = path + sep + "msg=" + Html.urlEncode(message) + "&msgType=" + Html.urlEncode(type);
        ex.getResponseHeaders().set("Location", target);
        ex.sendResponseHeaders(303, -1);
    }

    protected void redirect(HttpExchange ex, String target) throws IOException {
        ex.getResponseHeaders().set("Location", target);
        ex.sendResponseHeaders(303, -1);
    }
}
