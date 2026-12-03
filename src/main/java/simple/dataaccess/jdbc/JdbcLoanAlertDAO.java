package simple.dataaccess.jdbc;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Optional;
import simple.dataaccess.config.DatabaseConnection;
import simple.dataaccess.jdbc.rowMapping.LoanAlertMap;
import simple.domain.alert.LoanAlert;
import simple.domain.alert.LoanAlertLogEntry;
import simple.domain.dao.LoanAlertDAO;
import simple.domain.exception.AffectedRowsException;
import simple.domain.exception.DataAccessException;

public class JdbcLoanAlertDAO implements LoanAlertDAO {

    @Override
    public ArrayList<LoanAlert> getActiveAlerts(int officeId) {
        final String SQL = """
                SELECT loan_alerts.*, loan_agreements.*, loanables.*, descriptors.*, it_staffs.username AS lender
                FROM loan_alerts
                JOIN loan_agreements
                  ON loan_alerts.loan_id = loan_agreements.loan_id
                JOIN it_staffs
                  ON loan_agreements.lender_id = it_staffs.it_staff_id
                JOIN loanables
                  ON loan_agreements.loanable_id = loanables.loanable_id
                JOIN descriptors
                  ON loanables.descriptor_id = descriptors.descriptor_id
                WHERE descriptors.office_id = ?
                  AND descriptors.descriptor_deleted IS NULL
                  AND loanables.loanable_deleted IS NULL
                  AND loan_alerts.loan_alert_deleted IS NULL
                  AND loan_alerts.raised IS NOT NULL
                  AND loan_agreements.actual_return_date IS NULL
                  AND loan_agreements.agreed_return_date < CURRENT_TIMESTAMP
                ORDER BY loan_alerts.urgency
                """;

        ArrayList<LoanAlert> loanAlerts = new ArrayList<>();

        DatabaseConnection db = new DatabaseConnection();
        try (Connection connection = db.getDbConnection();
                PreparedStatement statement = connection.prepareStatement(SQL)) {
            statement.setInt(1, officeId);

            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    loanAlerts.add(LoanAlertMap.mapRow(result));
                }
            }
        } catch (SQLException e) {
            throw new DataAccessException("Failed to load loan alerts for office " + officeId, e);
        }

        return loanAlerts;
    }

    @Override
    public ArrayList<LoanAlert> raiseAlertsIfNeeded(int officeId) {

        final String SQL = """
                UPDATE loan_alerts
                SET raised = ?
                FROM loan_agreements
                JOIN loanables ON loan_agreements.loanable_id = loanables.loanable_id
                JOIN descriptors ON loanables.descriptor_id = descriptors.descriptor_id
                WHERE loan_alerts.loan_id = loan_agreements.loan_id
                  AND descriptors.office_id = ?
                  AND descriptors.descriptor_deleted IS NULL
                  AND loanables.loanable_deleted IS NULL
                  AND loan_agreements.actual_return_date IS NULL
                  AND loan_agreements.agreed_return_date < ?
                  AND loan_alerts.loan_alert_deleted IS NULL
                  AND loan_alerts.raised IS NULL
                  RETURNING *
                """;

        DatabaseConnection db = new DatabaseConnection();
        ArrayList<LoanAlert> loanAlerts = new ArrayList<>();

        try (Connection connection = db.getDbConnection();
                PreparedStatement statement = connection.prepareStatement(SQL)) {
            OffsetDateTime currentTime = OffsetDateTime.now();
            statement.setObject(1, currentTime);
            statement.setInt(2, officeId);
            statement.setObject(3, currentTime);

            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    loanAlerts.add(LoanAlertMap.mapRow(result));
                }
            }

        } catch (SQLException e) {
            throw new DataAccessException("Failed to raise loan alerts for office " + officeId, e);
        }

        return loanAlerts;
    }

    public Optional<LoanAlertLogEntry> clearAlertIfNeeded(int loanAgreementId) {

        final String SQL = """
                UPDATE loan_alerts
                SET raised = NULL
                FROM loan_agreements
                WHERE loan_alerts.loan_id = loan_agreements.loan_id
                  AND loan_alerts.loan_id = ?
                  AND loan_alerts.loan_alert_deleted IS NULL
                  AND loan_alerts.raised IS NOT NULL
                  AND (loan_agreements.actual_return_date IS NOT NULL
                    OR loan_agreements.agreed_return_date >= ?)
                RETURNING *
                """;

        DatabaseConnection db = new DatabaseConnection();
        LoanAlertLogEntry loanAlert;

        try (Connection connection = db.getDbConnection()) {
            connection.setAutoCommit(false);
            try (PreparedStatement statement = connection.prepareStatement(SQL)) {
                statement.setInt(1, loanAgreementId);
                statement.setObject(2, OffsetDateTime.now());
                try (ResultSet result = statement.executeQuery()) {
                    if (!result.next()) {
                        connection.rollback();
                        return Optional.empty();
                    }
                    loanAlert = LoanAlertMap.mapLogRow(result);

                    if (result.next()) {
                        throw new AffectedRowsException(
                                "Could not make log entry of loanAlert cleared, too many outputs");
                    }

                    connection.commit();
                    return Optional.of(loanAlert);
                }
            } catch (SQLException | RuntimeException e) {
                connection.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Failed to clear loan alert", e);
        }
    }
}
