package vn.edu.ptit.npoj.web.auth;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import vn.edu.ptit.npoj.application.user.RegisterUserCommand;
import vn.edu.ptit.npoj.application.user.UserRegistrationService;
import vn.edu.ptit.npoj.security.JudgePrincipal;
import vn.edu.ptit.npoj.web.error.ApiException;
import org.springframework.beans.factory.ObjectProvider;
import vn.edu.ptit.npoj.security.LoginSessionTracker;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final UserRegistrationService registrationService;
    private final AuthenticationManager authenticationManager;
    private final SecurityContextRepository securityContextRepository;
    private final ObjectProvider<LoginSessionTracker> loginTracker;

    public AuthController(
            UserRegistrationService registrationService,
            AuthenticationManager authenticationManager,
            SecurityContextRepository securityContextRepository,
            ObjectProvider<LoginSessionTracker> loginTracker
    ) {
        this.registrationService = registrationService;
        this.authenticationManager = authenticationManager;
        this.securityContextRepository = securityContextRepository;
        this.loginTracker = loginTracker;
    }

    @PostMapping("/register")
    ResponseEntity<UserResponse> register(@Valid @RequestBody RegisterRequest request) {
        var account = registrationService.register(new RegisterUserCommand(
                request.studentCode(), request.password(), request.displayName()
        ));
        return ResponseEntity.status(HttpStatus.CREATED).body(UserResponse.from(account));
    }

    @PostMapping("/login")
    UserResponse login(
            @Valid @RequestBody LoginRequest request,
            HttpServletRequest servletRequest,
            HttpServletResponse servletResponse
    ) {
        try {
            var authentication = authenticationManager.authenticate(
                    UsernamePasswordAuthenticationToken.unauthenticated(
                            request.studentCode(), request.password()
                    )
            );
            var context = SecurityContextHolder.createEmptyContext();
            var tracker = loginTracker.getIfAvailable();
            if (tracker != null) tracker.authenticated(servletRequest, servletResponse, (JudgePrincipal) authentication.getPrincipal());
            context.setAuthentication(authentication);
            SecurityContextHolder.setContext(context);
            securityContextRepository.saveContext(context, servletRequest, servletResponse);
            return UserResponse.from((JudgePrincipal) authentication.getPrincipal());
        } catch (AuthenticationException exception) {
            throw new ApiException(
                    HttpStatus.UNAUTHORIZED,
                    "INVALID_CREDENTIALS",
                    "Student code or password is incorrect"
            );
        }
    }

    @GetMapping("/me")
    UserResponse me(@AuthenticationPrincipal JudgePrincipal principal) {
        return UserResponse.from(principal);
    }

    @GetMapping("/csrf")
    CsrfResponse csrf(CsrfToken token) {
        return CsrfResponse.from(token);
    }
}
