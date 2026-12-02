package simple.dataaccess.jdbc;

import java.sql.*;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import simple.dataaccess.config.DatabaseConnection;
import simple.dataaccess.jdbc.rowMapping.DescriptorMap;
import simple.domain.exception.ActiveLoanException;
import simple.domain.exception.AffectedRowsException;
import simple.domain.exception.AlreadyExistsException;
import simple.domain.exception.DataAccessException;
import simple.domain.exception.QuantityException;
import simple.domain.itemmanagement.ConsumableRegistration;
import simple.domain.itemmanagement.Descriptor;
import simple.domain.itemmanagement.LoanableDescriptorRegistration;
import simple.domain.repository.DescriptorRepository;

public class JdbcDescriptorRepository implements DescriptorRepository {

    @Override
    public Optional<Descriptor> changeQuantity(String barcode, int officeId, int delta) {
        DatabaseConnection db = new DatabaseConnection();
        Connection conn = db.newConnection(false);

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

        try (PreparedStatement statement = conn.prepareStatement(sql)) {
            statement.setInt(1, delta);
            statement.setString(2, barcode);
            statement.setInt(3, officeId);

            try (ResultSet result = statement.executeQuery()) {
                if (result.next()) {
                    db.executeCommit(conn);
                    db.closeConnection(conn);
                    return Optional.of(DescriptorMap.mapRow(result));
                } else {
                    db.executeRollback(conn);
                    db.closeConnection(conn);
                    return Optional.empty();
                }
            }

        } catch (SQLException e) {
            if ("23514".equals(e.getSQLState())) {
                db.executeRollback(conn);
                db.closeConnection(conn);
                throw new QuantityException("Not enough in stock", e);
            }
            db.executeRollback(conn);
            db.closeConnection(conn);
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

        try (PreparedStatement statement = conn.prepareStatement(sql); ) {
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
        Connection conn = db.newConnection(false);

        String sqlDeleteDescriptor = """
                UPDATE descriptors
                SET descriptor_deleted = now()
                WHERE descriptor_id = ?
                    AND office_id = ?
                    AND descriptor_deleted IS NULL
                """;

        String sqlDeleteBarcodes = """
                DELETE FROM descriptor_barcodes
                WHERE descriptor_id = ?
                    AND office_id = ?
                """;

        try (PreparedStatement deleteDescriptor = conn.prepareStatement(sqlDeleteDescriptor);
                PreparedStatement deleteBarcodes = conn.prepareStatement(sqlDeleteBarcodes)) {
            deleteDescriptor.setInt(1, descriptorId);
            deleteDescriptor.setInt(2, officeId);
            if (deleteDescriptor.executeUpdate() != 1) {
                db.executeRollback(conn);
                db.closeConnection(conn);
                throw new AffectedRowsException("Failed to delete descriptor: 0 or more than 1 row affected");
            }

            deleteBarcodes.setInt(1, descriptorId);
            deleteBarcodes.setInt(2, officeId);
            deleteBarcodes.executeUpdate();

            db.executeCommit(conn);
            db.closeConnection(conn);
            return true;
        } catch (SQLException e) {
            db.executeRollback(conn);
            db.closeConnection(conn);
            throw new DataAccessException("Failed to delete descriptor", e);
        }
    }

    public List<Integer> softDeleteLoanableDescriptor(int descriptorId, int officeId) {
        DatabaseConnection db = new DatabaseConnection();
        Connection connection = db.newConnection(false);

        // FOR UPDATE makes a loan of one of the units wait until we are done
        String sqlLockUnits = """
                SELECT loanable_id
                FROM loanables
                WHERE descriptor_id = ?
                    AND loanable_deleted IS NULL
                FOR UPDATE
                """;

        String sqlCountActiveLoans = """
                SELECT COUNT(*)
                FROM loan_agreements
                JOIN loanables ON loanables.loanable_id = loan_agreements.loanable_id
                WHERE loanables.descriptor_id = ?
                    AND loanables.loanable_deleted IS NULL
                    AND loan_agreements.actual_return_date IS NULL
                """;

        String sqlDeleteDescriptor = """
                UPDATE descriptors
                SET descriptor_deleted = now()
                WHERE descriptor_id = ?
                    AND office_id = ?
                    AND descriptor_deleted IS NULL
                """;

        String sqlDeleteUnits = """
                UPDATE loanables
                SET loanable_deleted = now()
                WHERE descriptor_id = ?
                    AND loanable_deleted IS NULL
                """;

        try (PreparedStatement lockUnits = connection.prepareStatement(sqlLockUnits);
                PreparedStatement countActiveLoans = connection.prepareStatement(sqlCountActiveLoans);
                PreparedStatement deleteDescriptor = connection.prepareStatement(sqlDeleteDescriptor);
                PreparedStatement deleteUnits = connection.prepareStatement(sqlDeleteUnits)) {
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
                db.executeRollback(connection);
                db.closeConnection(connection);
                throw new ActiveLoanException(activeLoans);
            }

            deleteDescriptor.setInt(1, descriptorId);
            deleteDescriptor.setInt(2, officeId);
            if (deleteDescriptor.executeUpdate() != 1) {
                db.executeRollback(connection);
                db.closeConnection(connection);
                throw new AffectedRowsException("Failed to delete descriptor: 0 or more than 1 row affected");
            }

            deleteUnits.setInt(1, descriptorId);
            deleteUnits.executeUpdate();

            db.executeCommit(connection);
            db.closeConnection(connection);
            return loanableIds;
        } catch (SQLException e) {
            db.executeRollback(connection);
            db.closeConnection(connection);
            throw new DataAccessException("Failed to delete loanable descriptor", e);
        }
    }

    @Override
    public Descriptor createConsumable(ConsumableRegistration registration, int officeId) {

        DatabaseConnection db = new DatabaseConnection();

        try (Connection conn = db.newConnection(false)) {
            try {
                String sqlCreateDescriptor = """
                        INSERT INTO descriptors
                        (descriptor_name, is_loanable, quantity, office_id)
                        VALUES (?, FALSE, 0, ?)
                        RETURNING *
                        """;

                Descriptor descriptor;

                try (PreparedStatement statement = conn.prepareStatement(sqlCreateDescriptor)) {
                    statement.setString(1, registration.name());
                    statement.setInt(2, officeId);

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

                try (PreparedStatement statement = conn.prepareStatement(sqlAddBarcode)) {
                    statement.setString(1, registration.barcode());
                    statement.setInt(2, descriptor.id());
                    statement.setInt(3, officeId);

                    if (statement.executeUpdate() != 1) {
                        throw new SQLException("Unable to create descriptor: Failed to add barcode");
                    }
                }

                String sqlAddStockAlert = """
                        INSERT INTO stock_alerts (urgency, raised, muted, min_quantity, descriptor_id)
                        VALUES ('WARNING', ?, FALSE, ?, ?)
                        """;

                try (PreparedStatement statement = conn.prepareStatement(sqlAddStockAlert)) {
                    statement.setObject(1, OffsetDateTime.now());
                    statement.setInt(2, registration.minQuantity());
                    statement.setInt(3, descriptor.id());

                    if (statement.executeUpdate() != 1) {
                        throw new SQLException("Unable to create descriptor: Failed to add stock alert");
                    }
                }

                db.executeCommit(conn);
                return descriptor;

            } catch (SQLException e) {
                db.executeRollback(conn);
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
        String sql = """
                INSERT INTO descriptors
                (descriptor_name, is_loanable, info_template, office_id)
                VALUES (?, TRUE, ?, ?)
                RETURNING *
                """;

        DatabaseConnection db = new DatabaseConnection();

        try (Connection conn = db.getDbConnection();
                PreparedStatement statement = conn.prepareStatement(sql)) {
            statement.setString(1, registration.name());
            statement.setString(2, registration.infoTemplate());
            statement.setInt(3, officeId);
            try (ResultSet result = statement.executeQuery()) {
                if (!result.next()) {
                    throw new AffectedRowsException("Loanable descriptor has not been created");
                }
                return DescriptorMap.mapRow(result);
            }
        } catch (SQLException e) {
            // 23505 code for unique constraint broken
            if ("23505".equals(e.getSQLState())) {
                throw new AlreadyExistsException("An item type with this name already exists", e);
            }
            throw new DataAccessException("Failed to create loanable descriptor", e);
        }
    }

    public boolean addBarcode(int descriptorId, String barcode, int officeId) {
        DatabaseConnection db = new DatabaseConnection();
        Connection conn = db.newConnection(false);

        String sql = """
                INSERT INTO descriptor_barcodes (barcode_key, descriptor_id, office_id)
                VALUES (?, ?, ?)
                """;
        try (PreparedStatement statement = conn.prepareStatement(sql); ) {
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
