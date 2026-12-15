package skillgap.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Encapsulates an HTTP user session, including InsForge auth state and per-role drafts.
 */
public class UserSession {
    /** Immutable summary record for a saved cloud assessment shown in the modal. */
    public record SavedSummary(String assessmentId, String roleId, int readinessScore, String notes) {}

    private final String sessionId;
    private String userId;
    private String email;
    private String displayName;
    private String accessToken;
    private String pendingVerifyEmail = "";
    private String oauthCodeVerifier = "";
    private String selectedCategory = "All";
    private String selectedRoleId;
    private String roadmapFilter = "all";
    private final Map<String, StudentAssessment> draftsByRole = new LinkedHashMap<>();
    private final List<SavedSummary> savedSummaries = new ArrayList<>();

    public UserSession(String sessionId) {
        this.sessionId = sessionId;
    }

    public String getSessionId() {
        return sessionId;
    }

    public boolean isAuthenticated() {
        return userId != null && !userId.isBlank() && accessToken != null && !accessToken.isBlank();
    }

    public void authenticate(String userId, String email, String displayName, String accessToken) {
        this.userId = userId;
        this.email = email;
        this.displayName = (displayName == null || displayName.isBlank()) ? email : displayName;
        this.accessToken = accessToken;
        this.pendingVerifyEmail = "";
    }

    public void signOut() {
        this.userId = null;
        this.email = null;
        this.displayName = null;
        this.accessToken = null;
        this.savedSummaries.clear();
        for (StudentAssessment draft : draftsByRole.values()) {
            draft.setCloudAssessmentId(null);
        }
    }

    public String getUserId() {
        return userId;
    }

    public String getEmail() {
        return email;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getAccessToken() {
        return accessToken;
    }

    public String getPendingVerifyEmail() {
        return pendingVerifyEmail;
    }

    public void setPendingVerifyEmail(String pendingVerifyEmail) {
        this.pendingVerifyEmail = pendingVerifyEmail == null ? "" : pendingVerifyEmail.trim();
    }

    public String getOauthCodeVerifier() {
        return oauthCodeVerifier;
    }

    public void setOauthCodeVerifier(String oauthCodeVerifier) {
        this.oauthCodeVerifier = oauthCodeVerifier == null ? "" : oauthCodeVerifier;
    }

    public String getSelectedCategory() {
        return selectedCategory;
    }

    public void setSelectedCategory(String selectedCategory) {
        this.selectedCategory = (selectedCategory == null || selectedCategory.isBlank()) ? "All" : selectedCategory;
    }

    public String getSelectedRoleId() {
        return selectedRoleId;
    }

    public void setSelectedRoleId(String selectedRoleId) {
        this.selectedRoleId = selectedRoleId;
    }

    public String getRoadmapFilter() {
        return roadmapFilter;
    }

    public void setRoadmapFilter(String roadmapFilter) {
        this.roadmapFilter = (roadmapFilter == null || roadmapFilter.isBlank()) ? "all" : roadmapFilter;
    }

    public StudentAssessment assessmentForRole(String roleId) {
        return draftsByRole.computeIfAbsent(roleId, id -> new StudentAssessment(null, id));
    }

    public void putAssessment(String roleId, StudentAssessment assessment) {
        if (roleId != null && assessment != null) {
            draftsByRole.put(roleId, assessment);
        }
    }

    public List<SavedSummary> getSavedSummaries() {
        return Collections.unmodifiableList(savedSummaries);
    }

    public void replaceSavedSummaries(List<SavedSummary> items) {
        savedSummaries.clear();
        if (items != null) {
            savedSummaries.addAll(items);
        }
    }
}
