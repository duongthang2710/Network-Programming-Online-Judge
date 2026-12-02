package vn.edu.ptit.npoj.persistence.user;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;
import vn.edu.ptit.npoj.domain.user.UserAccount;
import vn.edu.ptit.npoj.domain.user.UserAccountRepository;
import vn.edu.ptit.npoj.domain.user.UserRole;
import vn.edu.ptit.npoj.domain.user.UserStatus;

@Repository
public class JdbcUserAccountRepository implements UserAccountRepository {

    private static final String SELECT_COLUMNS = """
            SELECT id, student_code, password_hash, display_name, role, status, created_at, updated_at
            FROM app_user
            """;

    private final NamedParameterJdbcTemplate jdbcTemplate;

    public JdbcUserAccountRepository(NamedParameterJdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public Optional<UserAccount> findById(UUID id) {
        return jdbcTemplate.query(
                SELECT_COLUMNS + " WHERE id = :id",
                Map.of("id", id),
                this::extractOptional
        );
    }

    @Override
    public Optional<UserAccount> findByStudentCode(String studentCode) {
        return jdbcTemplate.query(
                SELECT_COLUMNS + " WHERE student_code = :studentCode",
                Map.of("studentCode", studentCode),
                this::extractOptional
        );
    }

    @Override
    public List<UserAccount> findStudents(UserStatus status) {
        String statusFilter = status == null ? "" : " AND status = :status";
        var parameters = new java.util.HashMap<String, Object>();
        if (status != null) {
            parameters.put("status", status.name());
        }
        return jdbcTemplate.query(
                SELECT_COLUMNS + " WHERE role = 'USER'" + statusFilter
                        + " ORDER BY created_at DESC, student_code ASC",
                parameters,
                (resultSet, rowNumber) -> map(resultSet)
        );
    }

    @Override
    public UserAccount create(UserAccount account) {
        jdbcTemplate.update(
                """
                INSERT INTO app_user (
                    id, student_code, password_hash, display_name, role, status, created_at, updated_at
                ) VALUES (
                    :id, :studentCode, :passwordHash, :displayName, :role, :status, :createdAt, :updatedAt
                )
                """,
                Map.of(
                        "id", account.id(),
                        "studentCode", account.studentCode(),
                        "passwordHash", account.passwordHash(),
                        "displayName", account.displayName(),
                        "role", account.role().name(),
                        "status", account.status().name(),
                        "createdAt", OffsetDateTime.ofInstant(account.createdAt(), ZoneOffset.UTC),
                        "updatedAt", OffsetDateTime.ofInstant(account.updatedAt(), ZoneOffset.UTC)
                )
        );
        return account;
    }

    @Override
    public Optional<UserAccount> updateStudentStatus(
            UUID id,
            UserStatus expectedStatus,
            UserStatus newStatus,
            Instant updatedAt
    ) {
        return jdbcTemplate.query(
                """
                UPDATE app_user
                SET status = :status, updated_at = :updatedAt
                WHERE id = :id AND role = 'USER' AND status = :expectedStatus
                RETURNING id, student_code, password_hash, display_name, role, status,
                          created_at, updated_at
                """,
                Map.of(
                        "id", id,
                        "status", newStatus.name(),
                        "expectedStatus", expectedStatus.name(),
                        "updatedAt", OffsetDateTime.ofInstant(updatedAt, ZoneOffset.UTC)
                ),
                this::extractOptional
        );
    }

    @Override
    public void recordStatusReview(
            UUID targetUserId,
            UUID reviewerUserId,
            UserStatus previousStatus,
            UserStatus newStatus,
            Instant reviewedAt
    ) {
        jdbcTemplate.update(
                """
                INSERT INTO account_review_event (
                    id, target_user_id, reviewer_user_id, previous_status, new_status, reviewed_at
                ) VALUES (
                    :id, :targetUserId, :reviewerUserId, :previousStatus, :newStatus, :reviewedAt
                )
                """,
                Map.of(
                        "id", UUID.randomUUID(),
                        "targetUserId", targetUserId,
                        "reviewerUserId", reviewerUserId,
                        "previousStatus", previousStatus.name(),
                        "newStatus", newStatus.name(),
                        "reviewedAt", OffsetDateTime.ofInstant(reviewedAt, ZoneOffset.UTC)
                )
        );
    }

    private Optional<UserAccount> extractOptional(ResultSet resultSet) throws SQLException {
        if (!resultSet.next()) {
            return Optional.empty();
        }
        return Optional.of(map(resultSet));
    }

    private UserAccount map(ResultSet resultSet) throws SQLException {
        return new UserAccount(
                resultSet.getObject("id", UUID.class),
                resultSet.getString("student_code"),
                resultSet.getString("password_hash"),
                resultSet.getString("display_name"),
                UserRole.valueOf(resultSet.getString("role")),
                UserStatus.valueOf(resultSet.getString("status")),
                resultSet.getObject("created_at", OffsetDateTime.class).toInstant(),
                resultSet.getObject("updated_at", OffsetDateTime.class).toInstant()
        );
    }
}

