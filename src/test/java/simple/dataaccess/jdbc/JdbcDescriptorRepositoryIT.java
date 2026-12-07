package simple.dataaccess.jdbc;

import static org.junit.jupiter.api.Assertions.*;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import simple.dataaccess.config.DatabaseConnection;
import simple.domain.exception.ActiveLoanException;
import simple.domain.exception.AffectedRowsException;
import simple.domain.exception.AlreadyExistsException;
import simple.domain.exception.DataAccessException;
import simple.domain.exception.QuantityException;
import simple.domain.itemmanagement.ConsumableRegistration;
import simple.domain.itemmanagement.Descriptor;
import simple.domain.itemmanagement.LoanableDescriptorRegistration;

class JdbcDescriptorRepositoryIT extends DatabaseTest {

    // Tests arranged by default before each test with flyway.clean() and migration
    // of test seed

    private static final String CABLE_BARCODE = "2001000000012";
    private static final String TONER_BARCODE = "2001000000029";
    private static final String NEW_BARCODE = "12345678";
    private static final String UNKNOWN_BARCODE = "unknown";
    private static final int AALBORG_OFFICE_ID = 1;
    private static final int AARHUS_OFFICE_ID = 2;

    private final JdbcDescriptorRepository descriptorRepository = new JdbcDescriptorRepository();

    // Increasing stock
    @Test
    void changeQuantityIncreasesStock() {

        // ARRANGE: The seeded descriptor has an initial quantity of 24.

        // ACT: Increase the quantity by 5.
        descriptorRepository.changeQuantity(CABLE_BARCODE, AALBORG_OFFICE_ID, 5);

        // ASSERT: The stored quantity is expected to be 29.
        Optional<Descriptor> result = descriptorRepository.findByBarcode(CABLE_BARCODE, AALBORG_OFFICE_ID);
        Descriptor updatedDescriptor = result.orElseThrow();
        assertEquals(29, updatedDescriptor.quantity());
    }

    // Decreasing stock
    @Test
    void changeQuantityDecreasesStock() {

        // ARRANGE: The seeded descriptor has an initial quantity of 24.

        // ACT: Decrease the quantity by 4.
        descriptorRepository.changeQuantity(CABLE_BARCODE, AALBORG_OFFICE_ID, -4);

        // ASSERT: The stored quantity is expected to be 20.
        Optional<Descriptor> result = descriptorRepository.findByBarcode(CABLE_BARCODE, AALBORG_OFFICE_ID);
        Descriptor updatedDescriptor = result.orElseThrow();
        assertEquals(20, updatedDescriptor.quantity());
    }

    // Writing off the entire stock
    @Test
    void changeQuantityAllowsWriteOffToZero() {

        // ARRANGE: The seeded descriptor has an initial quantity of 24.

        // ACT: Write off all 24 units.
        assertDoesNotThrow(() -> descriptorRepository.changeQuantity(CABLE_BARCODE, AALBORG_OFFICE_ID, -24));

        // ASSERT: The stored quantity is expected to be 0.
        Optional<Descriptor> result = descriptorRepository.findByBarcode(CABLE_BARCODE, AALBORG_OFFICE_ID);
        Descriptor updatedDescriptor = result.orElseThrow();
        assertEquals(0, updatedDescriptor.quantity());
    }

    // Rejecting a write-off that exceeds available stock
    @Test
    void changeQuantityThrowsWhenInsufficientStock() {

        // ARRANGE: The seeded descriptor has an initial quantity of 24.

        // ACT: Attempt to decrease the quantity by 25.
        assertThrows(
                QuantityException.class,
                () -> descriptorRepository.changeQuantity(CABLE_BARCODE, AALBORG_OFFICE_ID, -25));

        // ASSERT: The stored quantity is expected to remain 24.
        Optional<Descriptor> result = descriptorRepository.findByBarcode(CABLE_BARCODE, AALBORG_OFFICE_ID);
        Descriptor unchangedDescriptor = result.orElseThrow();
        assertEquals(24, unchangedDescriptor.quantity());
    }

    // Changing stock for an unknown barcode
    @Test
    void changeQuantityReturnsEmptyForUnknownBarcode() {

        // ARRANGE: No seeded descriptor in office 1 has the barcode "unknown".

        // ACT: Attempt to increase the quantity by 5 using the unknown barcode.
        Optional<Descriptor> result = descriptorRepository.changeQuantity(UNKNOWN_BARCODE, AALBORG_OFFICE_ID, 5);

        // ASSERT: The repository is expected to return an empty Optional.
        assertTrue(result.isEmpty());
    }

    // Limiting stock changes to the selected office
    @Test
    void changeQuantityOnlyUpdatesSelectedOffice() {

        // ARRANGE: Both offices use the same cable barcode.

        // ACT: Increase stock in Aalborg by 5.
        descriptorRepository.changeQuantity(CABLE_BARCODE, AALBORG_OFFICE_ID, 5);

        // ASSERT: Aalborg should have 29 cables and Aarhus should still have 12.
        Optional<Descriptor> aalborgLookup = descriptorRepository.findByBarcode(CABLE_BARCODE, AALBORG_OFFICE_ID);
        Descriptor aalborgCable = aalborgLookup.orElseThrow();
        Optional<Descriptor> aarhusLookup = descriptorRepository.findByBarcode(CABLE_BARCODE, AARHUS_OFFICE_ID);
        Descriptor aarhusCable = aarhusLookup.orElseThrow();

        assertEquals(29, aalborgCable.quantity());
        assertEquals(12, aarhusCable.quantity());
    }

    // Finding a descriptor by barcode
    @Test
    void findByBarcodeReturnsSeededDescriptor() {

        // ARRANGE: Aalborg has 2 black toner cartridges.

        // ACT: Look up the toner in Aalborg.
        Optional<Descriptor> result = descriptorRepository.findByBarcode(TONER_BARCODE, AALBORG_OFFICE_ID);

        // ASSERT: The descriptor should match the seeded consumable.
        Descriptor toner = result.orElseThrow();
        assertEquals("Black toner", toner.name());
        assertEquals(2, toner.quantity());
        assertEquals(AALBORG_OFFICE_ID, toner.officeId());
        assertFalse(toner.isLoanable());
    }

    // Looking up an unknown barcode
    @Test
    void findByBarcodeReturnsEmptyForUnknownBarcode() {

        // ARRANGE: Neither office has this barcode.

        // ACT: Look up the unknown barcode.
        Optional<Descriptor> result = descriptorRepository.findByBarcode(UNKNOWN_BARCODE, AALBORG_OFFICE_ID);

        // ASSERT: The lookup should return an empty Optional.
        assertTrue(result.isEmpty());
    }

    // Looking up a barcode registered only at another office
    @Test
    void findByBarcodeIgnoresOtherOffices() {

        // ARRANGE: Only Aalborg has the toner barcode.

        // ACT: Look up the toner in Aarhus.
        Optional<Descriptor> result = descriptorRepository.findByBarcode(TONER_BARCODE, AARHUS_OFFICE_ID);

        // ASSERT: The Aalborg descriptor should be excluded.
        assertTrue(result.isEmpty());
    }

    // Excluding soft-deleted descriptors from barcode lookups
    @Test
    void softDeleteRemovesDescriptorFromLookup() {

        // ARRANGE: The toner is active in Aalborg.
        Optional<Descriptor> tonerLookup = descriptorRepository.findByBarcode(TONER_BARCODE, AALBORG_OFFICE_ID);
        Descriptor toner = tonerLookup.orElseThrow();

        // ACT: Soft delete the toner.
        boolean deleted = descriptorRepository.softDelete(toner.id(), AALBORG_OFFICE_ID);

        // ASSERT: Deletion should succeed and the barcode should no longer resolve.
        assertTrue(deleted);
        Optional<Descriptor> lookupAfterDeletion = descriptorRepository.findByBarcode(TONER_BARCODE, AALBORG_OFFICE_ID);
        assertTrue(lookupAfterDeletion.isEmpty());
    }

    // Rejecting deletion from the wrong office
    @Test
    void softDeleteRejectsWrongOffice() {

        // ARRANGE: The toner belongs to Aalborg.
        Optional<Descriptor> tonerLookup = descriptorRepository.findByBarcode(TONER_BARCODE, AALBORG_OFFICE_ID);
        Descriptor toner = tonerLookup.orElseThrow();

        // ACT: Attempt to delete it from Aarhus.
        assertThrows(AffectedRowsException.class, () -> descriptorRepository.softDelete(toner.id(), AARHUS_OFFICE_ID));

        // ASSERT: The original descriptor should remain available.
        Optional<Descriptor> lookupAfterAttempt = descriptorRepository.findByBarcode(TONER_BARCODE, AALBORG_OFFICE_ID);
        Descriptor unchangedToner = lookupAfterAttempt.orElseThrow();
        assertEquals(toner, unchangedToner);
    }

    // Preventing stock changes for a deleted descriptor
    @Test
    void changeQuantityIgnoresDeletedDescriptor() {

        // ARRANGE: Soft delete the seeded toner.
        Optional<Descriptor> tonerLookup = descriptorRepository.findByBarcode(TONER_BARCODE, AALBORG_OFFICE_ID);
        Descriptor toner = tonerLookup.orElseThrow();
        boolean deleted = descriptorRepository.softDelete(toner.id(), AALBORG_OFFICE_ID);
        assertTrue(deleted);

        // ACT: Attempt to increase its quantity.
        Optional<Descriptor> result = descriptorRepository.changeQuantity(TONER_BARCODE, AALBORG_OFFICE_ID, 1);

        // ASSERT: No descriptor should be updated.
        assertTrue(result.isEmpty());
    }

    // Adding a second barcode while retaining the original
    @Test
    void addBarcodePreservesOriginalBarcode() {

        // ARRANGE: The toner has one barcode.
        Optional<Descriptor> tonerLookup = descriptorRepository.findByBarcode(TONER_BARCODE, AALBORG_OFFICE_ID);
        Descriptor toner = tonerLookup.orElseThrow();

        // ACT: Assign a second barcode.
        boolean added = descriptorRepository.addBarcode(toner.id(), NEW_BARCODE, AALBORG_OFFICE_ID);

        // ASSERT: Both barcodes should resolve to the same descriptor.
        assertTrue(added);
        Optional<Descriptor> newBarcodeLookup = descriptorRepository.findByBarcode(NEW_BARCODE, AALBORG_OFFICE_ID);
        Descriptor descriptorWithNewBarcode = newBarcodeLookup.orElseThrow();
        Optional<Descriptor> originalBarcodeLookup =
                descriptorRepository.findByBarcode(TONER_BARCODE, AALBORG_OFFICE_ID);
        Descriptor descriptorWithOriginalBarcode = originalBarcodeLookup.orElseThrow();
        assertEquals(toner, descriptorWithNewBarcode);
        assertEquals(toner, descriptorWithOriginalBarcode);
    }

    // Rejecting a duplicate barcode within the same office
    @Test
    void addBarcodeRejectsDuplicateInSameOffice() {

        // ARRANGE: The cable barcode is already in use in Aalborg.
        Optional<Descriptor> tonerLookup = descriptorRepository.findByBarcode(TONER_BARCODE, AALBORG_OFFICE_ID);
        Descriptor toner = tonerLookup.orElseThrow();

        // ACT: Attempt to assign it to the toner.
        assertThrows(
                DataAccessException.class,
                () -> descriptorRepository.addBarcode(toner.id(), CABLE_BARCODE, AALBORG_OFFICE_ID));

        // ASSERT: The barcode should still identify the cable.
        Optional<Descriptor> cableLookup = descriptorRepository.findByBarcode(CABLE_BARCODE, AALBORG_OFFICE_ID);
        Descriptor cable = cableLookup.orElseThrow();
        assertEquals("USB-C cable", cable.name());
    }

    // Creating a consumable with zero initial stock
    @Test
    void createNewConsumableDescriptorStoresEmptyStock() {

        // ARRANGE: Prepare a new consumable with an unused barcode.
        ConsumableRegistration registration = new ConsumableRegistration("HDMI cable", NEW_BARCODE, 2);

        // ACT: Register the consumable in Aalborg.
        Descriptor created = descriptorRepository.createNewConsumableDescriptor(registration, AALBORG_OFFICE_ID);

        // ASSERT: The stored consumable should match the returned descriptor and start at zero.
        Optional<Descriptor> storedLookup = descriptorRepository.findByBarcode(NEW_BARCODE, AALBORG_OFFICE_ID);
        Descriptor stored = storedLookup.orElseThrow();
        assertEquals(created, stored);
        assertEquals("HDMI cable", stored.name());
        assertFalse(stored.isLoanable());
        assertEquals(0, stored.quantity());
        assertEquals(AALBORG_OFFICE_ID, stored.officeId());
    }

    // Rolling back registration when the barcode is already in use
    @Test
    void duplicateBarcodeRollsBackConsumableCreation() {

        // ARRANGE: The cable barcode already belongs to another descriptor.
        ConsumableRegistration duplicate = new ConsumableRegistration("HDMI cable", CABLE_BARCODE, 2);

        // ACT: Attempt to register a new consumable with that barcode.
        assertThrows(
                AlreadyExistsException.class,
                () -> descriptorRepository.createNewConsumableDescriptor(duplicate, AALBORG_OFFICE_ID));

        // ASSERT: Rollback should leave the name available for registration with a different barcode.
        ConsumableRegistration valid = new ConsumableRegistration("HDMI cable", NEW_BARCODE, 2);
        Descriptor created = descriptorRepository.createNewConsumableDescriptor(valid, AALBORG_OFFICE_ID);
        Optional<Descriptor> storedLookup = descriptorRepository.findByBarcode(NEW_BARCODE, AALBORG_OFFICE_ID);
        Descriptor stored = storedLookup.orElseThrow();
        assertEquals(created, stored);
    }

    // Saving a loanable descriptor with its template and stock alert
    @Test
    void createLoanableDescriptorStoresTemplateAndAlert() throws SQLException {

        // ARRANGE: Prepare a loanable with a minimum stock of 2.
        LoanableDescriptorRegistration registration =
                new LoanableDescriptorRegistration("Projector", "Serial number", 2);

        // ACT: Register it in Aalborg.
        Descriptor created = descriptorRepository.createLoanableDescriptor(registration, AALBORG_OFFICE_ID);

        // ASSERT: The stored projector should have its template and a raised stock alert.
        String sql = """
                SELECT d.descriptor_name, d.is_loanable, d.info_template, a.min_quantity, a.raised
                FROM descriptors d JOIN stock_alerts a USING (descriptor_id)
                WHERE d.descriptor_id = ? AND d.office_id = ?
                """;
        DatabaseConnection database = new DatabaseConnection();
        try (Connection connection = database.getDbConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, created.id());
            statement.setInt(2, AALBORG_OFFICE_ID);
            try (ResultSet result = statement.executeQuery()) {
                boolean descriptorFound = result.next();
                assertTrue(descriptorFound);

                String name = result.getString("descriptor_name");
                boolean loanable = result.getBoolean("is_loanable");
                String infoTemplate = result.getString("info_template");
                int minimumQuantity = result.getInt("min_quantity");
                Timestamp alertRaisedAt = result.getTimestamp("raised");

                assertEquals("Projector", name);
                assertTrue(loanable);
                assertEquals("Serial number", infoTemplate);
                assertEquals(2, minimumQuantity);
                assertNotNull(alertRaisedAt);
            }
        }
    }

    // Preventing deletion of a descriptor with active loans
    @Test
    void softDeleteLoanableDescriptorRejectsActiveLoans() throws SQLException {

        // ARRANGE: The seeded laptop descriptor has outstanding loans.
        final String SELECT_ACTIVE_DESCRIPTOR_FROM_ID = """
                SELECT descriptor_id FROM descriptors
                WHERE descriptor_name = 'Loan laptop' AND office_id = ? AND descriptor_deleted IS NULL
                """;
        DatabaseConnection database = new DatabaseConnection();
        try (Connection connection = database.getDbConnection();
                PreparedStatement statement = connection.prepareStatement(SELECT_ACTIVE_DESCRIPTOR_FROM_ID)) {
            statement.setInt(1, AALBORG_OFFICE_ID);
            int descriptorId;
            try (ResultSet result = statement.executeQuery()) {
                boolean descriptorFound = result.next();
                assertTrue(descriptorFound);
                descriptorId = result.getInt("descriptor_id");
            }

            // ACT: Attempt to delete the laptop descriptor.
            assertThrows(
                    ActiveLoanException.class,
                    () -> descriptorRepository.softDeleteLoanableDescriptor(descriptorId, AALBORG_OFFICE_ID));

            // ASSERT: The laptop descriptor should remain active.
            try (ResultSet result = statement.executeQuery()) {
                boolean descriptorStillActive = result.next();
                assertTrue(descriptorStillActive);
                int activeDescriptorId = result.getInt("descriptor_id");
                assertEquals(descriptorId, activeDescriptorId);
            }
        }
    }
}
