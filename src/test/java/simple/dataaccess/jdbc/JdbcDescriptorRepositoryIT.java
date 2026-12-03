package simple.dataaccess.jdbc;

import static org.junit.jupiter.api.Assertions.*;

import java.sql.SQLException;
import org.junit.jupiter.api.Test;
import simple.dataaccess.config.DatabaseConnection;
import simple.domain.exception.ActiveLoanException;
import simple.domain.exception.AffectedRowsException;
import simple.domain.exception.AlreadyExistsException;
import simple.domain.exception.DataAccessException;
import simple.domain.exception.QuantityException;
import simple.domain.itemmanagement.ConsumableRegistration;
import simple.domain.itemmanagement.LoanableDescriptorRegistration;

class JdbcDescriptorRepositoryIT extends DatabaseTest {

    // Tests arranged by default before each test with flyway.clean() and migration
    // of test seed

    private final JdbcDescriptorRepository descriptorRepository = new JdbcDescriptorRepository();

    // Increasing stock
    @Test
    void changeQuantityIncreasesStock() {

        // ARRANGE: The seeded descriptor has an initial quantity of 24.

        // ACT: Increase the quantity by 5.
        descriptorRepository.changeQuantity("2001000000012", 1, 5);

        // ASSERT: The stored quantity is expected to be 29.
        var updatedDescriptor =
                descriptorRepository.findByBarcode("2001000000012", 1).orElseThrow();

        assertEquals(29, updatedDescriptor.quantity());
    }

    // Decreasing stock
    @Test
    void changeQuantityDecreasesStock() {

        // ARRANGE: The seeded descriptor has an initial quantity of 24.

        // ACT: Decrease the quantity by 4.
        descriptorRepository.changeQuantity("2001000000012", 1, -4);

        // ASSERT: The stored quantity is expected to be 20.
        var updatedDescriptor =
                descriptorRepository.findByBarcode("2001000000012", 1).orElseThrow();

        assertEquals(20, updatedDescriptor.quantity());
    }

    // Writing off the entire stock
    @Test
    void changeQuantityAllowsWriteOffToZero() {

        // ARRANGE: The seeded descriptor has an initial quantity of 24.

        // ACT: Write off all 24 units.
        assertDoesNotThrow(() -> descriptorRepository.changeQuantity("2001000000012", 1, -24));

        // ASSERT: The stored quantity is expected to be 0.
        var updatedDescriptor =
                descriptorRepository.findByBarcode("2001000000012", 1).orElseThrow();

        assertEquals(0, updatedDescriptor.quantity());
    }

    // Rejecting a write-off that exceeds available stock
    @Test
    void changeQuantityThrowsWhenInsufficientStock() {

        // ARRANGE: The seeded descriptor has an initial quantity of 24.

        // ACT: Attempt to decrease the quantity by 25.
        assertThrows(QuantityException.class, () -> descriptorRepository.changeQuantity("2001000000012", 1, -25));

        // ASSERT: The stored quantity is expected to remain 24.
        var unchangedDescriptor =
                descriptorRepository.findByBarcode("2001000000012", 1).orElseThrow();

        assertEquals(24, unchangedDescriptor.quantity());
    }

    // Changing stock for an unknown barcode
    @Test
    void changeQuantityReturnsEmptyForUnknownBarcode() {

        // ARRANGE: No seeded descriptor in office 1 has the barcode "unknown".

        // ACT: Attempt to increase the quantity by 5 using the unknown barcode.
        var result = descriptorRepository.changeQuantity("unknown", 1, 5);

        // ASSERT: The repository is expected to return an empty Optional.
        assertTrue(result.isEmpty());
    }

    // Limiting stock changes to the selected office
    @Test
    void changeQuantityOnlyUpdatesSelectedOffice() {

        // ARRANGE: Both offices use the same cable barcode.

        // ACT: Increase stock in Aalborg by 5.
        descriptorRepository.changeQuantity("2001000000012", 1, 5);

        // ASSERT: Aalborg should have 29 cables and Aarhus should still have 12.
        assertEquals(
                29,
                descriptorRepository
                        .findByBarcode("2001000000012", 1)
                        .orElseThrow()
                        .quantity());
        assertEquals(
                12,
                descriptorRepository
                        .findByBarcode("2001000000012", 2)
                        .orElseThrow()
                        .quantity());
    }

    // Finding a descriptor by barcode
    @Test
    void findByBarcodeReturnsSeededDescriptor() {

        // ARRANGE: Aalborg has 2 black toner cartridges.

        // ACT: Look up the toner in Aalborg.
        var toner = descriptorRepository.findByBarcode("2001000000029", 1).orElseThrow();

        // ASSERT: The descriptor should match the seeded consumable.
        assertEquals("Black toner", toner.name());
        assertEquals(2, toner.quantity());
        assertEquals(1, toner.officeId());
        assertFalse(toner.isLoanable());
    }

    // Looking up an unknown barcode
    @Test
    void findByBarcodeReturnsEmptyForUnknownBarcode() {

        // ARRANGE: Neither office has this barcode.

        // ACT: Look up the unknown barcode.
        var result = descriptorRepository.findByBarcode("unknown", 1);

        // ASSERT: The lookup should return an empty Optional.
        assertTrue(result.isEmpty());
    }

    // Looking up a barcode registered only at another office
    @Test
    void findByBarcodeIgnoresOtherOffices() {

        // ARRANGE: Only Aalborg has the toner barcode.

        // ACT: Look up the toner in Aarhus.
        var result = descriptorRepository.findByBarcode("2001000000029", 2);

        // ASSERT: The Aalborg descriptor should be excluded.
        assertTrue(result.isEmpty());
    }

    // Excluding soft-deleted descriptors from barcode lookups
    @Test
    void softDeleteRemovesDescriptorFromLookup() {

        // ARRANGE: The toner is active in Aalborg.
        var toner = descriptorRepository.findByBarcode("2001000000029", 1).orElseThrow();

        // ACT: Soft delete the toner.
        var deleted = descriptorRepository.softDelete(toner.id(), 1);

        // ASSERT: Deletion should succeed and the barcode should no longer resolve.
        assertTrue(deleted);
        assertTrue(descriptorRepository.findByBarcode("2001000000029", 1).isEmpty());
    }

    // Rejecting deletion from the wrong office
    @Test
    void softDeleteRejectsWrongOffice() {

        // ARRANGE: The toner belongs to Aalborg.
        var toner = descriptorRepository.findByBarcode("2001000000029", 1).orElseThrow();

        // ACT: Attempt to delete it from Aarhus.
        assertThrows(AffectedRowsException.class, () -> descriptorRepository.softDelete(toner.id(), 2));

        // ASSERT: The original descriptor should remain available.
        assertEquals(
                toner, descriptorRepository.findByBarcode("2001000000029", 1).orElseThrow());
    }

    // Preventing stock changes for a deleted descriptor
    @Test
    void changeQuantityIgnoresDeletedDescriptor() {

        // ARRANGE: Soft delete the seeded toner.
        var toner = descriptorRepository.findByBarcode("2001000000029", 1).orElseThrow();
        assertTrue(descriptorRepository.softDelete(toner.id(), 1));

        // ACT: Attempt to increase its quantity.
        var result = descriptorRepository.changeQuantity("2001000000029", 1, 1);

        // ASSERT: No descriptor should be updated.
        assertTrue(result.isEmpty());
    }

    // Adding a second barcode while retaining the original
    @Test
    void addBarcodePreservesOriginalBarcode() {

        // ARRANGE: The toner has one barcode.
        var toner = descriptorRepository.findByBarcode("2001000000029", 1).orElseThrow();

        // ACT: Assign a second barcode.
        var added = descriptorRepository.addBarcode(toner.id(), "12345678", 1);

        // ASSERT: Both barcodes should resolve to the same descriptor.
        assertTrue(added);
        assertEquals(toner, descriptorRepository.findByBarcode("12345678", 1).orElseThrow());
        assertEquals(
                toner, descriptorRepository.findByBarcode("2001000000029", 1).orElseThrow());
    }

    // Rejecting a duplicate barcode within the same office
    @Test
    void addBarcodeRejectsDuplicateInSameOffice() {

        // ARRANGE: The cable barcode is already in use in Aalborg.
        var toner = descriptorRepository.findByBarcode("2001000000029", 1).orElseThrow();

        // ACT: Attempt to assign it to the toner.
        assertThrows(DataAccessException.class, () -> descriptorRepository.addBarcode(toner.id(), "2001000000012", 1));

        // ASSERT: The barcode should still identify the cable.
        assertEquals(
                "USB-C cable",
                descriptorRepository
                        .findByBarcode("2001000000012", 1)
                        .orElseThrow()
                        .name());
    }

    // Creating a consumable with zero initial stock
    @Test
    void createNewConsumableDescriptorStoresEmptyStock() {

        // ARRANGE: Prepare a new consumable with an unused barcode.
        var registration = new ConsumableRegistration("HDMI cable", "12345678", 2);

        // ACT: Register the consumable in Aalborg.
        var created = descriptorRepository.createNewConsumableDescriptor(registration, 1);

        // ASSERT: The stored consumable should match the returned descriptor and start at zero.
        var stored = descriptorRepository.findByBarcode("12345678", 1).orElseThrow();
        assertEquals(created, stored);
        assertEquals("HDMI cable", stored.name());
        assertFalse(stored.isLoanable());
        assertEquals(0, stored.quantity());
        assertEquals(1, stored.officeId());
    }

    // Rolling back registration when the barcode is already in use
    @Test
    void duplicateBarcodeRollsBackConsumableCreation() {

        // ARRANGE: The cable barcode already belongs to another descriptor.
        var duplicate = new ConsumableRegistration("HDMI cable", "2001000000012", 2);

        // ACT: Attempt to register a new consumable with that barcode.
        assertThrows(
                AlreadyExistsException.class, () -> descriptorRepository.createNewConsumableDescriptor(duplicate, 1));

        // ASSERT: Rollback should leave the name available for registration with a different barcode.
        var valid = new ConsumableRegistration("HDMI cable", "12345678", 2);
        var created = descriptorRepository.createNewConsumableDescriptor(valid, 1);
        assertEquals(created, descriptorRepository.findByBarcode("12345678", 1).orElseThrow());
    }

    // Saving a loanable descriptor with its template and stock alert
    @Test
    void createLoanableDescriptorStoresTemplateAndAlert() throws SQLException {

        // ARRANGE: Prepare a loanable with a minimum stock of 2.
        var registration = new LoanableDescriptorRegistration("Projector", "Serial number", 2);

        // ACT: Register it in Aalborg.
        var created = descriptorRepository.createLoanableDescriptor(registration, 1);

        // ASSERT: The stored projector should have its template and a raised stock alert.
        var sql = """
                SELECT d.descriptor_name, d.is_loanable, d.info_template, a.min_quantity, a.raised
                FROM descriptors d JOIN stock_alerts a USING (descriptor_id)
                WHERE d.descriptor_id = ? AND d.office_id = 1
                """;
        try (var connection = new DatabaseConnection().getDbConnection();
                var statement = connection.prepareStatement(sql)) {
            statement.setInt(1, created.id());
            try (var result = statement.executeQuery()) {
                assertTrue(result.next());
                assertEquals("Projector", result.getString("descriptor_name"));
                assertTrue(result.getBoolean("is_loanable"));
                assertEquals("Serial number", result.getString("info_template"));
                assertEquals(2, result.getInt("min_quantity"));
                assertNotNull(result.getTimestamp("raised"));
            }
        }
    }

    // Preventing deletion of a descriptor with active loans
    @Test
    void softDeleteLoanableDescriptorRejectsActiveLoans() throws SQLException {

        // ARRANGE: The seeded laptop descriptor has outstanding loans.
        var sql =
                "SELECT descriptor_id FROM descriptors WHERE descriptor_name = 'Loan laptop' AND office_id = 1 AND descriptor_deleted IS NULL";
        try (var connection = new DatabaseConnection().getDbConnection();
                var statement = connection.createStatement()) {
            int id;
            try (var result = statement.executeQuery(sql)) {
                assertTrue(result.next());
                id = result.getInt("descriptor_id");
            }

            // ACT: Attempt to delete the laptop descriptor.
            assertThrows(ActiveLoanException.class, () -> descriptorRepository.softDeleteLoanableDescriptor(id, 1));

            // ASSERT: The laptop descriptor should remain active.
            try (var result = statement.executeQuery(sql)) {
                assertTrue(result.next());
                assertEquals(id, result.getInt("descriptor_id"));
            }
        }
    }
}
