package vn.edu.ptit.npoj.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.forwardedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.config.YamlPropertiesFactoryBean;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.io.FileSystemResource;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

@SpringBootTest(properties = "management.endpoints.web.exposure.include=health,prometheus")
class SecurityConfigurationTest {

    @Autowired
    private WebApplicationContext context;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .apply(springSecurity())
                .build();
    }

    @Test
    void keepsSystemInfoAndCsrfTokenPublic() throws Exception {
        mockMvc.perform(get("/api/v1/system/info"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/auth/csrf"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.headerName").value("X-XSRF-TOKEN"));
    }

    @Test
    void servesWebsiteShellAndAssetsWithoutAuthentication() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(forwardedUrl("index.html"));

        mockMvc.perform(get("/index.html"))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Security-Policy",
                        org.hamcrest.Matchers.containsString("script-src 'self'")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("NP</b><em>/JUDGE")));

        mockMvc.perform(get("/assets/app.css"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/assets/app.js"))
                .andExpect(status().isOk());
    }

    @Test
    void rejectsAnonymousAccessWithStableErrorContract() throws Exception {
        mockMvc.perform(get("/api/v1/auth/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("AUTHENTICATION_REQUIRED"));

        mockMvc.perform(get("/api/v1/questions"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string("Cache-Control", org.hamcrest.Matchers.containsString("no-store")))
                .andExpect(jsonPath("$.code").value("AUTHENTICATION_REQUIRED"));

        mockMvc.perform(get("/api/v1/questions/JNP-600"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("AUTHENTICATION_REQUIRED"));
    }

    @Test
    void rejectsNonAdminFromAdminNamespace() throws Exception {
        mockMvc.perform(get("/api/v1/admin/anything").with(user("student").roles("USER")))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("ACCESS_DENIED"));
    }

    @Test
    void protectsOperationalMetricsWithAdminRole() throws Exception {
        mockMvc.perform(get("/actuator/prometheus"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/actuator/prometheus").with(user("student").roles("USER")))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/actuator/prometheus").with(user("operator").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("jvm_")));
    }

    @Test
    void permitsOnlyKnownStatelessRestJudgeRoutesWithoutCsrf() throws Exception {
        mockMvc.perform(get("/api/rest/data"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/rest/data/submit")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(get("/api/rest/unknown"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("AUTHENTICATION_REQUIRED"));

        mockMvc.perform(get("/api/rest/method/request/extra"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void retainsCsrfProtectionForSessionBasedApi() throws Exception {
        mockMvc.perform(post("/api/v1/auth/logout").with(user("student").roles("USER")))
                .andExpect(status().isForbidden());
    }

    @Test
    void keepsLoginSessionAndCookieForThirtyDaysByDefault() {
        var yaml = new YamlPropertiesFactoryBean();
        yaml.setResources(new FileSystemResource("src/main/resources/application.yml"));
        assertThat(yaml.getObject())
                .containsEntry("server.servlet.session.timeout", "${SESSION_TIMEOUT:30d}")
                .containsEntry("server.servlet.session.cookie.max-age", "${SESSION_COOKIE_MAX_AGE:30d}")
                .containsEntry("spring.session.timeout", "${SESSION_TIMEOUT:30d}")
                .containsEntry("spring.session.jdbc.initialize-schema", "never");
    }
}
