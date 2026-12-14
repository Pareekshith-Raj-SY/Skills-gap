package skillgap.service;

import skillgap.model.UserSession;

/**
 * Authentication contract for signing in, registering, and verifying student accounts.
 */
public interface AuthService {
    void signIn(UserSession session, String email, String password);

    boolean signUp(UserSession session, String name, String email, String password);

    void verifyEmail(UserSession session, String email, String otp);

    void resendVerification(String email);

    void signOut(UserSession session);
}
