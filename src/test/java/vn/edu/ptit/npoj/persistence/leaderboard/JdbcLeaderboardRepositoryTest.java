package vn.edu.ptit.npoj.persistence.leaderboard;

import java.util.UUID;
import javax.sql.DataSource;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

class JdbcLeaderboardRepositoryTest extends LeaderboardRepositoryContract {
    @Override protected DataSource dataSource() {
        return new DriverManagerDataSource("jdbc:h2:mem:lb-" + UUID.randomUUID()
                + ";MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1", "sa", "");
    }
}
