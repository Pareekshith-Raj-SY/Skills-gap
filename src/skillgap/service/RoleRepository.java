package skillgap.service;

import skillgap.model.Role;
import skillgap.model.Skill;
import skillgap.model.UserSession;

import java.util.List;
import java.util.Optional;

/**
 * Repository interface abstracting where career roles and benchmark skills are loaded/saved.
 */
public interface RoleRepository {
    List<Role> findAll(UserSession session);

    Optional<Role> findById(UserSession session, String id);

    Role createCustomRole(UserSession session, String title, String category, String description, List<Skill> skills);
}
