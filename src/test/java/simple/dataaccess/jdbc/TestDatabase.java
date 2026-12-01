package simple.dataaccess.jdbc;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import org.flywaydb.core.Flyway;
import simple.dataaccess.config.Databaseconnection;

/** Prepares the test database and inserts rows for the tests to work on. */
class TestDatabase {

    private static final String TEST_DATABASE_NAME = "simple_test";
    private static boolean migrated = false;

    public static void reset() throws SQLException {
        try (Connection connection = connect()) {
            requireTestDatabase(connection);
            if (!migrated) {
                migrate();
                migrated = true;
            }
            // every other table refers to offices, directly or indirectly
            connection.createStatement().execute("TRUNCATE offices RESTART IDENTITY CASCADE");
        }
    }

    public static Connection connect() {
        try {
            return new Databaseconnection().getDbConnection();
        } catch (SQLException e) {
            throw new IllegalStateException(
                    "No test database. Start it with: docker compose -f compose.test.yaml up -d --wait", e);
        }
    }

    // a developer's own database must never be wiped
    private static void requireTestDatabase(Connection connection) throws SQLException {
        String name = connection.getCatalog();
        if (!name.equals(TEST_DATABASE_NAME)) {
            throw new IllegalStateException("Refusing to run against the database " + name);
        }
    }

    private static void migrate() {
        Flyway flyway = Flyway.configure()
                .dataSource(System.getenv("DB_URL"), System.getenv("DB_USER"), System.getenv("DB_PASSWORD"))
                .cleanDisabled(false)
                .load();
        flyway.clean();
        flyway.migrate();
    }

    public static int addOffice(String name) throws SQLException {
        return queryInt("INSERT INTO offices (office_address, office_name) VALUES ('', ?) RETURNING office_id", name);
    }

    public static int addStaff(String username, int officeId) throws SQLException {
        return queryInt(
                "INSERT INTO it_staffs (username, first_name, last_name, office_id) VALUES (?, '', '', ?)"
                        + " RETURNING it_staff_id",
                username,
                officeId);
    }

    public static int addLoanableDescriptor(String name, int officeId) throws SQLException {
        return queryInt(
                "INSERT INTO descriptors (descriptor_name, is_loanable, office_id) VALUES (?, TRUE, ?)"
                        + " RETURNING descriptor_id",
                name,
                officeId);
    }

    public static int addConsumable(String name, String barcode, int quantity, int officeId) throws SQLException {
        int descriptorId = queryInt(
                "INSERT INTO descriptors (descriptor_name, is_loanable, quantity, office_id) VALUES (?, FALSE, ?, ?)"
                        + " RETURNING descriptor_id",
                name,
                quantity,
                officeId);
        queryInt(
                "INSERT INTO descriptor_barcodes (barcode_key, descriptor_id, office_id) VALUES (?, ?, ?)"
                        + " RETURNING barcode_id",
                barcode,
                descriptorId,
                officeId);
        return descriptorId;
    }

    public static int addLoanable(String barcode, int unitNumber, int descriptorId) throws SQLException {
        return queryInt(
                "INSERT INTO loanables (loanable_barcode, unit_number, descriptor_id) VALUES (?, ?, ?)"
                        + " RETURNING loanable_id",
                barcode,
                unitNumber,
                descriptorId);
    }

    /** Adds a loan that started ten days ago. */
    public static int addLoan(int loanableId, int lenderId, OffsetDateTime returnDate) throws SQLException {
        return queryInt(
                "INSERT INTO loan_agreements (loan_time, agreed_return_date, borrower, loanable_id, lender_id)"
                        + " VALUES (now() - INTERVAL '10 days', ?, 'maan', ?, ?) RETURNING loan_id",
                returnDate,
                loanableId,
                lenderId);
    }

    /** Runs a statement that returns one number, e.g. a count or a new row's id. */
    public static int queryInt(String sql, Object... values) throws SQLException {
        try (Connection connection = connect();
                PreparedStatement statement = connection.prepareStatement(sql)) {
            for (int i = 0; i < values.length; i++) {
                statement.setObject(i + 1, values[i]);
            }
            try (ResultSet result = statement.executeQuery()) {
                result.next();
                return result.getInt(1);
            }
        }
    }
}
