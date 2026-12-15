package vn.edu.ptit.npoj.security;

import java.io.IOException;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import vn.edu.ptit.npoj.domain.user.UserAccountRepository;
import vn.edu.ptit.npoj.domain.user.UserStatus;
import org.springframework.beans.factory.ObjectProvider;

@Component
public class ActiveAccountFilter extends OncePerRequestFilter {

    private final UserAccountRepository repository;
    private final SecurityErrorWriter errorWriter;
    private final ObjectProvider<LoginSessionTracker> loginTracker;

    public ActiveAccountFilter(UserAccountRepository repository, SecurityErrorWriter errorWriter, ObjectProvider<LoginSessionTracker> loginTracker) {
        this.repository = repository;
        this.errorWriter = errorWriter;
        this.loginTracker = loginTracker;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {
        response.setHeader("Cache-Control", "no-store, private");
        response.setHeader("Pragma", "no-cache");

        var authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null
                && authentication.isAuthenticated()
                && authentication.getPrincipal() instanceof JudgePrincipal principal) {
            boolean active;
            try {
                active = repository.findById(principal.userId())
                        .filter(account -> account.status() == UserStatus.ACTIVE)
                        .filter(account -> account.role() == principal.role())
                        .isPresent();
            } catch (RuntimeException exception) {
                errorWriter.write(
                        response,
                        HttpServletResponse.SC_SERVICE_UNAVAILABLE,
                        "ACCOUNT_STATUS_UNAVAILABLE",
                        "Account status could not be verified",
                        request.getRequestURI()
                );
                return;
            }

            if (!active) {
                SecurityContextHolder.clearContext();
                var session = request.getSession(false);
                if (session != null) {
                    session.invalidate();
                }
                errorWriter.write(
                        response,
                        HttpServletResponse.SC_FORBIDDEN,
                        "ACCOUNT_NOT_APPROVED",
                        "This account is not approved or has been disabled",
                        request.getRequestURI()
                );
                return;
            }
            var tracker = loginTracker.getIfAvailable();
            if (tracker != null) {
                try {
                    if (!tracker.observe(request, response, principal)) {
                        SecurityContextHolder.clearContext();
                        var session = request.getSession(false);
                        if (session != null) session.invalidate();
                        errorWriter.write(response, HttpServletResponse.SC_UNAUTHORIZED, "AUTHENTICATION_REQUIRED",
                                "This login session has been revoked", request.getRequestURI());
                        return;
                    }
                } catch (RuntimeException unavailable) {
                    errorWriter.write(response, HttpServletResponse.SC_SERVICE_UNAVAILABLE, "LOGIN_STATUS_UNAVAILABLE",
                            "Login session status is temporarily unavailable", request.getRequestURI());
                    return;
                }
            }
        }
        filterChain.doFilter(request, response);
    }
}
