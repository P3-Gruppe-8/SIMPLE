package simple.dataaccess.jdbc;

import java.sql.*;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Optional;
import simple.dataaccess.config.DatabaseConnection;
import simple.dataaccess.jdbc.rowMapping.LoanAgreementMap;
import simple.dataaccess.repository.LoanAgreementRepository;
import simple.domain.exception.AffectedRowsException;
import simple.domain.exception.AlreadyExistsException;
import simple.domain.exception.DataAccessException;
import simple.domain.transactionmanagement.LoanAgreement;
import simple.domain.transactionmanagement.LoanAgreementLogEntry;
import simple.domain.transactionmanagement.LoanAgreementRegistration;

public class JdbcLoanAgreementRepository implements LoanAgreementRepository {
    public LoanAgreementLogEntry softDelete(String barcode) {

        DatabaseConnection db = new DatabaseConnection();
        try (Connection connection = db.getDbConnection()) {
            connection.setAutoCommit(false);
            try {
                OffsetDateTime timeReturned = OffsetDateTime.now();
                int loanId;
                LoanAgreementLogEntry loanAgreement;

                final String SQL_SOFT_DELETE_LOAN_AGREEMENT = """
                        UPDATE loan_agreements
                        SET actual_return_date = ?
                        FROM loanables
                        WHERE loan_agreements.loanable_id = loanables.loanable_id
                          AND loanables.loanable_barcode = ?
                          AND loanables.loanable_deleted IS NULL
                          AND loan_agreements.actual_return_date IS NULL
                        RETURNING *
                        """;

                try (PreparedStatement statement = connection.prepareStatement(SQL_SOFT_DELETE_LOAN_AGREEMENT)) {
                    statement.setObject(1, timeReturned);
                    statement.setString(2, barcode);

                    try (ResultSet result = statement.executeQuery()) {
                        if (!result.next()) {
                            throw new AffectedRowsException("Expected 1 row affected, but was 0");
                        }
                        loanAgreement = LoanAgreementMap.mapLogRow(result);
                        loanId = result.getInt("loan_id");
                        if (result.next()) {
                            throw new AffectedRowsException("Expected 1 row affected, but more than 1 matched");
                        }
                    }
                }

                final String SQL_SOFT_DELETE_LOAN_ALERTS = """
                        UPDATE loan_alerts
                        SET loan_alert_deleted = ?
                        WHERE loan_id = ?
                          AND loan_alert_deleted IS NULL
                        """;

                try (PreparedStatement statement = connection.prepareStatement(SQL_SOFT_DELETE_LOAN_ALERTS)) {
                    statement.setObject(1, timeReturned);
                    statement.setInt(2, loanId);
                    statement.executeUpdate();
                }

                connection.commit();
                return loanAgreement;
            } catch (SQLException | RuntimeException e) {
                connection.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Failed to delete loan agreement", e);
        }
    }

    public LoanAgreementLogEntry create(
            LoanAgreementRegistration loanAgreementRegistration, int loanableId, int lenderId) {

        DatabaseConnection db = new DatabaseConnection();
        try (Connection connection = db.getDbConnection()) {
            connection.setAutoCommit(false);
            try {

                final String SQL_CREATE_LOAN_AGREEMENT = """
                        INSERT INTO loan_agreements (loan_time, agreed_return_date, borrower, note, loanable_id, lender_id)
                        VALUES (?, ?, ?, ?, ?, ?)
                            RETURNING *
                            """;

                int loanId;
                LoanAgreementLogEntry loanAgreement;

                try (PreparedStatement statement = connection.prepareStatement(SQL_CREATE_LOAN_AGREEMENT)) {
                    statement.setObject(1, OffsetDateTime.now());
                    statement.setObject(2, loanAgreementRegistration.agreedReturnDate());
                    statement.setString(3, loanAgreementRegistration.borrower());
                    statement.setString(4, loanAgreementRegistration.note());
                    statement.setInt(5, loanableId);
                    statement.setInt(6, lenderId);

                    try (ResultSet result = statement.executeQuery()) {
                        if (!result.next()) {
                            throw new AffectedRowsException("Expected 1 loan agreement, but no loan ID was returned");
                        }
                        loanAgreement = LoanAgreementMap.mapLogRow(result);
                        loanId = result.getInt("loan_id");
                    }
                }

                final String SQL_ADD_LOAN_ALERT = """
                        INSERT INTO loan_alerts (urgency, raised, muted, loan_alert_deleted, loan_id)
                        VALUES ('WARNING', NULL, FALSE, NULL, ?)
                        """;

                try (PreparedStatement statement = connection.prepareStatement(SQL_ADD_LOAN_ALERT)) {
                    statement.setInt(1, loanId);
                    statement.executeUpdate();
                }

                connection.commit();
                return loanAgreement;
            } catch (SQLException | RuntimeException e) {
                connection.rollback();
                throw e;
            }
        } catch (SQLException e) {
            if ("23505".equals(e.getSQLState())) {
                throw new AlreadyExistsException("Failed to create loan agreement: Loanable already on loan", e);
            }
            throw new DataAccessException("Failed to create loan agreement", e);
        }
    }

    public void changeReturnDate(OffsetDateTime newDate, int loanAgreementId) {

        final String SQL = """
                UPDATE loan_agreements
                SET agreed_return_date = ?
                WHERE loan_id = ?
                AND actual_return_date IS NULL
                """;

        DatabaseConnection db = new DatabaseConnection();
        try (Connection connection = db.getDbConnection()) {
            connection.setAutoCommit(false);
            try (PreparedStatement statement = connection.prepareStatement(SQL)) {
                statement.setObject(1, newDate);
                statement.setInt(2, loanAgreementId);

                int rowsAffected = statement.executeUpdate();

                if (rowsAffected != 1) {
                    throw new AffectedRowsException("Expected 1 row affected, but was " + rowsAffected);
                }

                connection.commit();
            } catch (SQLException | RuntimeException e) {
                connection.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Failed to change return date", e);
        }
    }

    public ArrayList<LoanAgreement> findAll(int officeId) {

        ArrayList<LoanAgreement> loanAgreements = new ArrayList<LoanAgreement>();

        final String SQL = """
                SELECT loan_agreements.*, loanables.*, descriptors.*, it_staffs.*
                FROM loan_agreements
                JOIN loanables ON loan_agreements.loanable_id = loanables.loanable_id
                JOIN descriptors ON loanables.descriptor_id = descriptors.descriptor_id
                JOIN it_staffs ON loan_agreements.lender_id = it_staffs.it_staff_id
                WHERE loan_agreements.actual_return_date IS NULL
                AND descriptors.office_id = ?
                """;

        DatabaseConnection db = new DatabaseConnection();
        try (Connection connection = db.getDbConnection();
                PreparedStatement statement = connection.prepareStatement(SQL)) {
            statement.setInt(1, officeId);

            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    loanAgreements.add(LoanAgreementMap.mapRow(result));
                }
            }
        } catch (SQLException e) {
            throw new DataAccessException(
                    "Database error: Failed to retrieve loan agreements for office " + officeId, e);
        }
        return loanAgreements;
    }

    public Optional<LoanAgreement> findActiveByBarcode(String barcode, int officeId) {
        final String SQL = """
                SELECT loan_agreements.*, loanables.*, descriptors.*, it_staffs.*
                FROM loan_agreements
                JOIN loanables ON loan_agreements.loanable_id = loanables.loanable_id
                JOIN descriptors ON loanables.descriptor_id = descriptors.descriptor_id
                JOIN it_staffs ON loan_agreements.lender_id = it_staffs.it_staff_id
                WHERE loan_agreements.actual_return_date IS NULL
                AND loanables.loanable_barcode = ?
                AND descriptors.office_id = ?
                """;

        DatabaseConnection db = new DatabaseConnection();
        try (Connection connection = db.getDbConnection();
                PreparedStatement statement = connection.prepareStatement(SQL)) {
            statement.setString(1, barcode);
            statement.setInt(2, officeId);

            try (ResultSet result = statement.executeQuery()) {
                return result.next() ? Optional.of(LoanAgreementMap.mapRow(result)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DataAccessException(
                    "Database error: Failed to retrieve loan agreement for office " + officeId, e);
        }
    }

    public Optional<LoanAgreement> findById(int loanAgreementId) {
        final String SQL = """
                SELECT loan_agreements.*, loanables.*, descriptors.*, it_staffs.*
                FROM loan_agreements
                JOIN loanables ON loan_agreements.loanable_id = loanables.loanable_id
                JOIN descriptors ON loanables.descriptor_id = descriptors.descriptor_id
                JOIN it_staffs ON loan_agreements.lender_id = it_staffs.it_staff_id
                WHERE loan_agreements.loan_id = ?
                """;

        DatabaseConnection db = new DatabaseConnection();
        try (Connection connection = db.getDbConnection();
                PreparedStatement statement = connection.prepareStatement(SQL)) {
            statement.setInt(1, loanAgreementId);

            try (ResultSet result = statement.executeQuery()) {
                return result.next() ? Optional.of(LoanAgreementMap.mapRow(result)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Failed to find loan agreement " + loanAgreementId, e);
        }
    }
}
