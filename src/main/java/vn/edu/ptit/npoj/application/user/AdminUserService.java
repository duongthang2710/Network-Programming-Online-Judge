package vn.edu.ptit.npoj.application.user;

import java.time.Clock;
import java.util.List;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.ptit.npoj.domain.user.UserAccount;
import vn.edu.ptit.npoj.domain.user.UserAccountRepository;
import vn.edu.ptit.npoj.domain.user.UserRole;
import vn.edu.ptit.npoj.domain.user.UserStatus;
import vn.edu.ptit.npoj.web.error.ApiException;

@Service
public class AdminUserService {

    private final UserAccountRepository repository;
    private final Clock clock;

    public AdminUserService(UserAccountRepository repository, Clock clock) {
        this.repository = repository;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<UserAccount> findStudents(UserStatus status) {
        return repository.findStudents(status);
    }

    @Transactional
    public UserAccount approve(UUID userId, UUID reviewerUserId) {
        return changeStatus(userId, reviewerUserId, UserStatus.ACTIVE);
    }

    @Transactional
    public UserAccount disable(UUID userId, UUID reviewerUserId) {
        return changeStatus(userId, reviewerUserId, UserStatus.DISABLED);
    }

    private UserAccount changeStatus(UUID userId, UUID reviewerUserId, UserStatus newStatus) {
        UserAccount current = repository.findById(userId).orElseThrow(() -> new ApiException(
                HttpStatus.NOT_FOUND,
                "USER_NOT_FOUND",
                "User account was not found"
        ));
        if (current.role() != UserRole.USER) {
            throw new ApiException(
                    HttpStatus.CONFLICT,
                    "ADMIN_ACCOUNT_IMMUTABLE",
                    "Administrator accounts cannot be changed from this endpoint"
            );
        }
        if (current.status() == newStatus) {
            return current;
        }

        var now = clock.instant();
        UserAccount updated = repository.updateStudentStatus(
                        userId, current.status(), newStatus, now
                )
                .orElseThrow(() -> new ApiException(
                        HttpStatus.CONFLICT,
                        "USER_STATUS_CHANGED",
                        "User account changed while it was being reviewed"
                ));
        repository.recordStatusReview(
                userId, reviewerUserId, current.status(), newStatus, now
        );
        return updated;
    }
}
