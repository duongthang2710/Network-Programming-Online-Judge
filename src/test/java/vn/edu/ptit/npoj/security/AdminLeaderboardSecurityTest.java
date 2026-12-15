package vn.edu.ptit.npoj.security;

import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import vn.edu.ptit.npoj.application.leaderboard.LeaderboardService;
import vn.edu.ptit.npoj.domain.leaderboard.LeaderboardModels.*;

@SpringBootTest
class AdminLeaderboardSecurityTest {
    @Autowired WebApplicationContext context;
    @MockitoBean LeaderboardService service;
    private MockMvc mvc;
    private static final UUID ID = UUID.randomUUID();
    private final List<String> routes = List.of("/api/v1/admin/leaderboards/practice",
            "/api/v1/admin/leaderboards/practice/users/" + ID,
            "/api/v1/admin/leaderboards/contests", "/api/v1/admin/leaderboards/contests/" + ID);
    @BeforeEach void setup() { mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build(); }

    @Test void anonymousCannotReadEitherLeaderboardOrAnyUserStatistics() throws Exception {
        for (String path : routes) mvc.perform(get(path)).andExpect(status().isUnauthorized());
        verifyNoInteractions(service);
    }
    @Test void nonAdminCannotReadEvenWithADirectUrlAndAnotherUsersId() throws Exception {
        for (String path : routes) mvc.perform(get(path).with(user("student").roles("USER")))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value("ACCESS_DENIED"));
        verifyNoInteractions(service);
    }
    @Test void adminCanReadAllFourRoutesWithNoStoreCaching() throws Exception {
        var user = new PracticeRow(1, ID, "B23DCCN001", "Test Student", 2, 3, 5, 2, null);
        when(service.practice("", 0, 25)).thenReturn(new Page<>(List.of(user), 0, 25, 1));
        when(service.practiceUser(ID, 0, 25)).thenReturn(new PracticeDetail(user, List.of(), List.of(), new Page<>(List.of(), 0, 25, 0)));
        var contest = new ContestSummary(ID, "TEST", "Test Contest", true, 0);
        when(service.contests()).thenReturn(List.of(contest));
        when(service.contest(ID, "", 0, 25)).thenReturn(new ContestBoard(contest, new Page<>(List.of(), 0, 25, 0)));
        for (String path : routes) mvc.perform(get(path).with(user("operator").roles("ADMIN")))
                .andExpect(status().isOk()).andExpect(header().string("Cache-Control", org.hamcrest.Matchers.containsString("no-store")));
        mvc.perform(get(routes.get(0)).with(user("operator").roles("ADMIN")))
                .andExpect(jsonPath("$.content[0].studentCode").value("B23DCCN001"));
        mvc.perform(get(routes.get(1)).with(user("operator").roles("ADMIN")))
                .andExpect(jsonPath("$.user.solvedCount").value(2));
    }
}
