package lt.viko.bondarenko.migration;

import org.flywaydb.core.Flyway;
import org.h2.jdbcx.JdbcDataSource;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.jdbc.core.JdbcTemplate;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Runs the real Flyway migration scripts (H2 in PostgreSQL compatibility mode) up to V19, inserts users the
 * way the previous application version stored them, then applies V20 and checks how they were converted.
 * <p>
 * V18 (seed data) uses PostgreSQL-only interval literals, so only its {@code users} insert is kept; every
 * other script runs unchanged.
 */
class EmailVerifiedMigrationTest {

    @TempDir
    static Path migrations;

    private final JdbcDataSource dataSource = new JdbcDataSource();
    private final JdbcTemplate jdbc;

    EmailVerifiedMigrationTest() {
        dataSource.setURL("jdbc:h2:mem:" + UUID.randomUUID()
                + ";MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DEFAULT_NULL_ORDERING=HIGH;DB_CLOSE_DELAY=-1");
        jdbc = new JdbcTemplate(dataSource);
    }

    @BeforeAll
    static void copyMigrations() throws IOException {
        Path source = Path.of("src/main/resources/db/migration");
        try (Stream<Path> scripts = Files.list(source)) {
            for (Path script : scripts.toList()) {
                String sql = Files.readString(script);
                if (script.getFileName().toString().startsWith("V18__"))
                    sql = sql.substring(0, sql.indexOf(';') + 1); // the users insert is the first statement
                Files.writeString(migrations.resolve(script.getFileName()), sql);
            }
        }
    }

    private Flyway flywayUpTo(String version) {
        return Flyway.configure()
                .dataSource(dataSource)
                .locations("filesystem:" + migrations.toAbsolutePath())
                .target(version)
                .load();
    }

    private void insertUser(String email, String role) {
        jdbc.update("INSERT INTO users (email, first_name, last_name, password, role, auth_provider) "
                + "VALUES (?, 'F', 'L', 'hash', ?, 'LOCAL')", email, role);
    }

    private Map<String, Object> user(String email) {
        return jdbc.queryForMap("SELECT role, email_verified FROM users WHERE email = ?", email);
    }

    @Test
    void v20_turnsTheNotConfirmedRoleIntoAnUnverifiedFlag() {
        flywayUpTo("19").migrate();
        insertUser("unconfirmed@x.lt", "NOT_CONFIRMED");
        insertUser("user@x.lt", "USER");
        insertUser("moderator@x.lt", "MODERATOR");
        insertUser("disabled@x.lt", "DISABLED");
        long usersBefore = jdbc.queryForObject("SELECT COUNT(*) FROM users", Long.class);

        flywayUpTo("20").migrate();

        assertThat(user("unconfirmed@x.lt")).containsEntry("role", "USER").containsEntry("email_verified", false);
        assertThat(user("user@x.lt")).containsEntry("role", "USER").containsEntry("email_verified", true);
        assertThat(user("moderator@x.lt")).containsEntry("role", "MODERATOR").containsEntry("email_verified", true);
        assertThat(user("disabled@x.lt")).containsEntry("role", "DISABLED").containsEntry("email_verified", true);
        // seeded admin/moderator accounts from V18 stay privileged and verified
        assertThat(user("admin@example.com")).containsEntry("role", "ADMIN").containsEntry("email_verified", true);
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM users", Long.class)).isEqualTo(usersBefore);
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM users WHERE role = 'NOT_CONFIRMED'", Long.class))
                .isZero();
    }

    @Test
    void afterV20_newRowsDefaultToUnverifiedUsers() {
        flywayUpTo("20").migrate();

        jdbc.update("INSERT INTO users (email, first_name, last_name, password) VALUES ('new@x.lt', 'N', 'U', 'p')");

        assertThat(user("new@x.lt")).containsEntry("role", "USER").containsEntry("email_verified", false);
    }

    @Test
    void v21_addsAnOptionalReportDescription() {
        flywayUpTo("21").migrate();
        long reporter = jdbc.queryForObject("SELECT user_id FROM users WHERE email = 'admin@example.com'", Long.class);

        jdbc.update("INSERT INTO reports (reporter_user_id, accused_user_id, report_type, created_at, status) "
                + "VALUES (?, ?, 'SPAM', CURRENT_TIMESTAMP, 'OPEN')", reporter, reporter);
        jdbc.update("INSERT INTO reports (reporter_user_id, accused_user_id, report_type, created_at, status, description) "
                + "VALUES (?, ?, 'SPAM', CURRENT_TIMESTAMP, 'OPEN', ?)", reporter, reporter, "d".repeat(1000));

        assertThat(jdbc.queryForList("SELECT description FROM reports ORDER BY id", String.class))
                .containsExactly(null, "d".repeat(1000));
    }
}
