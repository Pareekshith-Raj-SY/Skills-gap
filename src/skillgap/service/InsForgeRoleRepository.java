package skillgap.service;

import skillgap.model.InsForgeException;
import skillgap.model.Priority;
import skillgap.model.Role;
import skillgap.model.Skill;
import skillgap.model.UserSession;
import skillgap.util.Html;
import skillgap.util.Json;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Polymorphic RoleRepository backed by InsForge PostgreSQL REST API, with automatic fallback.
 */
public class InsForgeRoleRepository implements RoleRepository {
    private final InsForgeClient client;
    private final RoleRepository fallback;

    public InsForgeRoleRepository(InsForgeClient client, RoleRepository fallback) {
        this.client = client;
        this.fallback = fallback;
    }

    @Override
    public List<Role> findAll(UserSession session) {
        try {
            String token = session != null && session.isAuthenticated() ? session.getAccessToken() : null;
            Object rawRoles = client.get(
                    "/api/database/records/target_roles?select=id,slug,title,category,level,description,avg_salary_range,is_system,user_id"
                            + "&order=is_system.desc,title.asc&limit=50",
                    token
            );
            Object rawSkills = client.get(
                    "/api/database/records/role_skills?select=id,role_id,skill_name,category,required_level,priority,resource_title,resource_url,est_hours"
                            + "&order=required_level.desc&limit=400",
                    token
            );

            Map<String, List<Skill>> skillsByRole = new LinkedHashMap<>();
            for (Object item : Json.asArray(rawSkills)) {
                Map<String, Object> s = Json.asObject(item);
                String roleId = Json.str(s, "role_id");
                Skill skill = new Skill(
                        Json.str(s, "id"),
                        Json.str(s, "skill_name"),
                        Json.str(s, "category"),
                        Json.num(s, "required_level", 3),
                        Priority.parse(Json.str(s, "priority")),
                        Json.str(s, "resource_title"),
                        Json.str(s, "resource_url"),
                        Json.num(s, "est_hours", 10)
                );
                skillsByRole.computeIfAbsent(roleId, k -> new ArrayList<>()).add(skill);
            }

            List<Role> roles = new ArrayList<>();
            for (Object item : Json.asArray(rawRoles)) {
                Map<String, Object> r = Json.asObject(item);
                String id = Json.str(r, "id");
                roles.add(new Role(
                        id,
                        Json.str(r, "slug"),
                        Json.str(r, "title"),
                        Json.str(r, "category"),
                        Json.str(r, "level"),
                        Json.str(r, "avg_salary_range"),
                        Json.str(r, "description"),
                        Json.bool(r, "is_system", true),
                        skillsByRole.getOrDefault(id, List.of())
                ));
            }
            return roles.isEmpty() ? fallback.findAll(session) : List.copyOf(roles);
        } catch (RuntimeException e) {
            return fallback.findAll(session);
        }
    }

    @Override
    public Optional<Role> findById(UserSession session, String id) {
        if (id == null || id.isBlank()) return Optional.empty();
        return findAll(session).stream().filter(r -> r.getId().equals(id)).findFirst();
    }

    @Override
    public Role createCustomRole(UserSession session, String title, String category,
                                 String description, List<Skill> skills) {
        if (session == null || !session.isAuthenticated()) {
            return fallback.createCustomRole(session, title, category, description, skills);
        }

        String slug = title.toLowerCase().replaceAll("[^a-z0-9]+", "-")
                + "-" + Long.toString(System.currentTimeMillis(), 36);

        Map<String, Object> rolePayload = new LinkedHashMap<>();
        rolePayload.put("slug", slug);
        rolePayload.put("title", title);
        rolePayload.put("category", category);
        rolePayload.put("level", "Custom");
        rolePayload.put("description", description);
        rolePayload.put("is_system", false);
        rolePayload.put("user_id", session.getUserId());

        Object createdRaw = client.post(
                "/api/database/records/target_roles?select=id",
                List.of(rolePayload),
                session.getAccessToken(),
                true
        );
        List<Object> createdList = Json.asArray(createdRaw);
        if (createdList.isEmpty()) {
            throw new InsForgeException("InsForge did not return the created role ID.");
        }
        String roleId = Json.str(Json.asObject(createdList.get(0)), "id");

        List<Map<String, Object>> skillPayloads = new ArrayList<>();
        for (Skill s : skills) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("role_id", roleId);
            row.put("skill_name", s.getName());
            row.put("category", s.getCategory());
            row.put("required_level", s.getRequiredLevel());
            row.put("priority", s.getPriority().dbValue());
            row.put("resource_title", s.getResourceTitle());
            row.put("resource_url", Html.safeUrl(s.getResourceUrl()).isEmpty() ? "https://roadmap.sh" : s.getResourceUrl());
            row.put("est_hours", s.getEstimatedHours());
            skillPayloads.add(row);
        }
        client.post("/api/database/records/role_skills", skillPayloads, session.getAccessToken(), false);

        return new Role(roleId, slug, title, category, "Custom", "Custom Role", description, false, skills);
    }
}
