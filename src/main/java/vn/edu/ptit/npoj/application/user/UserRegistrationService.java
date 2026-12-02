package vn.edu.ptit.npoj.application.user;

import java.time.Clock;
import java.time.Instant;
import java.util.Locale;
import java.util.UUID;
import java.util.regex.Pattern;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.ptit.npoj.domain.user.UserAccount;
import vn.edu.ptit.npoj.domain.user.UserAccountRepository;
import vn.edu.ptit.npoj.domain.user.UserRole;
import vn.edu.ptit.npoj.domain.user.UserStatus;
import vn.edu.ptit.npoj.web.error.ApiException;

@Service
public class UserRegistrationService {

    private static final Pattern STUDENT_CODE = Pattern.compile("[A-Z0-9]{6,32}");

    private final UserAccountRepository repository;
    private final PasswordEncoder passwordEncoder;
    private final Clock clock;

    public UserRegistrationService(
            UserAccountRepository repository,
            PasswordEncoder passwordEncoder,
            Clock clock
    ) {
        this.repository = repository;
        this.passwordEncoder = passwordEncoder;
        this.clock = clock;
    }

    @Transactional
    public UserAccount register(RegisterUserCommand command) {
        String studentCode = normalizeStudentCode(command.studentCode());
        String displayName = requireDisplayName(command.displayName());
        requirePassword(command.password());

        if (repository.findByStudentCode(studentCode).isPresent()) {
            throw duplicateStudentCode();
        }

        Instant now = clock.instant();
        var account = new UserAccount(
                UUID.randomUUID(),
                studentCode,
                passwordEncoder.encode(command.password()),
                displayName,
                UserRole.USER,
                UserStatus.PENDING,
                now,
                now
        );

        try {
            return repository.create(account);
        } catch (DuplicateKeyException exception) {
            throw duplicateStudentCode();
        }
    }

    private String normalizeStudentCode(String rawStudentCode) {
        String normalized = rawStudentCode == null
                ? ""
                : rawStudentCode.trim().toUpperCase(Locale.ROOT);
        if (!STUDENT_CODE.matcher(normalized).matches()) {
            throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "INVALID_STUDENT_CODE",
                    "Student code must contain 6 to 32 letters or digits"
            );
        }
        return normalized;
    }

    private String requireDisplayName(String rawDisplayName) {
        String normalized = rawDisplayName == null ? "" : rawDisplayName.trim();
        if (normalized.length() < 2 || normalized.length() > 120) {
            throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "INVALID_DISPLAY_NAME",
                    "Display name must contain 2 to 120 characters"
            );
        }
        return normalized;
    }

    private void requirePassword(String password) {
        if (password == null || password.length() < 8 || password.length() > 72) {
            throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "INVALID_PASSWORD",
                    "Password must contain 8 to 72 characters"
            );
        }
    }

    private ApiException duplicateStudentCode() {
        return new ApiException(
                HttpStatus.CONFLICT,
                "STUDENT_CODE_ALREADY_EXISTS",
                "Student code is already registered"
        );
    }
}

