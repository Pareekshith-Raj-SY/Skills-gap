package skillgap.model;

/**
 * Custom domain exception representing InsForge REST API or authentication errors.
 */
public class InsForgeException extends RuntimeException {
    private final int statusCode;

    public InsForgeException(String message) {
        this(message, 500);
    }

    public InsForgeException(String message, int statusCode) {
        super(message);
        this.statusCode = statusCode;
    }

    public InsForgeException(String message, Throwable cause) {
        super(message, cause);
        this.statusCode = 500;
    }

    public int getStatusCode() {
        return statusCode;
    }
}
