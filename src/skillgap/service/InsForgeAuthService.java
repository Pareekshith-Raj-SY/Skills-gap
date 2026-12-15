package skillgap.service;

import skillgap.model.InsForgeException;
import skillgap.model.UserSession;
import skillgap.util.Html;
import skillgap.util.Json;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;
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
    public String startGoogleOAuth(UserSession session, String redirectUri) {
        byte[] bytes = new byte[32];
        new SecureRandom().nextBytes(bytes);
        String verifier = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        String challenge = sha256Base64Url(verifier);
        session.setOauthCodeVerifier(verifier);

        String path = "/api/auth/oauth/google?redirect_uri=" + Html.urlEncode(redirectUri)
                + "&code_challenge=" + Html.urlEncode(challenge);
        Map<String, Object> res = Json.asObject(client.get(path, null));
        String authUrl = Json.str(res, "authUrl");
        if (authUrl.isEmpty()) {
            throw new InsForgeException("InsForge did not return a Google OAuth URL.");
        }
        return authUrl;
    }

    @Override
    public void completeOAuth(UserSession session, String code) {
        String verifier = session.getOauthCodeVerifier();
        if (verifier == null || verifier.isBlank()) {
            throw new InsForgeException("OAuth session expired. Please try signing in with Google again.", 400);
        }
        session.setOauthCodeVerifier("");
        Object raw = client.post(
                "/api/auth/oauth/exchange?client_type=mobile",
                Map.of("code", code, "code_verifier", verifier),
                null,
                false
        );
        applyAuthPayload(session, Json.asObject(raw));
    }

    private static String sha256Base64Url(String input) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(input.getBytes(StandardCharsets.US_ASCII));
            return Base64.getUrlEncoder().withoutPadding().encodeToString(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 unavailable", e);
        }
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
