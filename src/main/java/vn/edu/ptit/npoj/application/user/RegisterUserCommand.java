package vn.edu.ptit.npoj.application.user;

public record RegisterUserCommand(
        String studentCode,
        String password,
        String displayName
) {
}

