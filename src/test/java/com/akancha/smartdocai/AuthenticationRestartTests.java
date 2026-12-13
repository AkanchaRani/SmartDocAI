package com.akancha.smartdocai;

import com.akancha.smartdocai.repository.UserRepository;
import com.akancha.smartdocai.service.PasswordStorage;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.context.WebApplicationContext;

import java.nio.file.Path;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.setup.MockMvcBuilders.webAppContextSetup;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class AuthenticationRestartTests {
    @TempDir Path directory;
    private static final String EMAIL = "restart-account@example.test";
    private static final String PASSWORD = "Synthetic restart password!";
    private final ObjectMapper json = new ObjectMapper();

    private ConfigurableApplicationContext open() {
        return new SpringApplicationBuilder(SmartDocAiApplication.class).profiles("test").run(
                "--server.address=127.0.0.1", "--server.port=0", "--GROWTH_MODEL_BACKEND=reference",
                "--growth.worker.scheduler=false", "--spring.devtools.restart.enabled=false",
                "--spring.datasource.username=sa", "--spring.datasource.password=",
                "--spring.datasource.url=jdbc:h2:file:" + directory.resolve("accounts").toAbsolutePath() + ";MODE=MySQL",
                "--spring.datasource.driver-class-name=org.h2.Driver", "--spring.jpa.hibernate.ddl-auto=update");
    }

    @Test void sameAccountAndBothWorkspacesSurviveLogoutAndApplicationRestart() throws Exception {
        long userId, projectId, businessId;
        String originalHash;
        try (var app = open()) {
            var mvc = mvc(app);
            var session = new MockHttpSession();
            userId = write(mvc, session, "/users", Map.of("name", "Synthetic restart test", "email", EMAIL, "password", PASSWORD))
                    .path("data").path("id").asLong();
            assertThat(userId).isPositive();
            var user = app.getBean(UserRepository.class).findById(userId).orElseThrow();
            originalHash = user.getPassword();
            assertThat(user.getPasswordHashed()).isTrue();
            assertThat(originalHash).isNotEqualTo(PASSWORD);
            assertThat(app.getBean(PasswordStorage.class).matches(PASSWORD, originalHash)).isTrue();

            login(mvc, session, userId);
            checkWorkspaces(mvc, session);
            projectId = write(mvc, session, "/projects", Map.of("projectName", "Persistent synthetic project", "status", "Planned"))
                    .path("data").path("id").asLong();
            businessId = write(mvc, session, "/api/growthworker/businesses/sample", Map.of())
                    .path("data").path("id").asLong();
            assertThat(projectId).isPositive();
            assertThat(businessId).isPositive();

            var token = csrf(mvc, session);
            mvc.perform(post("/auth/logout").session(session).header(token.path("headerName").asText(), token.path("token").asText()))
                    .andExpect(status().isNoContent());
            var next = new MockHttpSession();
            login(mvc, next, userId);
            checkWorkspaces(mvc, next);
        }
        try (var restarted = open()) {
            var mvc = mvc(restarted);
            var session = new MockHttpSession();
            login(mvc, session, userId);
            checkWorkspaces(mvc, session);
            mvc.perform(get("/projects/" + projectId).session(session)).andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.projectName").value("Persistent synthetic project"));
            mvc.perform(get("/api/growthworker/businesses/" + businessId + "/snapshot").session(session))
                    .andExpect(status().isOk());
            var user = restarted.getBean(UserRepository.class).findById(userId).orElseThrow();
            assertThat(user.getPassword()).isEqualTo(originalHash);
            assertThat(restarted.getBean(PasswordStorage.class).matches(PASSWORD, user.getPassword())).isTrue();
        }
    }

    private MockMvc mvc(ConfigurableApplicationContext context) {
        return webAppContextSetup((WebApplicationContext) context).apply(springSecurity()).build();
    }
    private JsonNode csrf(MockMvc mvc, MockHttpSession session) throws Exception {
        return json.readTree(mvc.perform(get("/auth/csrf").session(session)).andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
    }
    private JsonNode write(MockMvc mvc, MockHttpSession session, String url, Map<String, String> body) throws Exception {
        var token = csrf(mvc, session);
        return json.readTree(mvc.perform(post(url).session(session).header(token.path("headerName").asText(), token.path("token").asText())
                .contentType("application/json").content(json.writeValueAsString(body)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
    }
    private void login(MockMvc mvc, MockHttpSession session, long id) throws Exception {
        assertThat(write(mvc, session, "/auth/login", Map.of("email", EMAIL, "password", PASSWORD)).path("data").path("id").asLong()).isEqualTo(id);
    }
    private void checkWorkspaces(MockMvc mvc, MockHttpSession session) throws Exception {
        for (String path : new String[]{"/workspaces.html", "/dashboard.html", "/growthworker/index.html"})
            mvc.perform(get(path).session(session)).andExpect(status().isOk());
    }
}
