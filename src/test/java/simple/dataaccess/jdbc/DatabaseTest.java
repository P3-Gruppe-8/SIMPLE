package simple.dataaccess.jdbc;

import java.sql.SQLException;
import org.junit.jupiter.api.BeforeEach;

/** Gives each integration test an empty database with two offices. */
abstract class DatabaseTest {

    protected int aalborg;
    protected int aarhus;

    @BeforeEach
    void resetDatabase() throws SQLException {
        TestDatabase.reset();
        aalborg = TestDatabase.addOffice("Aalborg");
        aarhus = TestDatabase.addOffice("Aarhus");
    }
}
