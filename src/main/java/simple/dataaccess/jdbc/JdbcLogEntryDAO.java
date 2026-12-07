package simple.dataaccess.jdbc;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import simple.dataaccess.config.DatabaseConnection;
import simple.dataaccess.jdbc.rowMapping.LogEntryViewMap;
import simple.domain.dao.LogEntryDAO;
import simple.domain.exception.DataAccessException;
import simple.domain.logging.LogEntry;
import simple.domain.logging.LogEntryFilter;
import simple.domain.logging.LogEntryView;

public class JdbcLogEntryDAO implements LogEntryDAO {

    @Override
    public void insert(LogEntry entry) {
        final String SQL = """
                INSERT INTO log_entries (
                    entry_type, entry_time, office_id, it_staff_id,
                    descriptor_id, quantity_delta, loanable_id, loan_id, stock_alert_id,
                    loan_alert_id, inactivity_alert_id, borrower, info)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """;

        DatabaseConnection db = new DatabaseConnection();
        try (Connection connection = db.getDbConnection();
                PreparedStatement statement = connection.prepareStatement(SQL)) {
            statement.setString(1, entry.getType().name());
            statement.setObject(2, OffsetDateTime.now());
            statement.setInt(3, entry.getOfficeId());
            statement.setObject(4, entry.getItStaffId(), Types.INTEGER);
            statement.setObject(5, entry.getDescriptorId(), Types.INTEGER);
            statement.setObject(6, entry.getQuantity(), Types.INTEGER);
            statement.setObject(7, entry.getLoanableId(), Types.INTEGER);
            statement.setObject(8, entry.getLoanId(), Types.INTEGER);
            statement.setObject(9, entry.getStockAlertId(), Types.INTEGER);
            statement.setObject(10, entry.getLoanAlertId(), Types.INTEGER);
            statement.setObject(11, entry.getInactivityAlertId(), Types.INTEGER);
            statement.setString(12, entry.getBorrower());
            statement.setString(13, entry.getInfo());
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Failed to write log entry", e);
        }
    }

    @Override
    public ArrayList<LogEntryView> find(LogEntryFilter filter, int limit, int offset) {
        final String SQL = """
                SELECT log_entries.entry_id,
                       log_entries.entry_type,
                       log_entries.entry_time,
                       log_entries.quantity_delta,
                       -- the loan's borrower if the entry didn't store one itself
                       COALESCE(log_entries.borrower, loan_agreements.borrower) AS borrower,
                       log_entries.info,
                       it_staffs.username AS staff_username,
                       descriptors.descriptor_name,
                       loanables.unit_number,
                       loanables.loanable_barcode,
                       loan_agreements.agreed_return_date,
                       loan_agreements.actual_return_date,
                       lenders.username AS lender_username,
                       stock_alerts.min_quantity AS stock_alert_min_quantity,
                       COALESCE(stock_alerts.urgency, loan_alerts.urgency) AS alert_urgency
                FROM log_entries
                LEFT JOIN it_staffs
                  ON it_staffs.it_staff_id = log_entries.it_staff_id
                LEFT JOIN loan_agreements
                  ON loan_agreements.loan_id = log_entries.loan_id
                -- Some loan entries only store the loan, so fall back to the loan's loanable,
                -- and to the loanable's descriptor, so the item can still be shown.
                LEFT JOIN loanables
                  ON loanables.loanable_id = COALESCE(log_entries.loanable_id, loan_agreements.loanable_id)
                LEFT JOIN descriptors
                  ON descriptors.descriptor_id = COALESCE(log_entries.descriptor_id, loanables.descriptor_id)
                -- Second join on it_staffs for the lender of the loan, so it needs its own name.
                LEFT JOIN it_staffs AS lenders
                  ON lenders.it_staff_id = loan_agreements.lender_id
                LEFT JOIN stock_alerts
                  ON stock_alerts.stock_alert_id = log_entries.stock_alert_id
                LEFT JOIN loan_alerts
                  ON loan_alerts.loan_alert_id = log_entries.loan_alert_id
                WHERE log_entries.office_id = ?
                  AND (? = '' OR log_entries.entry_type = ?)
                  -- the search text appears somewhere in the entry; strpos, unlike LIKE, has no wildcards
                  AND strpos(
                        lower(concat_ws(' ',
                            descriptors.descriptor_name,
                            loanables.loanable_barcode,
                            COALESCE(log_entries.borrower, loan_agreements.borrower),
                            log_entries.info,
                            it_staffs.username,
                            lenders.username)),
                        lower(?)) > 0
                ORDER BY log_entries.entry_time DESC, log_entries.entry_id DESC
                LIMIT ? OFFSET ?
                """;

        String type = filter.type() == null ? "" : filter.type().name();
        ArrayList<LogEntryView> entries = new ArrayList<>();

        DatabaseConnection db = new DatabaseConnection();
        try (Connection connection = db.getDbConnection();
                PreparedStatement statement = connection.prepareStatement(SQL)) {
            statement.setInt(1, filter.officeId());
            statement.setString(2, type);
            statement.setString(3, type);
            statement.setString(4, filter.search());
            statement.setInt(5, limit);
            statement.setInt(6, offset);

            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    entries.add(LogEntryViewMap.mapRow(result));
                }
            }
        } catch (SQLException e) {
            throw new DataAccessException("Failed to load log entries for office " + filter.officeId(), e);
        }

        return entries;
    }
}
