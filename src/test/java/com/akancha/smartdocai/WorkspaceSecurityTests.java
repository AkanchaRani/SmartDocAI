package com.akancha.smartdocai;

import com.akancha.smartdocai.config.LegacyPasswordMigration;
import com.akancha.smartdocai.entity.User;
import com.akancha.smartdocai.repository.UserRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class WorkspaceSecurityTests {

    private static final String PASSWORD = "Synthetic-test-password";
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired UserRepository users;
    @Autowired PasswordEncoder bcrypt;
    @Autowired LegacyPasswordMigration migration;

    @Test
    void servesWorkspaceIconBeforeLogin() throws Exception {
        byte[] icon = mvc.perform(get("/favicon.ico")).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsByteArray();
        assertThat(icon).startsWith((byte) 0, (byte) 0, (byte) 1, (byte) 0);
    }

    @Test
    void servesPublicLandingAndAccountPagesWithoutAuthentication() throws Exception {
        mvc.perform(get("/")).andExpect(status().isOk());
        mvc.perform(get("/index.html")).andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("GrowthPilot AI")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("SmartDocAI")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("href=\"/login.html\"")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("href=\"/register.html\"")))
                .andExpect(content().string(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("http-equiv=\"refresh\""))));
        for (String path : new String[]{"/login.html", "/register.html"}) {
            mvc.perform(get(path)).andExpect(status().isOk())
                    .andExpect(content().string(org.hamcrest.Matchers.containsString("id=\"authForm\"")))
                    .andExpect(content().string(org.hamcrest.Matchers.containsString("/css/public.css")));
        }
        mvc.perform(get("/css/public.css")).andExpect(status().isOk());
    }

    @Test
    void protectsAnonymousRoutesAndRequiresCsrfForAccountActions() throws Exception {
        for (String path : new String[]{"/users", "/projects/1", "/dashboard/summary/1", "/apis",
                "/database-tables", "/technical-info", "/generate/pdf/1", "/api/growthworker/workspace"}) {
            mvc.perform(get(path)).andExpect(status().isUnauthorized());
        }
        mvc.perform(get("/workspaces.html")).andExpect(status().is3xxRedirection());
        mvc.perform(get("/growthworker/index.html")).andExpect(status().is3xxRedirection());
        mvc.perform(post("/users").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());
        mvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void registersSignsInSwitchesWorkspacesAndSignsOutWithOneServerSession() throws Exception {
        var session = new MockHttpSession();
        long id = register(session, "workspace@example.test");
        User user = users.findById(id).orElseThrow();
        assertThat(user.getRole()).isEqualTo("USER");
        assertThat(user.getPassword()).isNotEqualTo(PASSWORD);
        assertThat(bcrypt.matches(PASSWORD, user.getPassword())).isTrue();

        String originalId = session.getId();
        JsonNode oldToken = csrf(session);
        mvc.perform(post("/auth/login").session(session).header(oldToken.path("headerName").asText(),
                        oldToken.path("token").asText()).contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("email", user.getEmail(), "password", PASSWORD))))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.password").doesNotExist());
        assertThat(session.getId()).isNotEqualTo(originalId);

        mvc.perform(get("/workspaces.html").session(session)).andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("/growthworker/index.html")));
        mvc.perform(get("/dashboard.html").session(session)).andExpect(status().isOk());
        mvc.perform(get("/growthworker/index.html").session(session)).andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("/workspaces.html")));
        mvc.perform(get("/api/growthworker/workspace").session(session)).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.name").value("Autonomous AI Worker"));
        mvc.perform(get("/auth/session").session(session)).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value(id));
        mvc.perform(post("/auth/logout").session(session)).andExpect(status().isForbidden());
        mvc.perform(post("/auth/logout").session(session)
                        .header(oldToken.path("headerName").asText(), oldToken.path("token").asText()))
                .andExpect(status().isForbidden());
        write(session, "POST", "/auth/logout", null).andExpect(status().isNoContent());
        assertThat(session.isInvalid()).isTrue();
        mvc.perform(get("/auth/session")).andExpect(status().isUnauthorized());
    }

    @Test
    void migratesLegacyAccountsInPlaceAndRejectsWrongPasswords() throws Exception {
        String legacyPassword = "synthetic-".repeat(10);
        User legacy = users.save(new User(null, "Legacy", "legacy@example.test", legacyPassword, "ADMIN"));
        long id = legacy.getId();
        migration.run(null);
        User migrated = users.findById(id).orElseThrow();
        assertThat(migrated.getPasswordHashed()).isTrue();
        assertThat(migrated.getPassword()).isNotEqualTo(legacyPassword);
        assertThat(migrated.getRole()).isEqualTo("ADMIN");
        migration.run(null);
        assertThat(users.findById(id).orElseThrow().getPassword()).isEqualTo(migrated.getPassword());

        var session = new MockHttpSession();
        write(session, "POST", "/auth/login", Map.of("email", legacy.getEmail(), "password", legacyPassword + "x"))
                .andExpect(status().isUnauthorized());
        write(session, "POST", "/auth/login", Map.of("email", legacy.getEmail(), "password", legacyPassword))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.role").value("USER"));
    }

    @Test
    void isolatesAccountsProjectsDocumentationAndDashboardCounts() throws Exception {
        var owner = new MockHttpSession();
        var other = new MockHttpSession();
        long ownerId = registerAndLogin(owner, "owner@example.test");
        long otherId = registerAndLogin(other, "other@example.test");
        long project = createProject(owner, "Synthetic project");
        long otherProject = createProject(other, "Other project");

        mvc.perform(get("/users").session(other)).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1)).andExpect(jsonPath("$.data[0].id").value(otherId));
        for (String path : new String[]{"/users/" + ownerId, "/projects/" + project, "/projects/user/" + ownerId,
                "/dashboard/summary/" + ownerId, "/generate/project/" + project, "/generate/pdf/" + project}) {
            mvc.perform(get(path).session(other)).andExpect(status().isNotFound());
        }
        Map<String, Object> profile = Map.of("name", "Other", "email", "other@example.test",
                "password", PASSWORD, "role", "ADMIN");
        write(other, "PUT", "/users/" + ownerId, profile).andExpect(status().isNotFound());
        write(other, "PUT", "/users/" + otherId, profile).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.role").value("USER"));
        write(other, "DELETE", "/users/" + ownerId, null).andExpect(status().isNotFound());
        write(other, "POST", "/projects", Map.of("projectName", "Spoof", "status", "Planned", "userId", ownerId))
                .andExpect(status().isNotFound());
        write(owner, "PUT", "/projects/" + project,
                Map.of("projectName", "Spoof", "status", "Planned", "userId", otherId))
                .andExpect(status().isNotFound());
        write(other, "DELETE", "/projects/" + project, null).andExpect(status().isNotFound());

        verifyProjectSection(owner, other, project, otherProject, "/apis",
                Map.of("apiName", "Inventory API", "method", "GET", "endpoint", "/inventory"));
        verifyProjectSection(owner, other, project, otherProject, "/database-tables",
                Map.of("tableName", "inventory", "columns", "id"));
        verifyProjectSection(owner, other, project, otherProject, "/technical-info",
                Map.of("features", "Synthetic feature"));

        write(other, "POST", "/generate/" + project, null).andExpect(status().isNotFound());
        write(owner, "POST", "/generate/" + project, null).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content").value(org.hamcrest.Matchers.containsString("Inventory API")));
        mvc.perform(get("/generate/project/" + project).session(owner)).andExpect(status().isOk());
        mvc.perform(get("/generate/pdf/" + project).session(owner)).andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_PDF));
        mvc.perform(get("/dashboard/summary/" + ownerId).session(owner)).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalDocuments").value(1));
        mvc.perform(get("/dashboard/summary/" + otherId).session(other)).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalDocuments").value(0));
    }

    private void verifyProjectSection(MockHttpSession owner, MockHttpSession other, long project,
                                      long otherProject, String path, Map<String, String> fields) throws Exception {
        var payload = new java.util.HashMap<String, Object>(fields);
        payload.put("projectId", project);
        long id = id(write(owner, "POST", path, payload).andExpect(status().isOk()));
        String item = path + "/" + id;
        mvc.perform(get(item).session(owner)).andExpect(status().isOk());
        mvc.perform(get(path + "/project/" + project).session(owner)).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1));
        mvc.perform(get(path).session(other)).andExpect(status().isOk()).andExpect(jsonPath("$.data").isEmpty());
        mvc.perform(get(path + "/project/" + project).session(other)).andExpect(status().isNotFound());
        mvc.perform(get(item).session(other)).andExpect(status().isNotFound());
        write(other, "POST", path, payload).andExpect(status().isNotFound());
        write(owner, "PUT", item, payload).andExpect(status().isOk());
        payload.put("projectId", otherProject);
        write(other, "PUT", item, payload).andExpect(status().isNotFound());
        write(owner, "PUT", item, payload).andExpect(status().isNotFound());
        write(other, "DELETE", item, null).andExpect(status().isNotFound());
        long disposable = id(write(other, "POST", path, payload).andExpect(status().isOk()));
        write(other, "DELETE", path + "/" + disposable, null).andExpect(status().isOk());
    }

    private long createProject(MockHttpSession session, String name) throws Exception {
        return id(write(session, "POST", "/projects", Map.of("projectName", name, "status", "Planned"))
                .andExpect(status().isOk()));
    }

    private long register(MockHttpSession session, String email) throws Exception {
        return id(write(session, "POST", "/users",
                Map.of("name", "Synthetic", "email", email, "password", PASSWORD, "role", "ADMIN"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.role").value("USER"))
                .andExpect(jsonPath("$.data.password").doesNotExist()));
    }

    private long registerAndLogin(MockHttpSession session, String email) throws Exception {
        long id = register(session, email);
        write(session, "POST", "/auth/login", Map.of("email", email, "password", PASSWORD))
                .andExpect(status().isOk());
        return id;
    }

    private long id(ResultActions result) throws Exception {
        return json.readTree(result.andReturn().getResponse().getContentAsString()).path("data").path("id").asLong();
    }

    private JsonNode csrf(MockHttpSession session) throws Exception {
        return json.readTree(mvc.perform(get("/auth/csrf").session(session)).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString());
    }

    private ResultActions write(MockHttpSession session, String method, String path, Object body) throws Exception {
        JsonNode token = csrf(session);
        var request = request(org.springframework.http.HttpMethod.valueOf(method), path).session(session)
                .header(token.path("headerName").asText(), token.path("token").asText());
        if (body != null) request.contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body));
        return mvc.perform(request);
    }
}
