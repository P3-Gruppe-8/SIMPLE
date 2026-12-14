package simple.dataaccess.jdbc;

import java.sql.*;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Optional;
import simple.dataaccess.config.DatabaseConnection;
import simple.dataaccess.dao.LoanableDAO;
import simple.dataaccess.jdbc.rowMapping.LoanableMap;
import simple.domain.exception.AffectedRowsException;
import simple.domain.exception.AlreadyExistsException;
import simple.domain.exception.DataAccessException;
import simple.domain.exception.LoanableOnLoanException;
import simple.domain.itemmanagement.Loanable;
import simple.domain.itemmanagement.LoanableLogEntry;
import simple.domain.itemmanagement.LoanableRegistration;

public class JdbcLoanableDAO implements LoanableDAO {

    public Optional<Loanable> findByBarcode(String barcode) {
        final String SQL = """
                SELECT loanables.*, descriptors.*
                FROM loanables
                JOIN descriptors ON descriptors.descriptor_id = loanables.descriptor_id
                WHERE loanables.loanable_barcode = ?
                  AND loanables.loanable_deleted IS NULL
                """;

        DatabaseConnection db = new DatabaseConnection();
        try (Connection connection = db.getDbConnection();
                PreparedStatement statement = connection.prepareStatement(SQL); ) {
            statement.setString(1, barcode);
            try (ResultSet result = statement.executeQuery(); ) {
                return result.next() ? Optional.of(LoanableMap.mapRow(result)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Failed to find loanable by barcode: Unresponsive database", e);
        }
    }

    public ArrayList<Loanable> findAllByDescriptor(int descriptorId) {
        final String SQL = """
                SELECT loanables.*, descriptors.*
                FROM loanables
                JOIN descriptors ON loanables.descriptor_id = descriptors.descriptor_id
                WHERE loanables.descriptor_id = ?
                AND loanables.loanable_deleted IS NULL
                ORDER BY unit_number
                """;

        ArrayList<Loanable> loanables = new ArrayList<>();

        DatabaseConnection db = new DatabaseConnection();
        try (Connection connection = db.getDbConnection();
                PreparedStatement statement = connection.prepareStatement(SQL); ) {
            statement.setInt(1, descriptorId);
            try (ResultSet result = statement.executeQuery(); ) {
                while (result.next()) {
                    loanables.add(LoanableMap.mapRow(result));
                }
            }
        } catch (SQLException e) {
            throw new DataAccessException("Failed to find loanables by descriptor id", e);
        }

        return loanables;
    }

    public LoanableLogEntry create(LoanableRegistration loanableRegistration, int unitNumber) {
        final String SQL = """
                INSERT INTO loanables
                (loanable_barcode, unit_number, loanable_info_field, descriptor_id)
                VALUES (?, ?, ?, ?)
                RETURNING *
                """;

        DatabaseConnection db = new DatabaseConnection();
        try (Connection connection = db.getDbConnection();
                PreparedStatement statement = connection.prepareStatement(SQL)) {

            statement.setString(1, loanableRegistration.barcode());
            statement.setInt(2, unitNumber);
            statement.setString(3, loanableRegistration.infoField());
            statement.setInt(4, loanableRegistration.descriptorId());

            try (ResultSet result = statement.executeQuery()) {
                result.next();
                return LoanableMap.mapLogRow(result);
            }
        } catch (SQLException e) {
            // 23505 code for unique constraint broken
            if ("23505".equals(e.getSQLState())) {
                throw new AlreadyExistsException("Unique constraint failed", e);
            }
            throw new DataAccessException("Failed to create loanable item", e);
        }
    }

    public LoanableLogEntry softDelete(int loanableId, int officeId) {
        final String SQL_ACTIVE_LOAN_EXISTS = """
                SELECT EXISTS (
                    SELECT 1
                    FROM loan_agreements
                    WHERE loanable_id = ?
                        AND actual_return_date IS NULL
                )
                """;

        final String SQL_DELETE_LOANABLE = """
                UPDATE loanables
                SET loanable_deleted = ?
                FROM descriptors
                WHERE loanables.descriptor_id = descriptors.descriptor_id
                    AND loanables.loanable_id = ?
                    AND loanables.loanable_deleted IS NULL
                    AND descriptors.office_id = ?
                    AND NOT EXISTS (
                        SELECT 1
                        FROM loan_agreements
                        WHERE loan_agreements.loanable_id = loanables.loanable_id
                            AND loan_agreements.actual_return_date IS NULL
                    )
                RETURNING *
                """;

        DatabaseConnection db = new DatabaseConnection();
        LoanableLogEntry loanable;

        try (Connection connection = db.getDbConnection()) {
            connection.setAutoCommit(false);
            try (PreparedStatement statement = connection.prepareStatement(SQL_DELETE_LOANABLE)) {
                statement.setObject(1, OffsetDateTime.now());
                statement.setInt(2, loanableId);
                statement.setInt(3, officeId);

                try (ResultSet result = statement.executeQuery()) {
                    if (!result.next()) {
                        if (hasActiveLoan(connection, SQL_ACTIVE_LOAN_EXISTS, loanableId)) {
                            throw new LoanableOnLoanException("Loanable has an active loan and cannot be deleted");
                        }
                        throw new AffectedRowsException("Could not reach and delete a loanable");
                    }

                    loanable = LoanableMap.mapLogRow(result);
                    if (result.next()) {
                        throw new AffectedRowsException("Deleted more then one loanable");
                    }
                    connection.commit();
                    return loanable;
                }

            } catch (SQLException | RuntimeException e) {
                connection.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Failed to soft delete loanable", e);
        }
    }

    // only asked after a refused delete, to tell the user why
    private boolean hasActiveLoan(Connection connection, String SQL, int loanableId) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(SQL)) {
            statement.setInt(1, loanableId);
            try (ResultSet result = statement.executeQuery()) {
                result.next();
                return result.getBoolean(1);
            }
        }
    }

    public int findQuantity(int loanableId, int officeId) {
        final String SQL = """
                SELECT descriptor_id
                FROM loanables
                WHERE loanable_id = ?
                """;

        int descriptorId;
        DatabaseConnection db = new DatabaseConnection();
        try (Connection connection = db.getDbConnection();
                PreparedStatement statement = connection.prepareStatement(SQL)) {
            statement.setInt(1, loanableId);

            try (ResultSet result = statement.executeQuery()) {
                if (!result.next()) {
                    return 0;
                }
                descriptorId = result.getInt("descriptor_id");
            }
        } catch (SQLException e) {
            throw new DataAccessException("Database error: Failed to count qunatity for loanable " + loanableId, e);
        }

        return findQuantityByDescriptor(descriptorId, officeId);
    }

    public int findQuantityByDescriptor(int descriptorId, int officeId) {
        final String SQL = """
                SELECT COUNT(*)
                FROM loanables
                JOIN descriptors ON loanables.descriptor_id = descriptors.descriptor_id
                WHERE loanables.descriptor_id = ?
                    AND loanables.loanable_deleted IS NULL
                    AND descriptors.office_id = ?
                    AND NOT EXISTS (
                        SELECT 1
                        FROM loan_agreements
                        WHERE loan_agreements.loanable_id = loanables.loanable_id
                            AND loan_agreements.actual_return_date IS NULL
                    )
                """;

        DatabaseConnection db = new DatabaseConnection();
        try (Connection connection = db.getDbConnection();
                PreparedStatement statement = connection.prepareStatement(SQL)) {
            statement.setInt(1, descriptorId);
            statement.setInt(2, officeId);

            try (ResultSet result = statement.executeQuery()) {
                result.next();
                return result.getInt(1);
            }
        } catch (SQLException e) {
            throw new DataAccessException("Database error: Failed to count quantity for descriptor " + descriptorId, e);
        }
    }
}
