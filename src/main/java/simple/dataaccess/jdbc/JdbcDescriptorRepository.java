package simple.dataaccess.jdbc;

import java.sql.*;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import simple.dataaccess.config.DatabaseConnection;
import simple.dataaccess.jdbc.rowMapping.DescriptorMap;
import simple.dataaccess.repository.DescriptorRepository;
import simple.domain.exception.ActiveLoanException;
import simple.domain.exception.AffectedRowsException;
import simple.domain.exception.AlreadyExistsException;
import simple.domain.exception.DataAccessException;
import simple.domain.exception.LastBarcodeException;
import simple.domain.exception.QuantityException;
import simple.domain.itemmanagement.ConsumableRegistration;
import simple.domain.itemmanagement.Descriptor;
import simple.domain.itemmanagement.LoanableDescriptorRegistration;

public class JdbcDescriptorRepository implements DescriptorRepository {

    @Override
    public Optional<Descriptor> changeQuantity(String barcode, int officeId, int delta) {
        DatabaseConnection db = new DatabaseConnection();
        try (Connection connection = db.getDbConnection()) {
            connection.setAutoCommit(false);
            final String SQL = """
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

            try (PreparedStatement statement = connection.prepareStatement(SQL)) {
                statement.setInt(1, delta);
                statement.setString(2, barcode);
                statement.setInt(3, officeId);

                try (ResultSet result = statement.executeQuery()) {
                    if (result.next()) {
                        connection.commit();
                        return Optional.of(DescriptorMap.mapRow(result));
                    } else {
                        connection.rollback();
                        return Optional.empty();
                    }
                }

            } catch (SQLException e) {
                connection.rollback();
                if ("23514".equals(e.getSQLState())) {
                    throw new QuantityException("Failed to change quantity: Not enough in stock", e);
                }
                throw new DataAccessException("Failed to change quantity", e);
            }
        } catch (SQLException e) {
            throw new DataAccessException("Failed to change quantity: Failed to initialize/hold connection", e);
        }
    }

    @Override
    public Optional<Descriptor> findByBarcode(String barcode, int officeId) {
        DatabaseConnection db = new DatabaseConnection();
        try (Connection connection = db.getDbConnection()) {
            final String SQL = """
                    SELECT descriptors.*
                    FROM descriptors
                    JOIN descriptor_barcodes
                        ON descriptors.descriptor_id = descriptor_barcodes.descriptor_id
                        AND descriptors.office_id = descriptor_barcodes.office_id
                    WHERE descriptor_barcodes.barcode_key = ?
                        AND descriptor_barcodes.office_id = ?
                        AND descriptors.descriptor_deleted IS NULL
                    """;

            try (PreparedStatement statement = connection.prepareStatement(SQL); ) {
                statement.setString(1, barcode);
                statement.setInt(2, officeId);
                try (ResultSet result = statement.executeQuery()) {
                    Optional<Descriptor> descriptor = Optional.empty();
                    if (result.next()) {
                        descriptor = Optional.of(DescriptorMap.mapRow(result));
                    }
                    return descriptor;
                }
            } catch (SQLException e) {
                throw new DataAccessException("Failed to find descriptor by barcode", e);
            }
        } catch (SQLException e) {
            throw new DataAccessException(
                    "Failed to find descriptor by barcode: Failed to initialize/hold connection", e);
        }
    }

    @Override
    public List<String> findBarcodes(int descriptorId, int officeId) {
        DatabaseConnection db = new DatabaseConnection();
        try (Connection connection = db.getDbConnection()) {
            final String SQL = """
                    SELECT barcode_key
                    FROM descriptor_barcodes
                    WHERE descriptor_id = ?
                        AND office_id = ?
                    ORDER BY barcode_id
                    """;

            try (PreparedStatement statement = connection.prepareStatement(SQL)) {
                statement.setInt(1, descriptorId);
                statement.setInt(2, officeId);
                try (ResultSet result = statement.executeQuery()) {
                    List<String> barcodes = new ArrayList<>();
                    while (result.next()) {
                        barcodes.add(result.getString("barcode_key"));
                    }
                    return barcodes;
                }
            } catch (SQLException e) {
                throw new DataAccessException("Failed to find barcodes of descriptor", e);
            }
        } catch (SQLException e) {
            throw new DataAccessException(
                    "Failed to find barcodes of descriptor: Failed to initialize/hold connection", e);
        }
    }

    public boolean softDelete(int descriptorId, int officeId) {
        DatabaseConnection db = new DatabaseConnection();
        try (Connection connection = db.getDbConnection()) {
            connection.setAutoCommit(false);
            final String SQL_SOFT_DELETE_DESCRIPTOR = """
                    UPDATE descriptors
                    SET descriptor_deleted = ?
                    WHERE descriptor_id = ?
                        AND office_id = ?
                        AND descriptor_deleted IS NULL
                    """;

            final String SQL_SOFT_DELETE_BARCODES = """
                    DELETE FROM descriptor_barcodes
                    WHERE descriptor_id = ?
                        AND office_id = ?
                    """;

            final String SQL_SOFT_DELETE_STOCK_ALERT = """
                    UPDATE stock_alerts
                    SET stock_alert_deleted = ?
                    WHERE descriptor_id = ?
                        AND stock_alert_deleted IS NULL
                    """;

            try (PreparedStatement deleteDescriptor = connection.prepareStatement(SQL_SOFT_DELETE_DESCRIPTOR);
                    PreparedStatement deleteBarcodes = connection.prepareStatement(SQL_SOFT_DELETE_BARCODES);
                    PreparedStatement deleteStockAlerts = connection.prepareStatement(SQL_SOFT_DELETE_STOCK_ALERT)) {
                deleteDescriptor.setObject(1, OffsetDateTime.now());
                deleteDescriptor.setInt(2, descriptorId);
                deleteDescriptor.setInt(3, officeId);
                if (deleteDescriptor.executeUpdate() != 1) {
                    connection.rollback();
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
                    connection.rollback();
                    throw new AffectedRowsException("Failed to delete stock alert: 0 or more than 1 row affected");
                }

                connection.commit();
                return true;
            } catch (SQLException e) {
                connection.rollback();
                throw new DataAccessException("Failed to delete descriptor", e);
            }
        } catch (SQLException e) {
            throw new DataAccessException("Failed to delete descriptor", e);
        }
    }

    public List<Integer> softDeleteLoanableDescriptor(int descriptorId, int officeId) {
        DatabaseConnection db = new DatabaseConnection();
        try (Connection connection = db.getDbConnection()) {
            connection.setAutoCommit(false);
            final String SQL_LOCK_UNITS = """
                    SELECT loanable_id
                    FROM loanables
                    WHERE descriptor_id = ?
                        AND loanable_deleted IS NULL
                    FOR UPDATE
                    """;

            final String SQL_COUNT_ACTIVE_LOANS = """
                    SELECT COUNT(*)
                    FROM loan_agreements
                    JOIN loanables ON loanables.loanable_id = loan_agreements.loanable_id
                    WHERE loanables.descriptor_id = ?
                        AND loanables.loanable_deleted IS NULL
                        AND loan_agreements.actual_return_date IS NULL
                    """;

            final String SQL_DELETE_DISCRIPTOR = """
                    UPDATE descriptors
                    SET descriptor_deleted = now()
                    WHERE descriptor_id = ?
                        AND office_id = ?
                        AND is_loanable = true
                        AND descriptor_deleted IS NULL
                    """;

            final String SQL_DELETE_UNITS = """
                    UPDATE loanables
                    SET loanable_deleted = now()
                    WHERE descriptor_id = ?
                        AND loanable_deleted IS NULL
                    """;

            final String SQL_SOFT_DELETE_STOCK_ALERT = """
                    UPDATE stock_alerts
                    SET stock_alert_deleted = ?
                    WHERE descriptor_id = ?
                        AND stock_alert_deleted IS NULL
                    """;

            try (PreparedStatement lockUnits = connection.prepareStatement(SQL_LOCK_UNITS);
                    PreparedStatement countActiveLoans = connection.prepareStatement(SQL_COUNT_ACTIVE_LOANS);
                    PreparedStatement deleteDescriptor = connection.prepareStatement(SQL_DELETE_DISCRIPTOR);
                    PreparedStatement deleteUnits = connection.prepareStatement(SQL_DELETE_UNITS);
                    PreparedStatement deleteStockAlerts = connection.prepareStatement(SQL_SOFT_DELETE_STOCK_ALERT)) {
                List<Integer> loanableIds = new ArrayList<>();
                lockUnits.setInt(1, descriptorId);
                try (ResultSet result = lockUnits.executeQuery()) {
                    while (result.next()) {
                        loanableIds.add(result.getInt("loanable_id"));
                    }
                }

                countActiveLoans.setInt(1, descriptorId);
                int activeLoans;
                try (ResultSet result = countActiveLoans.executeQuery()) {
                    result.next();
                    activeLoans = result.getInt(1);
                }
                if (activeLoans > 0) {
                    connection.rollback();
                    throw new ActiveLoanException(activeLoans);
                }

                deleteDescriptor.setInt(1, descriptorId);
                deleteDescriptor.setInt(2, officeId);
                if (deleteDescriptor.executeUpdate() != 1) {
                    connection.rollback();
                    throw new AffectedRowsException(
                            "Failed to delete loanable descriptor: 0 or more than 1 row affected");
                }

                deleteUnits.setInt(1, descriptorId);
                deleteUnits.executeUpdate();

                deleteStockAlerts.setObject(1, OffsetDateTime.now());
                deleteStockAlerts.setInt(2, descriptorId);
                deleteStockAlerts.executeUpdate();

                connection.commit();
                return loanableIds;
            } catch (SQLException e) {
                connection.rollback();
                throw new DataAccessException("Failed to delete loanable descriptor", e);
            }

        } catch (SQLException e) {
            throw new DataAccessException("Failed to delete loanable descriptor", e);
        }
    }

    @Override
    public Descriptor createNewConsumableDescriptor(ConsumableRegistration registration, int officeId) {
        DatabaseConnection db = new DatabaseConnection();
        try (Connection connection = db.getDbConnection()) {
            connection.setAutoCommit(false);
            try {
                final String SQL_CREATE_DESCRIPTOR = """
                        INSERT INTO descriptors
                        (descriptor_name, is_loanable, quantity, office_id)
                        VALUES (?, FALSE, 0, ?)
                        RETURNING *
                        """;

                Descriptor descriptor;

                try (PreparedStatement statement = connection.prepareStatement(SQL_CREATE_DESCRIPTOR)) {
                    statement.setString(1, registration.name());
                    statement.setInt(2, officeId);

                    try (ResultSet rs = statement.executeQuery()) {
                        if (!rs.next()) {
                            throw new SQLException("Failed to create consumable descriptor: No descriptor ID returned");
                        }
                        descriptor = DescriptorMap.mapRow(rs);
                    }
                }

                final String SQL_ADD_BARCODE = """
                        INSERT INTO descriptor_barcodes
                        (barcode_key, descriptor_id, office_id)
                        VALUES (?, ?, ?)
                        """;

                try (PreparedStatement statement = connection.prepareStatement(SQL_ADD_BARCODE)) {
                    statement.setString(1, registration.barcode());
                    statement.setInt(2, descriptor.id());
                    statement.setInt(3, officeId);

                    statement.executeUpdate();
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

                    statement.executeUpdate();
                }
                connection.commit();
                return descriptor;

            } catch (SQLException e) {
                connection.rollback();
                if ("23505".equals(e.getSQLState())) {
                    throw new AlreadyExistsException(
                            "Failed to create consumable descriptor: An item type with this name or barcode already exists",
                            e);
                }
                throw new DataAccessException("Failed to create consumable descriptor", e);
            }
        } catch (SQLException e) {
            throw new DataAccessException("Failed to create consumable descriptor", e);
        }
    }

    @Override
    public Descriptor createLoanableDescriptor(LoanableDescriptorRegistration registration, int officeId) {

        DatabaseConnection db = new DatabaseConnection();
        try (Connection connection = db.getDbConnection()) {
            connection.setAutoCommit(false);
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
                            throw new SQLException("Failed to create loanable descriptor: No descriptor ID returned");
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

                    statement.executeUpdate();
                    connection.commit();
                    return descriptor;
                }

            } catch (SQLException e) {
                connection.rollback();
                if ("23505".equals(e.getSQLState())) {
                    throw new AlreadyExistsException(
                            "Failed to create loanable descriptor: An item type with this name already exists", e);
                }
                throw new DataAccessException("Failed to create loanable descriptor", e);
            }
        } catch (SQLException e) {
            throw new DataAccessException(
                    "Failed to create loanable descriptor: Failed to initialize/hold connection", e);
        }
    }

    @Override
    public Optional<Descriptor> addBarcode(int descriptorId, String barcode, int officeId) {
        DatabaseConnection db = new DatabaseConnection();
        try (Connection connection = db.getDbConnection()) {
            connection.setAutoCommit(false);
            final String SQL_FIND_DESCRIPTOR = """
                    SELECT *
                    FROM descriptors
                    WHERE descriptor_id = ?
                        AND office_id = ?
                        AND is_loanable = FALSE
                        AND descriptor_deleted IS NULL
                    """;

            final String SQL_ADD_BARCODE = """
                    INSERT INTO descriptor_barcodes (barcode_key, descriptor_id, office_id)
                    VALUES (?, ?, ?)
                    """;

            try (PreparedStatement findDescriptor = connection.prepareStatement(SQL_FIND_DESCRIPTOR);
                    PreparedStatement addBarcode = connection.prepareStatement(SQL_ADD_BARCODE)) {
                Descriptor descriptor;
                findDescriptor.setInt(1, descriptorId);
                findDescriptor.setInt(2, officeId);
                try (ResultSet result = findDescriptor.executeQuery()) {
                    if (!result.next()) {
                        connection.rollback();
                        return Optional.empty();
                    }
                    descriptor = DescriptorMap.mapRow(result);
                }

                addBarcode.setString(1, barcode);
                addBarcode.setInt(2, descriptorId);
                addBarcode.setInt(3, officeId);
                addBarcode.executeUpdate();

                connection.commit();
                return Optional.of(descriptor);
            } catch (SQLException e) {
                connection.rollback();
                if ("23505".equals(e.getSQLState())) {
                    throw new AlreadyExistsException(
                            "Failed to add barcode: Another item type already has this barcode", e);
                }
                throw new DataAccessException("Failed to add barcode to descriptor", e);
            }
        } catch (SQLException e) {
            throw new DataAccessException(
                    "Failed to add barcode to descriptor: Failed to initialize/hold connection", e);
        }
    }

    @Override
    public boolean deleteBarcode(int descriptorId, String barcode, int officeId) {
        DatabaseConnection db = new DatabaseConnection();
        try (Connection connection = db.getDbConnection()) {
            connection.setAutoCommit(false);
            final String SQL_DELETE_BARCODE = """
                    DELETE FROM descriptor_barcodes
                    WHERE descriptor_id = ?
                        AND office_id = ?
                        AND barcode_key = ?
                    """;

            final String SQL_COUNT_BARCODES = """
                    SELECT COUNT(*)
                    FROM descriptor_barcodes
                    WHERE descriptor_id = ?
                        AND office_id = ?
                    """;

            try (PreparedStatement deleteBarcode = connection.prepareStatement(SQL_DELETE_BARCODE);
                    PreparedStatement countBarcodes = connection.prepareStatement(SQL_COUNT_BARCODES)) {
                deleteBarcode.setInt(1, descriptorId);
                deleteBarcode.setInt(2, officeId);
                deleteBarcode.setString(3, barcode);
                if (deleteBarcode.executeUpdate() == 0) {
                    connection.rollback();
                    return false;
                }

                countBarcodes.setInt(1, descriptorId);
                countBarcodes.setInt(2, officeId);
                int barcodesLeft;
                try (ResultSet result = countBarcodes.executeQuery()) {
                    result.next();
                    barcodesLeft = result.getInt(1);
                }
                if (barcodesLeft == 0) {
                    connection.rollback();
                    throw new LastBarcodeException("An item type needs at least one barcode");
                }

                connection.commit();
                return true;
            } catch (SQLException e) {
                connection.rollback();
                throw new DataAccessException("Failed to delete barcode from descriptor", e);
            }
        } catch (SQLException e) {
            throw new DataAccessException(
                    "Failed to delete barcode from descriptor: Failed to initialize/hold connection", e);
        }
    }
}
