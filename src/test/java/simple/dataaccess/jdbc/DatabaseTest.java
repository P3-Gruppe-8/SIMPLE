package simple.dataaccess.jdbc;

import io.github.cdimascio.dotenv.Dotenv;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeEach;

public abstract class DatabaseTest {

    // Before each test, setup connection to test database, clean it, and migrate
    // the seed.
    // Also print test name before each test.
    @BeforeEach
    void resetDatabase() {
        Dotenv dotenv = Dotenv.configure().ignoreIfMissing().load();

        String url = dotenv.get("DB_URL");
        String username = dotenv.get("DB_USER");
        String password = dotenv.get("DB_PASSWORD");

        // Prevent accidental deletion of the main database.
        if (!"jdbc:postgresql://127.0.0.1:5433/dbs_test".equals(url)) {
            throw new IllegalStateException("Expected test database");
        }

        Flyway flyway = Flyway.configure()
                .dataSource(url, username, password)
                .cleanDisabled(false)
                .locations("classpath:db/migration", "classpath:db/test-seed")
                .load();

        flyway.clean();
        flyway.migrate();
    }
}
