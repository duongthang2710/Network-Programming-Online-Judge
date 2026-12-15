package vn.edu.ptit.npoj.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import tools.jackson.databind.json.JsonMapper;
import vn.edu.ptit.npoj.domain.user.UserAccount;
import vn.edu.ptit.npoj.domain.user.UserAccountRepository;
import vn.edu.ptit.npoj.domain.user.UserRole;
import vn.edu.ptit.npoj.domain.user.UserStatus;

class ActiveAccountFilterTest {

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void rejectsAndInvalidatesAnExistingSessionAfterAccountIsDisabled() throws Exception {
        UUID userId = UUID.randomUUID();
        UserAccountRepository repository = mock(UserAccountRepository.class);
        when(repository.findById(userId)).thenReturn(Optional.of(account(userId, UserStatus.DISABLED)));
        var filter = new ActiveAccountFilter(
                repository,
                new SecurityErrorWriter(JsonMapper.builder().build(), Clock.systemUTC()),
                new org.springframework.beans.factory.support.StaticListableBeanFactory().getBeanProvider(LoginSessionTracker.class)
        );
        var principal = JudgePrincipal.from(account(userId, UserStatus.ACTIVE));
        SecurityContextHolder.getContext().setAuthentication(
                UsernamePasswordAuthenticationToken.authenticated(
                        principal, principal.getPassword(), principal.getAuthorities()
                )
        );
        var request = new MockHttpServletRequest("GET", "/api/v1/questions");
        request.getSession(true);
        var response = new MockHttpServletResponse();

        filter.doFilter(request, response, new MockFilterChain());

        assertThat(response.getStatus()).isEqualTo(403);
        assertThat(response.getContentAsString()).contains("ACCOUNT_NOT_APPROVED");
        assertThat(response.getHeader("Cache-Control")).contains("no-store");
        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
    }

    private UserAccount account(UUID id, UserStatus status) {
        return new UserAccount(
                id,
                "B23DCCN001",
                "hash",
                "Test User",
                UserRole.USER,
                status,
                Instant.EPOCH,
                Instant.EPOCH
        );
    }
}
