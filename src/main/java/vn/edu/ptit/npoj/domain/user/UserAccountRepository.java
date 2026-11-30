package vn.edu.ptit.npoj.domain.user;

import java.util.Optional;
import java.util.UUID;

public interface UserAccountRepository {

    Optional<UserAccount> findById(UUID id);

    Optional<UserAccount> findByStudentCode(String studentCode);

    UserAccount create(UserAccount account);
}

