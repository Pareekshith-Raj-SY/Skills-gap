package skillgap.model;

import java.io.Serializable;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Abstraction: shared base entity providing identity, timestamp, and display contract
 * for domain objects (Role, RoadmapTask, StudentAssessment).
 */
public abstract class BaseEntity implements Serializable {
    private static final long serialVersionUID = 1L;

    private final String id;
    private final Instant createdAt;

    protected BaseEntity(String id) {
        this(id, Instant.now());
    }

    protected BaseEntity(String id, Instant createdAt) {
        this.id = (id == null || id.isBlank()) ? UUID.randomUUID().toString() : id.trim();
        this.createdAt = createdAt == null ? Instant.now() : createdAt;
    }

    public String getId() {
        return id;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    /** Polymorphic summary implemented by each concrete entity subclass. */
    public abstract String displayLabel();

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof BaseEntity other)) return false;
        return Objects.equals(id, other.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}
