package vn.edu.ptit.npoj.web.admin;

import java.util.List;
import java.util.UUID;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import vn.edu.ptit.npoj.application.user.AdminUserService;
import vn.edu.ptit.npoj.domain.user.UserStatus;
import vn.edu.ptit.npoj.security.JudgePrincipal;

@RestController
@RequestMapping("/api/v1/admin/users")
public class AdminUserController {

    private final AdminUserService service;

    public AdminUserController(AdminUserService service) {
        this.service = service;
    }

    @GetMapping
    List<AdminUserResponse> findStudents(@RequestParam(required = false) UserStatus status) {
        return service.findStudents(status).stream().map(AdminUserResponse::from).toList();
    }

    @PostMapping("/{userId}/approve")
    AdminUserResponse approve(
            @AuthenticationPrincipal JudgePrincipal principal,
            @PathVariable UUID userId
    ) {
        return AdminUserResponse.from(service.approve(userId, principal.userId()));
    }

    @PostMapping("/{userId}/disable")
    AdminUserResponse disable(
            @AuthenticationPrincipal JudgePrincipal principal,
            @PathVariable UUID userId
    ) {
        return AdminUserResponse.from(service.disable(userId, principal.userId()));
    }
}
