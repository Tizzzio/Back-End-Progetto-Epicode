package com.taskforge;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.taskforge.security.JwtService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:taskforge;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "app.jwt.secret=integration-test-secret-key-at-least-32-bytes",
        "app.bootstrap-admin.email=admin@taskforge.test",
        "app.bootstrap-admin.password=strong-test-password-123"
})
@AutoConfigureMockMvc
class TaskForgeApiIntegrationTest {
    @Autowired private MockMvc mvc;
    @Autowired private ObjectMapper mapper;

    @Test
    void authenticatedProjectTaskAndCollaborationFlow() throws Exception {
        assertThrows(IllegalStateException.class, () -> new JwtService("short", 60_000));
        mvc.perform(get("/api/profile")).andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("Authentication required"));
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"invalid@taskforge.test","password":null,"firstName":"Bad","lastName":"Input"}
                                """))
                .andExpect(status().isBadRequest());
        JsonNode registered = body(mvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"email":"member@taskforge.test","password":"member-password-123",
                         "firstName":"Marta","lastName":"Bianchi"}
                        """))
                .andExpect(status().isCreated()).andReturn());
        String memberToken = registered.path("token").asText();
        long memberId = registered.path("user").path("id").asLong();
        assertFalse(registered.path("user").has("passwordHash"));

        mvc.perform(get("/api/profile").header("Authorization", bearer(memberToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("member@taskforge.test"))
                .andExpect(jsonPath("$.passwordHash").doesNotExist());
        mvc.perform(patch("/api/profile/image").header("Authorization", bearer(memberToken))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"url\":\"javascript:alert(1)\"}"))
                .andExpect(status().isBadRequest());
        mvc.perform(patch("/api/profile/image").header("Authorization", bearer(memberToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"url\":\"https://example.com/avatar.png\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.profileImageUrl").value("https://example.com/avatar.png"));
        mvc.perform(post("/api/projects").header("Authorization", bearer(memberToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Unauthorized","deadline":"2027-01-01"}
                                """))
                .andExpect(status().isForbidden());

        JsonNode adminLogin = body(mvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"email":"admin@taskforge.test","password":"strong-test-password-123"}
                        """))
                .andExpect(status().isOk()).andReturn());
        String adminToken = adminLogin.path("token").asText();
        long adminId = adminLogin.path("user").path("id").asLong();

        JsonNode project = body(mvc.perform(post("/api/projects")
                .header("Authorization", bearer(adminToken)).contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"name":"Exam project","description":"Prepare presentation",
                         "deadline":"2027-01-01","city":"Rome"}
                        """))
                .andExpect(status().isCreated()).andReturn());
        long projectId = project.path("id").asLong();

        mvc.perform(put("/api/projects/{id}/members/{userId}", projectId, memberId)
                        .header("Authorization", bearer(adminToken)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.memberCount").value(1));
        mvc.perform(get("/api/projects/{id}", projectId).header("Authorization", bearer(memberToken)))
                .andExpect(status().isOk());

        JsonNode label = body(mvc.perform(post("/api/labels")
                .header("Authorization", bearer(adminToken)).contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"Exam\",\"color\":\"#123ABC\"}"))
                .andExpect(status().isCreated()).andReturn());
        long labelId = label.path("id").asLong();

        JsonNode task = body(mvc.perform(post("/api/tasks")
                .header("Authorization", bearer(adminToken)).contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"title":"Prepare slides","description":"Draft slide deck","priority":"HIGH",
                         "projectId":%d,"assigneeId":%d,"type":"FEATURE",
                         "acceptanceCriteria":"Slides are reviewed","labelIds":[%d]}
                        """.formatted(projectId, memberId, labelId)))
                .andExpect(status().isCreated()).andReturn());
        long taskId = task.path("id").asLong();
        assertEquals(1, task.path("labels").size());

        mvc.perform(post("/api/tasks")
                        .header("Authorization", bearer(adminToken)).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"Fix login issue","priority":"URGENT","projectId":%d,
                                 "assigneeId":%d,"type":"BUG","severity":"HIGH"}
                                """.formatted(projectId, memberId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.type").value("BUG"))
                .andExpect(jsonPath("$.severity").value("HIGH"));

        mvc.perform(put("/api/tasks/{id}", taskId).header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"Prepare reviewed slides","description":"Draft slide deck",
                                 "priority":"HIGH","projectId":%d,"assigneeId":%d,"type":"FEATURE",
                                 "acceptanceCriteria":"Slides are reviewed","labelIds":[%d]}
                                """.formatted(projectId, memberId, labelId)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.title").value("Prepare reviewed slides"));

        mvc.perform(get("/api/projects").header("Authorization", bearer(memberToken)))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].id").value(projectId));
        mvc.perform(get("/api/tasks").header("Authorization", bearer(memberToken))
                        .param("priority", "HIGH"))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].id").value(taskId));
        mvc.perform(patch("/api/tasks/{id}/status", taskId)
                        .header("Authorization", bearer(memberToken)).param("value", "IN_PROGRESS"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("IN_PROGRESS"));
        mvc.perform(patch("/api/tasks/{id}/status", taskId)
                        .header("Authorization", bearer(memberToken)).param("value", "INVALID"))
                .andExpect(status().isBadRequest());
        JsonNode outsider = body(mvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"email":"outsider@taskforge.test","password":"outsider-password-123",
                         "firstName":"Luca","lastName":"Verdi"}
                        """))
                .andExpect(status().isCreated()).andReturn());
        mvc.perform(post("/api/integrations/projects/{id}/weather", projectId)
                        .header("Authorization", bearer(outsider.path("token").asText())))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/tasks/summary").header("Authorization", bearer(memberToken)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.IN_PROGRESS").value(1));
        mvc.perform(post("/api/tasks").header("Authorization", bearer(memberToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"Unauthorized reassignment","priority":"LOW",
                                 "projectId":%d,"assigneeId":%d}
                                """.formatted(projectId, adminId)))
                .andExpect(status().isForbidden());

        mvc.perform(post("/api/tasks/{id}/comments", taskId)
                        .header("Authorization", bearer(memberToken)).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"body\":\"I have started this task.\"}"))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.authorId").value(memberId));
        mvc.perform(get("/api/tasks/{id}/comments", taskId)
                        .header("Authorization", bearer(memberToken)))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].body").value("I have started this task."));

        JsonNode notifications = body(mvc.perform(get("/api/notifications")
                .header("Authorization", bearer(memberToken))).andExpect(status().isOk()).andReturn());
        assertFalse(notifications.isEmpty());
        long notificationId = notifications.get(0).path("id").asLong();
        mvc.perform(patch("/api/notifications/{id}/read", notificationId)
                        .header("Authorization", bearer(memberToken)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.read").value(true));

        mvc.perform(get("/api/users").header("Authorization", bearer(memberToken)))
                .andExpect(status().isForbidden());
        mvc.perform(patch("/api/users/{id}/role", memberId)
                        .header("Authorization", bearer(adminToken)).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"role\":\"MANAGER\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.role").value("MANAGER"));
        mvc.perform(patch("/api/users/{id}/role", adminId)
                        .header("Authorization", bearer(adminToken)).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"role\":\"MEMBER\"}"))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/projects").header("Authorization", bearer(memberToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Manager project","deadline":"2027-02-01"}
                                """))
                .andExpect(status().isCreated());
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"member@taskforge.test","password":"wrong-password"}
                                """))
                .andExpect(status().isUnauthorized());
    }

    private JsonNode body(MvcResult result) throws Exception {
        return mapper.readTree(result.getResponse().getContentAsString());
    }

    private String bearer(String token) {
        return "Bearer " + token;
    }
}
