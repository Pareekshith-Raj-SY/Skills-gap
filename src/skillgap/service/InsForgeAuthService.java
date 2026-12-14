package skillgap.service;

import skillgap.model.InsForgeException;
import skillgap.model.UserSession;
import skillgap.util.Json;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * InsForge Auth REST implementation using ?client_type=mobile to receive access tokens server-side.
 */
public class InsForgeAuthService implements AuthService {
    private final InsForgeClient client;

    public InsForgeAuthService(InsForgeClient client) {
        this.client = client;
    }

    @Override
    public void signIn(UserSession session, String email, String password) {
        Map<String, Object> body = Map.of("email", email, "password", password);
        Object raw = client.post("/api/auth/sessions?client_type=mobile", body, null, false);
        applyAuthPayload(session, Json.asObject(raw));
    }

    @Override
    public boolean signUp(UserSession session, String name, String email, String password) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("email", email);
        body.put("password", password);
        body.put("name", name);
        Object raw = client.post("/api/auth/users?client_type=mobile", body, null, false);
        Map<String, Object> res = Json.asObject(raw);
        if (Json.bool(res, "requireEmailVerification", false)) {
            session.setPendingVerifyEmail(email);
            return true;
        }
        applyAuthPayload(session, res);
        return false;
    }

    @Override
    public void verifyEmail(UserSession session, String email, String otp) {
        Object raw = client.post(
                "/api/auth/email/verify?client_type=mobile",
                Map.of("email", email, "otp", otp),
                null,
                false
        );
        applyAuthPayload(session, Json.asObject(raw));
    }

    @Override
    public void resendVerification(String email) {
        client.post("/api/auth/email/send-verification", Map.of("email", email), null, false);
    }

    @Override
    public void signOut(UserSession session) {
        if (session.isAuthenticated()) {
            try {
                client.post("/api/auth/logout", Map.of(), session.getAccessToken(), false);
            } catch (RuntimeException ignored) {}
        }
        session.signOut();
    }

    private void applyAuthPayload(UserSession session, Map<String, Object> payload) {
        String token = Json.str(payload, "accessToken");
        Map<String, Object> user = Json.asObject(payload.get("user"));
        String userId = Json.str(user, "id");
        String email = Json.str(user, "email");
        Map<String, Object> profile = Json.asObject(user.get("profile"));
        String name = Json.str(profile, "name");
        if (userId.isEmpty() || token.isEmpty()) {
            throw new InsForgeException("Authentication succeeded without a valid session token.");
        }
        session.authenticate(userId, email, name, token);
    }
}
