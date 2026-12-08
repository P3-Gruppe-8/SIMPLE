package simple.dataaccess.jdbc;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Types;
import java.time.OffsetDateTime;
import simple.dataaccess.config.DatabaseConnection;
import simple.domain.dao.LogEntryDAO;
import simple.domain.exception.DataAccessException;
import simple.domain.logging.LogEntry;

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
}
