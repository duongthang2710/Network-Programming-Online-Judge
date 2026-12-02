package vn.edu.ptit.npoj.persistence.question;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;
import vn.edu.ptit.npoj.domain.question.ProtocolType;
import vn.edu.ptit.npoj.domain.question.QuestionCatalogRepository;
import vn.edu.ptit.npoj.domain.question.QuestionDetail;
import vn.edu.ptit.npoj.domain.question.QuestionPage;
import vn.edu.ptit.npoj.domain.question.QuestionSummary;
import vn.edu.ptit.npoj.domain.question.QuestionSupportStatus;

@Repository
public class JdbcQuestionCatalogRepository implements QuestionCatalogRepository {

    private static final String PUBLIC_CURRENT = """
            FROM question q
            JOIN question_version qv ON qv.id = q.current_version_id
            WHERE q.is_public = TRUE
            """;

    private final NamedParameterJdbcTemplate jdbcTemplate;

    public JdbcQuestionCatalogRepository(NamedParameterJdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public QuestionPage search(
            String keyword,
            String protocolFamily,
            ProtocolType protocolType,
            String level,
            int page,
            int size
    ) {
        StringBuilder filters = new StringBuilder(PUBLIC_CURRENT);
        Map<String, Object> parameters = new HashMap<>();
        if (keyword != null) {
            filters.append("""
                     AND (LOWER(q.title) LIKE :keyword
                          OR LOWER(q.alias) LIKE :keyword
                          OR CAST(q.source_code AS TEXT) LIKE :keyword
                          OR LOWER(qv.statement_html) LIKE :keyword)
                    """);
            parameters.put("keyword", "%" + keyword + "%");
        }
        if (protocolFamily != null) {
            filters.append(" AND split_part(q.protocol_type, '_', 1) = :protocolFamily");
            parameters.put("protocolFamily", protocolFamily);
        }
        if (protocolType != null) {
            filters.append(" AND q.protocol_type = :protocolType");
            parameters.put("protocolType", protocolType.name());
        }
        if (level != null) {
            filters.append(" AND q.level = :level");
            parameters.put("level", level);
        }

        Long total = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) " + filters,
                parameters,
                Long.class
        );
        parameters.put("limit", size);
        parameters.put("offset", page * size);
        var content = jdbcTemplate.query(
                """
                SELECT q.id, qv.id AS version_id, q.source_code, q.alias, q.title, q.protocol_type, q.level,
                       qv.support_status
                """ + filters + " ORDER BY q.source_code ASC LIMIT :limit OFFSET :offset",
                parameters,
                (resultSet, rowNumber) -> mapSummary(resultSet)
        );
        return new QuestionPage(content, page, size, total == null ? 0 : total);
    }

    @Override
    public Optional<QuestionDetail> findPublicByAlias(String alias) {
        return jdbcTemplate.query(
                """
                SELECT q.id, qv.id AS version_id, qv.version, q.source_code, q.alias, q.title,
                       qv.statement_html, q.protocol_type, q.level, qv.support_status
                """ + PUBLIC_CURRENT + " AND q.alias = :alias",
                Map.of("alias", alias),
                resultSet -> resultSet.next() ? Optional.of(mapDetail(resultSet)) : Optional.empty()
        );
    }

    private QuestionSummary mapSummary(ResultSet resultSet) throws SQLException {
        return new QuestionSummary(
                resultSet.getObject("id", java.util.UUID.class),
                resultSet.getObject("version_id", java.util.UUID.class),
                resultSet.getInt("source_code"),
                resultSet.getString("alias"),
                resultSet.getString("title"),
                ProtocolType.valueOf(resultSet.getString("protocol_type")),
                resultSet.getString("level"),
                QuestionSupportStatus.valueOf(resultSet.getString("support_status"))
        );
    }

    private QuestionDetail mapDetail(ResultSet resultSet) throws SQLException {
        return new QuestionDetail(
                resultSet.getObject("id", java.util.UUID.class),
                resultSet.getObject("version_id", java.util.UUID.class),
                resultSet.getInt("version"),
                resultSet.getInt("source_code"),
                resultSet.getString("alias"),
                resultSet.getString("title"),
                resultSet.getString("statement_html"),
                ProtocolType.valueOf(resultSet.getString("protocol_type")),
                resultSet.getString("level"),
                QuestionSupportStatus.valueOf(resultSet.getString("support_status"))
        );
    }
}
