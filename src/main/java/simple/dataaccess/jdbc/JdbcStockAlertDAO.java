package simple.dataaccess.jdbc;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import simple.dataaccess.config.Databaseconnection;
import simple.dataaccess.jdbc.rowMapping.StockAlertMap;
import simple.domain.alert.StockAlert;
import simple.domain.dao.StockAlertDAO;
import simple.domain.exception.AffectedRowsException;
import simple.domain.exception.DataAccessException;
import simple.domain.itemmanagement.Descriptor;
import simple.domain.itemmanagement.Loanable;

public class JdbcStockAlertDAO implements StockAlertDAO {

    @Override
    public ArrayList<StockAlert> getAllActive(int officeId) {
        String sql = """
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

        try (Connection connection = new Databaseconnection().getDbConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {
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
    public void raiseConsumableAlertIfNeeded(Descriptor descriptor) {
        String sql = """
                UPDATE stock_alerts
                SET raised = ?
                FROM descriptors
                WHERE stock_alerts.descriptor_id = descriptors.descriptor_id
                AND descriptors.descriptor_id = ?
                AND descriptors.descriptor_deleted IS NULL
                AND stock_alerts.stock_alert_deleted IS NULL
                AND stock_alerts.raised IS NULL
                AND descriptors.quantity <= stock_alerts.min_quantity;
                """;

        Databaseconnection db = new Databaseconnection();
        try (Connection connection = db.getDbConnection()) {
            connection.setAutoCommit(false);
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setObject(1, OffsetDateTime.now());
                statement.setInt(2, descriptor.id());

                int rowsAffected = statement.executeUpdate();

                if (rowsAffected > 1) {
                    throw new AffectedRowsException("Exptected 0 or 1 affected rows, but was " + rowsAffected);
                }
                connection.commit();
            } catch (SQLException | RuntimeException e) {
                connection.rollback();
                throw e;
            }

        } catch (SQLException e) {
            throw new DataAccessException("Failed to raise stock alert for consumable descriptor: " + descriptor.name(), e);
        }
    }

    // For consumable descriptors
    @Override
    public void clearConsumableAlertIfNeeded(Descriptor descriptor) {

        String sql = """
                UPDATE stock_alerts
                SET raised = NULL
                FROM descriptors
                WHERE stock_alerts.descriptor_id = descriptors.descriptor_id
                AND descriptors.descriptor_id = ?
                AND descriptors.descriptor_deleted IS NULL
                AND stock_alerts.stock_alert_deleted IS NULL
                AND stock_alerts.raised IS NOT NULL
                AND descriptors.quantity > stock_alerts.min_quantity
                """;

        Databaseconnection db = new Databaseconnection();
        try (Connection connection = db.getDbConnection()) {
            connection.setAutoCommit(false);
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setInt(1, descriptor.id());

                int rowsAffected = statement.executeUpdate();

                if (rowsAffected > 1) {
                    throw new AffectedRowsException("Exptected 0 or 1 affected rows, but was " + rowsAffected);
                }
                connection.commit();
            } catch (SQLException | RuntimeException e) {
                connection.rollback();
                throw e;
            }

        } catch (SQLException e) {
            throw new DataAccessException("Failed to clear stock alert for consumable descriptor: " + descriptor.name(), e);
        }
    }

    // For consumable descriptors
    @Override
    public void raiseLoanableAlertIfNeeded(Loanable loanable, int quantityOnShelf) {
        String sql = """
                UPDATE stock_alerts
                SET raised = ?
                FROM descriptors
                WHERE stock_alerts.descriptor_id = descriptors.descriptor_id
                AND descriptors.descriptor_id = ?
                AND descriptors.descriptor_deleted IS NULL
                AND stock_alerts.stock_alert_deleted IS NULL
                AND stock_alerts.raised IS NULL
                AND descriptors.quantity <= stock_alerts.min_quantity;
                """;

        Databaseconnection db = new Databaseconnection();
        try (Connection connection = db.getDbConnection()) {
            connection.setAutoCommit(false);
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setObject(1, OffsetDateTime.now());
                // statement.setInt(2, descriptor.id());

                int rowsAffected = statement.executeUpdate();

                if (rowsAffected > 1) {
                    throw new AffectedRowsException("Exptected 0 or 1 affected rows, but was " + rowsAffected);
                }
                connection.commit();
            } catch (SQLException | RuntimeException e) {
                connection.rollback();
                throw e;
            }

        } catch (SQLException e) {
            // throw new DataAccessException("Failed to raise stock alert for consumable descriptor: " + descriptor.name(),
            //         e);
        }
    }

    // For consumable descriptors
    @Override
    public void clearLoanableAlertIfNeeded(Loanable loanable, int quantityOnShelf) {

        String sql = """
                UPDATE stock_alerts
                SET raised = NULL
                FROM descriptors
                WHERE stock_alerts.descriptor_id = descriptors.descriptor_id
                AND descriptors.descriptor_id = ?
                AND descriptors.descriptor_deleted IS NULL
                AND stock_alerts.stock_alert_deleted IS NULL
                AND stock_alerts.raised IS NOT NULL
                AND descriptors.quantity > stock_alerts.min_quantity
                """;

        Databaseconnection db = new Databaseconnection();
        try (Connection connection = db.getDbConnection()) {
            connection.setAutoCommit(false);
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                // statement.setInt(1, descriptor.id());

                int rowsAffected = statement.executeUpdate();

                if (rowsAffected > 1) {
                    throw new AffectedRowsException("Exptected 0 or 1 affected rows, but was " + rowsAffected);
                }
                connection.commit();
            } catch (SQLException | RuntimeException e) {
                connection.rollback();
                throw e;
            }

        } catch (SQLException e) {
            // throw new DataAccessException("Failed to clear stock alert for consumable descriptor: " + descriptor.name(),
            //         e);
        }
    }
}
