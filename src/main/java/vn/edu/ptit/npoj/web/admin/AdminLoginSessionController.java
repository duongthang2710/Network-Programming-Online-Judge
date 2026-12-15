package vn.edu.ptit.npoj.web.admin;

import java.util.Map;
import java.util.UUID;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import vn.edu.ptit.npoj.application.login.AdminLoginSessionService;
import vn.edu.ptit.npoj.domain.login.LoginSessionModels.*;
import vn.edu.ptit.npoj.security.JudgePrincipal;

@RestController
@RequestMapping("/api/v1/admin/login-sessions")
public class AdminLoginSessionController {
    private final AdminLoginSessionService service;
    public AdminLoginSessionController(AdminLoginSessionService service) { this.service = service; }
    @GetMapping
    Page<Account> accounts(@RequestParam(defaultValue = "") String keyword, @RequestParam(defaultValue = "false") boolean onlyMultiple,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "25") int size) {
        return service.accounts(keyword, onlyMultiple, page, size);
    }
    @GetMapping("/users/{userId}")
    AccountDetail account(@PathVariable UUID userId, @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "25") int size, HttpServletRequest request) {
        var current = request.getSession(false);
        return service.account(userId, current == null ? null : current.getId(), page, size);
    }
    @DeleteMapping("/{id}")
    ResponseEntity<Void> revoke(@PathVariable UUID id, @AuthenticationPrincipal JudgePrincipal actor) {
        service.revoke(id, actor.userId()); return ResponseEntity.noContent().build();
    }
    @DeleteMapping("/users/{userId}")
    Map<String, Integer> revokeAll(@PathVariable UUID userId, @AuthenticationPrincipal JudgePrincipal actor) {
        return Map.of("revoked", service.revokeAll(userId, actor.userId()));
    }
}
