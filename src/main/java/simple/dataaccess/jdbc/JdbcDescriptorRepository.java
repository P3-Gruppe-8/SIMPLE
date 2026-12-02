package simple.dataaccess.jdbc;

import java.sql.*;
import java.time.OffsetDateTime;
import java.util.Optional;
import simple.dataaccess.config.DatabaseConnection;
import simple.dataaccess.jdbc.rowMapping.DescriptorMap;
import simple.domain.exception.AffectedRowsException;
import simple.domain.exception.AlreadyExistsException;
import simple.domain.exception.DataAccessException;
import simple.domain.exception.NotFoundException;
import simple.domain.exception.QuantityException;
import simple.domain.itemmanagement.Descriptor;
import simple.domain.itemmanagement.LoanableDescriptorRegistration;
import simple.domain.repository.DescriptorRepository;

public class JdbcDescriptorRepository implements DescriptorRepository {

    @Override
    public Optional<Descriptor> changeQuantity(String barcode, int officeId, int delta) {
        DatabaseConnection db = new DatabaseConnection();
        Connection connection = db.newConnection(false);

        String sql = """
                UPDATE descriptors
                SET quantity = descriptors.quantity + ?
                FROM descriptor_barcodes
                WHERE descriptor_barcodes.descriptor_id = descriptors.descriptor_id
                  AND descriptor_barcodes.barcode_key = ?
                  AND descriptor_barcodes.office_id = ?
                  AND descriptors.is_loanable = false
                  AND descriptors.quantity IS NOT NULL
                  AND descriptors.descriptor_deleted IS NULL
                RETURNING descriptors.*
                """;

        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, delta);
            statement.setString(2, barcode);
            statement.setInt(3, officeId);

            try (ResultSet result = statement.executeQuery()) {
                if (result.next()) {
                    db.executeCommit(connection);
                    db.closeConnection(connection);
                    return Optional.of(DescriptorMap.mapRow(result));
                } else {
                    db.executeRollback(connection);
                    db.closeConnection(connection);
                    return Optional.empty();
                }
            }

        } catch (SQLException e) {
            if ("23514".equals(e.getSQLState())) {
                db.executeRollback(connection);
                db.closeConnection(connection);
                throw new QuantityException("Not enough in stock", e);
            }
            db.executeRollback(connection);
            db.closeConnection(connection);
            throw new DataAccessException("Failed to change descriptor quantity", e);
        }
    }

    @Override
    public Optional<Descriptor> findByBarcode(String barcode, int officeId) {
        DatabaseConnection db = new DatabaseConnection();
        Connection conn = db.newConnection(true);

        String sql = """
                SELECT descriptors.*
                FROM descriptors
                JOIN descriptor_barcodes
                    ON descriptors.descriptor_id = descriptor_barcodes.descriptor_id
                    AND descriptors.office_id = descriptor_barcodes.office_id
                WHERE descriptor_barcodes.barcode_key = ?
                    AND descriptor_barcodes.office_id = ?
                    AND descriptors.descriptor_deleted IS NULL
                """;

        try (PreparedStatement statement = conn.prepareStatement(sql);) {
            statement.setString(1, barcode);
            statement.setInt(2, officeId);
            try (ResultSet result = statement.executeQuery()) {
                Optional<Descriptor> descriptor = Optional.empty();
                if (result.next()) {
                    descriptor = Optional.of(DescriptorMap.mapRow(result));
                }
                db.closeConnection(conn);
                return descriptor;
            }
        } catch (SQLException e) {
            db.closeConnection(conn);
            throw new DataAccessException("Failed to find descriptor by barcode", e);
        }
    }

    public boolean softDelete(int descriptorId, int officeId) {
        DatabaseConnection db = new DatabaseConnection();
        Connection connection = db.newConnection(false);

        String sqlSoftDeleteDescriptor = """
                UPDATE descriptors
                SET descriptor_deleted = ?
                WHERE descriptor_id = ?
                    AND office_id = ?
                """;

        String sqlDeleteBarcodes = """
                DELETE FROM descriptor_barcodes
                WHERE descriptor_id = ?
                    AND office_id = ?
                """;

        String sqlSoftDeleteStockAlerts = """
                UPDATE stock_alerts
                SET stock_alert_deleted = ?
                WHERE descriptor_id = ?
                    AND stock_alert_deleted IS NULL
                """;

        try (PreparedStatement deleteDescriptor = connection.prepareStatement(sqlSoftDeleteDescriptor);
                PreparedStatement deleteBarcodes = connection.prepareStatement(sqlDeleteBarcodes);
                PreparedStatement deleteStockAlerts = connection.prepareStatement(sqlSoftDeleteStockAlerts)) {
            deleteDescriptor.setObject(1, OffsetDateTime.now());
            deleteDescriptor.setInt(2, descriptorId);
            deleteDescriptor.setInt(3, officeId);
            if (deleteDescriptor.executeUpdate() != 1) {
                db.executeRollback(connection);
                db.closeConnection(connection);
                throw new AffectedRowsException("Failed to delete descriptor: 0 or more than 1 row affected");
            }

            // Each descriptor can have 0 to many barcodes that can be deleted
            deleteBarcodes.setInt(1, descriptorId);
            deleteBarcodes.setInt(2, officeId);
            deleteBarcodes.executeUpdate();

            // Each descriptor only have one stock alert
            deleteStockAlerts.setObject(1, OffsetDateTime.now());
            deleteStockAlerts.setInt(2, descriptorId);
            if (deleteStockAlerts.executeUpdate() != 1) {
                db.executeRollback(connection);
                db.closeConnection(connection);
                throw new AffectedRowsException("Failed to delete stock alert: 0 or more than 1 row affected");
            }

            db.executeCommit(connection);
            db.closeConnection(connection);
            return true;
        } catch (SQLException e) {
            db.executeRollback(connection);
            db.closeConnection(connection);
            throw new DataAccessException("Failed to delete descriptor", e);
        }
    }

    public Descriptor createNewConsumableDescriptor(
            String descriptorName,
            boolean isLoanable,
            String infoField,
            int officeId,
            String barcode,
            String shelfName,
            int minQuantity) {

        DatabaseConnection db = new DatabaseConnection();

        try (Connection connection = db.newConnection(false)) {
            try {
                String sqlCreateDescriptor = """
                        INSERT INTO descriptors
                        (descriptor_name, is_loanable, quantity, descriptor_info_field, office_id)
                        VALUES (?, ?, 0, ?, ?)
                        RETURNING *
                        """;

                Descriptor descriptor;

                try (PreparedStatement statement = connection.prepareStatement(sqlCreateDescriptor)) {
                    statement.setString(1, descriptorName);
                    statement.setBoolean(2, isLoanable);
                    statement.setString(3, infoField);
                    statement.setInt(4, officeId);

                    try (ResultSet rs = statement.executeQuery()) {
                        if (!rs.next()) {
                            throw new SQLException("Unable to create descriptor: No descriptor ID returned");
                        }
                        descriptor = DescriptorMap.mapRow(rs);
                    }
                }

                String sqlAddBarcode = """
                        INSERT INTO descriptor_barcodes
                        (barcode_key, descriptor_id, office_id)
                        VALUES (?, ?, ?)
                        """;

                try (PreparedStatement statement = connection.prepareStatement(sqlAddBarcode)) {
                    statement.setString(1, barcode);
                    statement.setInt(2, descriptor.id());
                    statement.setInt(3, officeId);

                    if (statement.executeUpdate() != 1) {
                        throw new SQLException("Unable to create descriptor: Failed to add barcode");
                    }
                }

                String sqlAddShelf = """
                        INSERT INTO descriptor_shelves (descriptor_id, shelf_id)
                        SELECT ?, shelf_id
                        FROM shelves
                        WHERE shelf_name = ?
                          AND office_id = ?
                          AND shelf_deleted IS NULL
                        """;

                try (PreparedStatement statement = connection.prepareStatement(sqlAddShelf)) {
                    statement.setInt(1, descriptor.id());
                    statement.setString(2, shelfName);
                    statement.setInt(3, officeId);

                    if (statement.executeUpdate() != 1) {
                        db.executeRollback(connection);
                        throw new NotFoundException("No shelf named " + shelfName);
                    }
                }

                String sqlAddStockAlert = """
                        INSERT INTO stock_alerts (urgency, raised, muted, min_quantity, stock_alert_deleted, descriptor_id)
                        VALUES ('WARNING', ?, FALSE, ?, NULL, ?)
                        """;

                try (PreparedStatement statement = connection.prepareStatement(sqlAddStockAlert)) {

                    // Clear stock alert if minimum quantity is 0, else raise immediately when
                    // created
                    statement.setObject(1, minQuantity > 0 ? OffsetDateTime.now() : null);
                    statement.setInt(2, minQuantity);
                    statement.setInt(3, descriptor.id());

                    if (statement.executeUpdate() != 1) {
                        throw new SQLException("Unable to create descriptor: Failed to add stock alert");
                    }
                }

                db.executeCommit(connection);
                return descriptor;

            } catch (SQLException e) {
                db.executeRollback(connection);
                if ("23505".equals(e.getSQLState())) {
                    throw new AlreadyExistsException("An item type with this name or barcode already exists", e);
                }
                throw new DataAccessException("Unable to create descriptor: Failed to create descriptor", e);
            }
        } catch (SQLException e) {
            throw new DataAccessException("Unable to create descriptor: Failed to close connection", e);
        }
    }

    @Override
    public Descriptor createLoanableDescriptor(LoanableDescriptorRegistration registration, int officeId) {

        DatabaseConnection db = new DatabaseConnection();

        try (Connection connection = db.newConnection(false)) {
            try {
                final String SQL_CREATE_DESCRIPTOR = """
                        INSERT INTO descriptors
                        (descriptor_name, is_loanable, info_template, office_id)
                        VALUES (?, TRUE, ?, ?)
                        RETURNING *
                            """;

                Descriptor descriptor;

                try (PreparedStatement statement = connection.prepareStatement(SQL_CREATE_DESCRIPTOR)) {
                    statement.setString(1, registration.name());
                    statement.setString(2, registration.infoTemplate());
                    statement.setInt(3, officeId);

                    try (ResultSet resultSet = statement.executeQuery()) {
                        if (!resultSet.next()) {
                            throw new SQLException("Unable to create loanable descriptor: No descriptor ID returned");
                        }
                        descriptor = DescriptorMap.mapRow(resultSet);
                    }
                }

                final String SQL_ADD_STOCK_ALERT = """
                        INSERT INTO stock_alerts (urgency, raised, muted, min_quantity, stock_alert_deleted, descriptor_id)
                        VALUES ('WARNING', ?, FALSE, ?, NULL, ?)
                        """;

                try (PreparedStatement statement = connection.prepareStatement(SQL_ADD_STOCK_ALERT)) {

                    // Clear stock alert if minimum quantity is 0, else raise immediately when
                    // created
                    statement.setObject(1, registration.minQuantity() > 0 ? OffsetDateTime.now() : null);
                    statement.setInt(2, registration.minQuantity());
                    statement.setInt(3, descriptor.id());

                    if (statement.executeUpdate() != 1) {
                        throw new SQLException("Unable to create loanable descriptor: Failed to add stock alert");
                    }
                }

                db.executeCommit(connection);
                return descriptor;

            } catch (SQLException e) {
                db.executeRollback(connection);
                if ("23505".equals(e.getSQLState())) {
                    throw new AlreadyExistsException("An item type with this name already exists", e);
                }
                throw new DataAccessException("Failed to create loanable descriptor", e);
            }
        } catch (SQLException e) {
            throw new DataAccessException("Unable to create loanable descriptor: Failed to close connection", e);
        }
    }

    public boolean addBarcode(int descriptorId, String barcode, int officeId) {
        DatabaseConnection db = new DatabaseConnection();
        Connection conn = db.newConnection(false);

        String sql = """
                INSERT INTO descriptor_barcodes (barcode_key, descriptor_id, office_id)
                VALUES (?, ?, ?)
                """;
        try (PreparedStatement statement = conn.prepareStatement(sql);) {
            statement.setString(1, barcode);
            statement.setInt(2, descriptorId);
            statement.setInt(3, officeId);
            if (statement.executeUpdate() == 1) {
                db.executeCommit(conn);
                db.closeConnection(conn);
                return true;
            } else {
                db.executeRollback(conn);
                db.closeConnection(conn);
                throw new AffectedRowsException("Failed to add barcode to descriptor: 0 or more than 1 row affected");
            }
        } catch (SQLException e) {
            db.executeRollback(conn);
            db.closeConnection(conn);
            throw new DataAccessException("Failed to add barcode to descriptor", e);
        }
    }
}
