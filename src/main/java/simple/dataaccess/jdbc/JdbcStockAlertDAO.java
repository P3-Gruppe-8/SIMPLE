package simple.dataaccess.jdbc;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Optional;
import simple.dataaccess.config.DatabaseConnection;
import simple.dataaccess.jdbc.rowMapping.StockAlertMap;
import simple.domain.alert.StockAlert;
import simple.domain.alert.StockAlertLogEntry;
import simple.domain.dao.StockAlertDAO;
import simple.domain.exception.AffectedRowsException;
import simple.domain.exception.DataAccessException;
import simple.domain.itemmanagement.Descriptor;

public class JdbcStockAlertDAO implements StockAlertDAO {

    @Override
    public ArrayList<StockAlert> getAllActive(int officeId) {
        final String SQL = """
                SELECT stock_alerts.*, descriptors.*
                FROM stock_alerts
                JOIN descriptors
                  ON stock_alerts.descriptor_id = descriptors.descriptor_id
                WHERE descriptors.office_id = ?
                  AND descriptors.descriptor_deleted IS NULL
                  AND stock_alerts.stock_alert_deleted IS NULL
                  AND stock_alerts.raised IS NOT NULL
                ORDER BY stock_alerts.urgency
                """;

        ArrayList<StockAlert> stockAlerts = new ArrayList<>();

        DatabaseConnection db = new DatabaseConnection();
        try (Connection connection = db.getDbConnection();
                PreparedStatement statement = connection.prepareStatement(SQL)) {
            statement.setInt(1, officeId);

            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    stockAlerts.add(StockAlertMap.mapRow(result));
                }
            }
        } catch (SQLException e) {
            throw new DataAccessException("Failed to load stock alerts for office " + officeId, e);
        }

        return stockAlerts;
    }

    // For consumable descriptors
    @Override
    public Optional<StockAlertLogEntry> raiseAlertIfNeeded(Descriptor descriptor) {
        final String SQL = """
                UPDATE stock_alerts
                SET raised = ?
                FROM descriptors
                WHERE stock_alerts.descriptor_id = descriptors.descriptor_id
                AND descriptors.descriptor_id = ?
                AND descriptors.descriptor_deleted IS NULL
                AND stock_alerts.stock_alert_deleted IS NULL
                AND stock_alerts.raised IS NULL
                AND descriptors.quantity < stock_alerts.min_quantity
                RETURNING *
                """;

        DatabaseConnection db = new DatabaseConnection();
        StockAlertLogEntry stockAlert;

        try (Connection connection = db.getDbConnection()) {
            connection.setAutoCommit(false);
            try (PreparedStatement statement = connection.prepareStatement(SQL)) {
                statement.setObject(1, OffsetDateTime.now());
                statement.setInt(2, descriptor.id());

                try (ResultSet result = statement.executeQuery()) {

                    if (!result.next()) {
                        return Optional.empty();
                    }

                    stockAlert = StockAlertMap.mapLogRow(result);

                    if (result.next()) {
                        throw new AffectedRowsException("Exptected 0 or 1 affected rows, bvu had more then 1");
                    }
                    connection.commit();
                    return Optional.of(stockAlert);
                }
            } catch (SQLException | RuntimeException e) {
                connection.rollback();
                throw e;
            }

        } catch (SQLException e) {
            throw new DataAccessException(
                    "Failed to raise stock alert for consumable descriptor: " + descriptor.name(), e);
        }
    }

    // For consumable descriptors
    @Override
    public Optional<StockAlertLogEntry> clearAlertIfNeeded(Descriptor descriptor) {

        final String SQL = """
                UPDATE stock_alerts
                SET raised = NULL
                FROM descriptors
                WHERE stock_alerts.descriptor_id = descriptors.descriptor_id
                AND descriptors.descriptor_id = ?
                AND descriptors.descriptor_deleted IS NULL
                AND stock_alerts.stock_alert_deleted IS NULL
                AND stock_alerts.raised IS NOT NULL
                AND descriptors.quantity >= stock_alerts.min_quantity
                RETURNING *
                """;

        DatabaseConnection db = new DatabaseConnection();
        StockAlertLogEntry stockAlert;

        try (Connection connection = db.getDbConnection()) {
            connection.setAutoCommit(false);
            try (PreparedStatement statement = connection.prepareStatement(SQL)) {
                statement.setInt(1, descriptor.id());

                try (ResultSet result = statement.executeQuery()) {

                    if (!result.next()) {
                        return Optional.empty();
                    }

                    stockAlert = StockAlertMap.mapLogRow(result);

                    if (result.next()) {
                        throw new AffectedRowsException("Exptected 0 or 1 affected rows, bvu had more then 1");
                    }
                    connection.commit();
                    return Optional.of(stockAlert);
                }
            } catch (SQLException | RuntimeException e) {
                connection.rollback();
                throw e;
            }

        } catch (SQLException e) {
            throw new DataAccessException(
                    "Failed to clear stock alert for consumable descriptor: " + descriptor.name(), e);
        }
    }

    // For loanable descriptors
    @Override
    public Optional<StockAlertLogEntry> raiseAlertIfNeeded(int loanableId, int quantityOnShelf, int officeId) {

        final String SQL = """
                    UPDATE stock_alerts
                SET raised = ?
                FROM loanables
                JOIN descriptors ON descriptors.descriptor_id = loanables.descriptor_id
                WHERE stock_alerts.descriptor_id = descriptors.descriptor_id
                  AND loanables.loanable_id = ?
                  AND descriptors.office_id = ?
                  AND descriptors.descriptor_deleted IS NULL
                  AND descriptors.is_loanable
                  AND stock_alerts.stock_alert_deleted IS NULL
                  AND stock_alerts.raised IS NULL
                  AND ? < stock_alerts.min_quantity
                RETURNING descriptors.descriptor_name, loanables.unit_number, stock_alerts.*;
                    """;

        String loanableDescription = "loanable ID " + loanableId;

        DatabaseConnection db = new DatabaseConnection();
        StockAlertLogEntry stockAlert;

        try (Connection connection = db.getDbConnection()) {
            connection.setAutoCommit(false);
            try {
                try (PreparedStatement statement = connection.prepareStatement(SQL)) {
                    statement.setObject(1, OffsetDateTime.now());
                    statement.setInt(2, loanableId);
                    statement.setInt(3, officeId);
                    statement.setInt(4, quantityOnShelf);

                    try (ResultSet result = statement.executeQuery()) {
                        if (result.next()) {
                            loanableDescription =
                                    result.getString("descriptor_name") + ", unit " + result.getInt("unit_number");
                            stockAlert = StockAlertMap.mapLogRow(result);
                            if (result.next()) {
                                throw new AffectedRowsException(
                                        "Expected 0 or 1 stock alerts to be updated, but more than one was updated.");
                            }
                        } else {
                            return Optional.empty();
                        }
                    }
                }
                connection.commit();
                return Optional.of(stockAlert);
            } catch (SQLException | RuntimeException e) {
                connection.rollback();
                throw e;
            }

        } catch (SQLException e) {
            throw new DataAccessException("Failed to raise stock alert for " + loanableDescription, e);
        }
    }

    // For loanable descriptors
    @Override
    public Optional<StockAlertLogEntry> clearAlertIfNeeded(int loanableId, int quantityOnShelf, int officeId) {
        final String SQL = """
                UPDATE stock_alerts
                SET raised = NULL
                FROM loanables
                JOIN descriptors ON descriptors.descriptor_id = loanables.descriptor_id
                WHERE stock_alerts.descriptor_id = descriptors.descriptor_id
                  AND loanables.loanable_id = ?
                  AND descriptors.office_id = ?
                  AND loanables.loanable_deleted IS NULL
                  AND descriptors.descriptor_deleted IS NULL
                  AND descriptors.is_loanable
                  AND stock_alerts.stock_alert_deleted IS NULL
                  AND stock_alerts.raised IS NOT NULL
                  AND ? >= stock_alerts.min_quantity
                RETURNING descriptors.descriptor_name, loanables.unit_number, stock_alerts.*;
                """;

        String loanableDescription = "loanable ID " + loanableId;

        DatabaseConnection db = new DatabaseConnection();
        StockAlertLogEntry stockAlert;

        try (Connection connection = db.getDbConnection()) {
            connection.setAutoCommit(false);
            try {
                try (PreparedStatement statement = connection.prepareStatement(SQL)) {
                    statement.setInt(1, loanableId);
                    statement.setInt(2, officeId);
                    statement.setInt(3, quantityOnShelf);

                    try (ResultSet result = statement.executeQuery()) {
                        if (result.next()) {
                            loanableDescription =
                                    result.getString("descriptor_name") + ", unit " + result.getInt("unit_number");

                            stockAlert = StockAlertMap.mapLogRow(result);
                            if (result.next()) {
                                throw new AffectedRowsException(
                                        "Expected 0 or 1 stock alerts to be cleared, but more than one was cleared.");
                            }
                        } else {
                            return Optional.empty();
                        }
                    }
                }
                connection.commit();
                return Optional.of(stockAlert);
            } catch (SQLException | RuntimeException e) {
                connection.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Failed to clear stock alert for " + loanableDescription, e);
        }
    }
}
