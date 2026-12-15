package vn.edu.ptit.npoj.security;

import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import java.time.Instant;
import java.util.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import vn.edu.ptit.npoj.application.login.AdminLoginSessionService;
import vn.edu.ptit.npoj.domain.login.LoginSessionModels.*;
import vn.edu.ptit.npoj.domain.user.*;

@SpringBootTest
class AdminLoginSessionSecurityTest {
    @Autowired WebApplicationContext context;
    @MockitoBean AdminLoginSessionService service;
    @MockitoBean UserAccountRepository accounts;
    private MockMvc mvc;
    private static final UUID ID = UUID.randomUUID(), ACTOR = UUID.randomUUID();
    @BeforeEach void setup() { mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build(); }
    @Test void guestsAndStudentsCannotReadOrRevokeAnotherAccountsSessions() throws Exception {
        for (String path : List.of("/api/v1/admin/login-sessions", "/api/v1/admin/login-sessions/users/" + ID)) {
            mvc.perform(get(path)).andExpect(status().isUnauthorized());
            mvc.perform(get(path).with(user("student").roles("USER"))).andExpect(status().isForbidden());
        }
        for (String path : List.of("/api/v1/admin/login-sessions/" + ID, "/api/v1/admin/login-sessions/users/" + ID)) {
            mvc.perform(delete(path).with(csrf())).andExpect(status().isUnauthorized());
            mvc.perform(delete(path).with(user("student").roles("USER")).with(csrf())).andExpect(status().isForbidden());
        }
        verifyNoInteractions(service);
    }
    @Test void revokeIsCsrfProtectedAndRecordsTheAuthenticatedAdminAsActor() throws Exception {
        var account = new UserAccount(ACTOR, "ADMIN001", "hash", "Admin", UserRole.ADMIN, UserStatus.ACTIVE, Instant.EPOCH, Instant.EPOCH);
        when(accounts.findById(ACTOR)).thenReturn(Optional.of(account));
        var principal = JudgePrincipal.from(account);
        mvc.perform(delete("/api/v1/admin/login-sessions/" + ID).with(user(principal))).andExpect(status().isForbidden());
        verifyNoInteractions(service);
        mvc.perform(delete("/api/v1/admin/login-sessions/" + ID).with(user(principal)).with(csrf()))
                .andExpect(status().isNoContent());
        verify(service).revoke(ID, ACTOR);
        when(service.revokeAll(ID, ACTOR)).thenReturn(2);
        mvc.perform(delete("/api/v1/admin/login-sessions/users/" + ID).with(user(principal)).with(csrf()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.revoked").value(2));
    }
    @Test void adminCanReadTheProtectedMonitor() throws Exception {
        when(service.accounts("", false, 0, 25)).thenReturn(new Page<>(List.of(), 0, 25, 0, 900));
        mvc.perform(get("/api/v1/admin/login-sessions").with(user("operator").roles("ADMIN")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.recentWindowSeconds").value(900))
                .andExpect(header().string("Cache-Control", org.hamcrest.Matchers.containsString("no-store")));
    }
}
