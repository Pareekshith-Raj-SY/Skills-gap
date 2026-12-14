package skillgap.service;

import skillgap.model.Priority;
import skillgap.model.RoadmapTask;
import skillgap.model.Role;
import skillgap.model.Skill;
import skillgap.model.StudentAssessment;
import skillgap.model.TaskStatus;
import skillgap.model.UserSession;
import skillgap.util.Html;
import skillgap.util.Json;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Cloud AssessmentStore implementation syncing ratings, notes, and roadmap tasks to InsForge.
 */
public class InsForgeAssessmentStore implements AssessmentStore {
    private final InsForgeClient client;

    public InsForgeAssessmentStore(InsForgeClient client) {
        this.client = client;
    }

    @Override
    public Optional<StudentAssessment> loadForRole(UserSession session, String roleId) {
        if (session == null || !session.isAuthenticated() || roleId == null || roleId.isBlank()) {
            return Optional.empty();
        }
        String token = session.getAccessToken();
        Object raw = client.get(
                "/api/database/records/student_assessments?select=id,role_id,readiness_score,notes,student_name"
                        + "&user_id=eq." + Html.urlEncode(session.getUserId())
                        + "&role_id=eq." + Html.urlEncode(roleId)
                        + "&limit=1",
                token
        );
        List<Object> rows = Json.asArray(raw);
        if (rows.isEmpty()) return Optional.empty();

        Map<String, Object> header = Json.asObject(rows.get(0));
        String assessmentId = Json.str(header, "id");
        StudentAssessment assessment = new StudentAssessment(assessmentId, roleId);
        assessment.setCloudAssessmentId(assessmentId);
        assessment.setNotes(Json.str(header, "notes"));
        assessment.setStudentName(Json.str(header, "student_name"));
        assessment.setReadinessScore(Json.num(header, "readiness_score", 0));

        Object rawRatings = client.get(
                "/api/database/records/student_skill_ratings?select=skill_name,current_level"
                        + "&assessment_id=eq." + Html.urlEncode(assessmentId) + "&limit=100",
                token
        );
        for (Object item : Json.asArray(rawRatings)) {
            Map<String, Object> r = Json.asObject(item);
            assessment.rate(Json.str(r, "skill_name"), Json.num(r, "current_level", 0));
        }

        Object rawTasks = client.get(
                "/api/database/records/roadmap_tasks?select=id,skill_name,title,resource_url,est_hours,priority,status"
                        + "&assessment_id=eq." + Html.urlEncode(assessmentId) + "&order=created_at.asc&limit=200",
                token
        );
        List<RoadmapTask> loadedTasks = new ArrayList<>();
        for (Object item : Json.asArray(rawTasks)) {
            Map<String, Object> t = Json.asObject(item);
            loadedTasks.add(new RoadmapTask(
                    Json.str(t, "id"),
                    Json.str(t, "skill_name"),
                    Json.str(t, "title"),
                    Json.str(t, "resource_url"),
                    Json.num(t, "est_hours", 4),
                    Priority.parse(Json.str(t, "priority")),
                    TaskStatus.parse(Json.str(t, "status"))
            ));
        }
        assessment.replaceTasks(loadedTasks);
        return Optional.of(assessment);
    }

    @Override
    public void save(UserSession session, Role role, StudentAssessment assessment, GapAnalysis analysis) {
        if (session == null || !session.isAuthenticated()) return;
        String token = session.getAccessToken();
        String assessmentId = assessment.getCloudAssessmentId();

        if (assessmentId == null || assessmentId.isBlank()) {
            Object existingRaw = client.get(
                    "/api/database/records/student_assessments?select=id"
                            + "&user_id=eq." + Html.urlEncode(session.getUserId())
                            + "&role_id=eq." + Html.urlEncode(role.getId()) + "&limit=1",
                    token
            );
            List<Object> found = Json.asArray(existingRaw);
            if (!found.isEmpty()) {
                assessmentId = Json.str(Json.asObject(found.get(0)), "id");
            }
        }

        Map<String, Object> headerBody = new LinkedHashMap<>();
        headerBody.put("readiness_score", analysis.readinessScore());
        headerBody.put("notes", assessment.getNotes().isBlank() ? null : assessment.getNotes());
        headerBody.put("student_name", session.getDisplayName());

        if (assessmentId != null && !assessmentId.isBlank()) {
            client.patch(
                    "/api/database/records/student_assessments?id=eq." + Html.urlEncode(assessmentId),
                    headerBody,
                    token,
                    false
            );
        } else {
            headerBody.put("user_id", session.getUserId());
            headerBody.put("role_id", role.getId());
            Object inserted = client.post(
                    "/api/database/records/student_assessments?select=id",
                    List.of(headerBody),
                    token,
                    true
            );
            List<Object> rows = Json.asArray(inserted);
            if (!rows.isEmpty()) {
                assessmentId = Json.str(Json.asObject(rows.get(0)), "id");
            }
        }

        assessment.setCloudAssessmentId(assessmentId);
        assessment.setReadinessScore(analysis.readinessScore());
        if (assessmentId == null || assessmentId.isBlank()) return;

        client.delete("/api/database/records/student_skill_ratings?assessment_id=eq." + Html.urlEncode(assessmentId), token);
        if (!role.getSkills().isEmpty()) {
            List<Map<String, Object>> ratingRows = new ArrayList<>();
            for (Skill s : role.getSkills()) {
                Map<String, Object> row = new LinkedHashMap<>();
                row.put("assessment_id", assessmentId);
                row.put("user_id", session.getUserId());
                row.put("skill_name", s.getName());
                row.put("current_level", assessment.ratingOf(s.getName()));
                row.put("target_level", s.getRequiredLevel());
                ratingRows.add(row);
            }
            client.post("/api/database/records/student_skill_ratings", ratingRows, token, false);
        }

        client.delete("/api/database/records/roadmap_tasks?assessment_id=eq." + Html.urlEncode(assessmentId), token);
        if (!assessment.getTasks().isEmpty()) {
            List<Map<String, Object>> taskRows = new ArrayList<>();
            for (RoadmapTask t : assessment.getTasks()) {
                Map<String, Object> row = new LinkedHashMap<>();
                row.put("assessment_id", assessmentId);
                row.put("user_id", session.getUserId());
                row.put("skill_name", t.getSkillName());
                row.put("title", t.getTitle());
                row.put("resource_url", t.getResourceUrl().isBlank() ? null : t.getResourceUrl());
                row.put("est_hours", t.getEstimatedHours());
                row.put("priority", t.getPriority().dbValue());
                row.put("status", t.getStatus().dbValue());
                taskRows.add(row);
            }
            Object savedTasksRaw = client.post(
                    "/api/database/records/roadmap_tasks?select=id,skill_name,title,resource_url,est_hours,priority,status",
                    taskRows,
                    token,
                    true
            );
            List<RoadmapTask> synced = new ArrayList<>();
            for (Object item : Json.asArray(savedTasksRaw)) {
                Map<String, Object> t = Json.asObject(item);
                synced.add(new RoadmapTask(
                        Json.str(t, "id"),
                        Json.str(t, "skill_name"),
                        Json.str(t, "title"),
                        Json.str(t, "resource_url"),
                        Json.num(t, "est_hours", 4),
                        Priority.parse(Json.str(t, "priority")),
                        TaskStatus.parse(Json.str(t, "status"))
                ));
            }
            if (!synced.isEmpty()) {
                assessment.replaceTasks(synced);
            }
        }
    }

    @Override
    public List<UserSession.SavedSummary> listSaved(UserSession session) {
        if (session == null || !session.isAuthenticated()) return List.of();
        Object raw = client.get(
                "/api/database/records/student_assessments?select=id,role_id,readiness_score,notes"
                        + "&user_id=eq." + Html.urlEncode(session.getUserId())
                        + "&order=updated_at.desc&limit=30",
                session.getAccessToken()
        );
        List<UserSession.SavedSummary> list = new ArrayList<>();
        for (Object item : Json.asArray(raw)) {
            Map<String, Object> r = Json.asObject(item);
            list.add(new UserSession.SavedSummary(
                    Json.str(r, "id"),
                    Json.str(r, "role_id"),
                    Json.num(r, "readiness_score", 0),
                    Json.str(r, "notes")
            ));
        }
        return list;
    }

    @Override
    public void deleteSaved(UserSession session, String assessmentId) {
        if (session == null || !session.isAuthenticated() || assessmentId == null || assessmentId.isBlank()) return;
        client.delete("/api/database/records/student_assessments?id=eq." + Html.urlEncode(assessmentId), session.getAccessToken());
    }
}
