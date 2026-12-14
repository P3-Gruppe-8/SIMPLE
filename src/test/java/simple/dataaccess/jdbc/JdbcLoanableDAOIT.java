package simple.dataaccess.jdbc;

import static org.junit.jupiter.api.Assertions.*;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import simple.dataaccess.config.DatabaseConnection;
import simple.domain.exception.AffectedRowsException;
import simple.domain.exception.AlreadyExistsException;
import simple.domain.exception.LoanableOnLoanException;
import simple.domain.itemmanagement.Descriptor;
import simple.domain.itemmanagement.Loanable;
import simple.domain.itemmanagement.LoanableLogEntry;
import simple.domain.itemmanagement.LoanableRegistration;

class JdbcLoanableDAOIT extends DatabaseTest {

    // Tests arranged by default before each test with flyway.clean() and migration
    // of test seed

    private static final String AVAILABLE_BARCODE = "04a3f21a6b5c80";
    private static final String BORROWED_BARCODE = "04b71e9a2c4d80";
    private static final String OVERDUE_BARCODE = "04c58b3e7f1a80";
    private static final String NEW_BARCODE = "04d49c6f2e8b80";
    private static final int AALBORG_OFFICE_ID = 1;
    private static final int AARHUS_OFFICE_ID = 2;
    private static final int UNKNOWN_ID = -1;

    private final JdbcLoanableDAO loanableDao = new JdbcLoanableDAO();

    // Finding a loanable and its descriptor by barcode
    @Test
    void findByBarcodeReturnsLoanableWithDescriptor() {

        // ARRANGE: The test seed has an available loan laptop in Aalborg.

        // ACT: Look up the laptop by its barcode.
        Optional<Loanable> result = loanableDao.findByBarcode(AVAILABLE_BARCODE);

        // ASSERT: The loanable and its joined descriptor should match the seeded values.
        Loanable loanable = result.orElseThrow();
        assertEquals(AVAILABLE_BARCODE, loanable.barcode());
        assertEquals(1, loanable.unitNumber());
        assertEquals("Serial number: DEMO-L001", loanable.infoField());
        assertNull(loanable.deleted());

        Descriptor descriptor = loanable.descriptor();
        assertEquals("Loan laptop", descriptor.name());
        assertTrue(descriptor.isLoanable());
        assertEquals("14-inch laptop with charger", descriptor.infoField());
        assertEquals("Serial number:", descriptor.infoTemplate());
        assertEquals(AALBORG_OFFICE_ID, descriptor.officeId());
    }

    // Looking up an unknown barcode
    @Test
    void findByBarcodeReturnsEmptyForUnknownBarcode() {

        // ARRANGE: The barcode is unused in the test seed.

        // ACT: Look up the unused barcode.
        Optional<Loanable> result = loanableDao.findByBarcode(NEW_BARCODE);

        // ASSERT: The lookup should return an empty Optional.
        assertTrue(result.isEmpty());
    }

    // Listing the units of a descriptor in unit number order
    @Test
    void findAllByDescriptorOrdersUnitsByNumber() {

        // ARRANGE: Add unit 0 after the seeded units numbered 1 through 3.
        Optional<Loanable> availableLookup = loanableDao.findByBarcode(AVAILABLE_BARCODE);
        Loanable available = availableLookup.orElseThrow();
        Descriptor descriptor = available.descriptor();
        int descriptorId = descriptor.id();
        LoanableRegistration registration = new LoanableRegistration(NEW_BARCODE, null, descriptorId);
        loanableDao.create(registration, 0);

        // ACT: List the units for the laptop descriptor.
        List<Loanable> loanables = loanableDao.findAllByDescriptor(descriptorId);

        // ASSERT: Unit 0 should appear first, followed by units 1 through 3.
        List<Integer> expectedUnitNumbers = List.of(0, 1, 2, 3);
        List<Integer> actualUnitNumbers =
                loanables.stream().map(Loanable::unitNumber).toList();
        assertEquals(expectedUnitNumbers, actualUnitNumbers);
    }

    // Listing units for an unknown descriptor
    @Test
    void findAllByDescriptorReturnsEmptyForUnknownDescriptor() {

        // ARRANGE: The test seed has no descriptor with the requested ID.

        // ACT: List the units for the unknown descriptor.
        List<Loanable> loanables = loanableDao.findAllByDescriptor(UNKNOWN_ID);

        // ASSERT: The result should be an empty list.
        assertTrue(loanables.isEmpty());
    }

    // Saving a loanable and returning its details for logging
    @Test
    void createPersistsLoanableAndReturnsLogEntry() {

        // ARRANGE: Prepare a laptop registration with an unused barcode.
        Optional<Loanable> availableLookup = loanableDao.findByBarcode(AVAILABLE_BARCODE);
        Loanable available = availableLookup.orElseThrow();
        Descriptor descriptor = available.descriptor();
        int descriptorId = descriptor.id();
        int unitNumber = 4;
        String infoField = "Serial number: TEST-L004";
        LoanableRegistration registration = new LoanableRegistration(NEW_BARCODE, infoField, descriptorId);

        // ACT: Register the laptop as unit 4.
        LoanableLogEntry created = loanableDao.create(registration, unitNumber);

        // ASSERT: The saved laptop and its log entry should match the registration.
        int loanableId = created.id();
        LoanableLogEntry expectedLogEntry =
                new LoanableLogEntry(loanableId, NEW_BARCODE, unitNumber, infoField, null, descriptorId);
        Loanable expectedLoanable = new Loanable(loanableId, NEW_BARCODE, unitNumber, infoField, null, descriptor);
        Optional<Loanable> storedLookup = loanableDao.findByBarcode(NEW_BARCODE);
        Loanable stored = storedLookup.orElseThrow();

        assertTrue(loanableId > 0);
        assertEquals(expectedLogEntry, created);
        assertEquals(expectedLoanable, stored);
    }

    // Rejecting a duplicate loanable barcode
    @Test
    void createRejectsDuplicateBarcode() {

        // ARRANGE: Prepare a registration that reuses the available laptop's barcode.
        Optional<Loanable> existingLookup = loanableDao.findByBarcode(AVAILABLE_BARCODE);
        Loanable existing = existingLookup.orElseThrow();
        Descriptor descriptor = existing.descriptor();
        LoanableRegistration registration = new LoanableRegistration(AVAILABLE_BARCODE, null, descriptor.id());

        // ACT: Attempt to register a different unit with the same barcode.
        assertThrows(AlreadyExistsException.class, () -> loanableDao.create(registration, 4));

        // ASSERT: The original laptop should remain available under its barcode.
        Optional<Loanable> storedLookup = loanableDao.findByBarcode(AVAILABLE_BARCODE);
        Loanable stored = storedLookup.orElseThrow();
        assertEquals(existing, stored);
    }

    // Rejecting a duplicate unit number within the same descriptor
    @Test
    void createRejectsDuplicateUnitNumberWithinDescriptor() {

        // ARRANGE: Prepare a registration with an unused barcode for the existing laptop descriptor.
        Optional<Loanable> existingLookup = loanableDao.findByBarcode(AVAILABLE_BARCODE);
        Loanable existing = existingLookup.orElseThrow();
        Descriptor descriptor = existing.descriptor();
        LoanableRegistration registration = new LoanableRegistration(NEW_BARCODE, null, descriptor.id());

        // ACT: Attempt to register the laptop with a unit number already in use.
        assertThrows(AlreadyExistsException.class, () -> loanableDao.create(registration, existing.unitNumber()));

        // ASSERT: The attempted registration's barcode should still be unused.
        Optional<Loanable> result = loanableDao.findByBarcode(NEW_BARCODE);
        assertTrue(result.isEmpty());
    }

    // Recording a soft deletion and excluding the deleted unit from lookups
    @Test
    void softDeleteStoresTimestampAndHidesUnitFromLookups() throws SQLException {

        // ARRANGE: The first seeded laptop is available in Aalborg.
        Optional<Loanable> availableLookup = loanableDao.findByBarcode(AVAILABLE_BARCODE);
        Loanable available = availableLookup.orElseThrow();
        int loanableId = available.id();

        // ACT: Soft delete the available laptop.
        LoanableLogEntry deleted = loanableDao.softDelete(loanableId, AALBORG_OFFICE_ID);

        // ASSERT: The database should retain the row with the logged timestamp and hide it from lookups.
        String sql = "SELECT loanable_deleted FROM loanables WHERE loanable_id = ?";
        DatabaseConnection database = new DatabaseConnection();
        OffsetDateTime deletedAt;
        try (Connection connection = database.getDbConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, loanableId);
            try (ResultSet rows = statement.executeQuery()) {
                boolean rowFound = rows.next();
                assertTrue(rowFound);
                deletedAt = rows.getObject("loanable_deleted", OffsetDateTime.class);
            }
        }

        Descriptor descriptor = available.descriptor();
        int descriptorId = descriptor.id();
        LoanableLogEntry expectedLogEntry = new LoanableLogEntry(
                loanableId,
                available.barcode(),
                available.unitNumber(),
                available.infoField(),
                deletedAt,
                descriptorId);
        assertNotNull(deletedAt);
        assertEquals(expectedLogEntry, deleted);

        Optional<Loanable> barcodeLookup = loanableDao.findByBarcode(AVAILABLE_BARCODE);
        assertTrue(barcodeLookup.isEmpty());

        List<Loanable> remainingLoanables = loanableDao.findAllByDescriptor(descriptorId);
        List<String> remainingBarcodes =
                remainingLoanables.stream().map(Loanable::barcode).toList();
        List<String> expectedBarcodes = List.of(BORROWED_BARCODE, OVERDUE_BARCODE);
        assertEquals(expectedBarcodes, remainingBarcodes);
    }

    // Rejecting deletion from the wrong office
    @Test
    void softDeleteRejectsWrongOffice() {

        // ARRANGE: The available laptop belongs to Aalborg.
        Optional<Loanable> availableLookup = loanableDao.findByBarcode(AVAILABLE_BARCODE);
        Loanable available = availableLookup.orElseThrow();

        // ACT: Attempt to delete it from Aarhus.
        assertThrows(AffectedRowsException.class, () -> loanableDao.softDelete(available.id(), AARHUS_OFFICE_ID));

        // ASSERT: The laptop should remain available in Aalborg.
        Optional<Loanable> lookupAfterAttempt = loanableDao.findByBarcode(AVAILABLE_BARCODE);
        Loanable stored = lookupAfterAttempt.orElseThrow();
        assertEquals(available, stored);
    }

    // Preventing deletion of laptops with open loans
    @Test
    void softDeleteRejectsCurrentAndOverdueLoans() {

        // ARRANGE: The test seed has one current loan and one overdue loan.
        Optional<Loanable> borrowedLookup = loanableDao.findByBarcode(BORROWED_BARCODE);
        Loanable borrowed = borrowedLookup.orElseThrow();
        Optional<Loanable> overdueLookup = loanableDao.findByBarcode(OVERDUE_BARCODE);
        Loanable overdue = overdueLookup.orElseThrow();

        // ACT: Attempt to delete each of the two loaned laptops.
        assertThrows(LoanableOnLoanException.class, () -> loanableDao.softDelete(borrowed.id(), AALBORG_OFFICE_ID));
        assertThrows(LoanableOnLoanException.class, () -> loanableDao.softDelete(overdue.id(), AALBORG_OFFICE_ID));

        // ASSERT: Both laptops should still resolve by barcode.
        Optional<Loanable> storedBorrowedLookup = loanableDao.findByBarcode(BORROWED_BARCODE);
        Loanable storedBorrowed = storedBorrowedLookup.orElseThrow();
        Optional<Loanable> storedOverdueLookup = loanableDao.findByBarcode(OVERDUE_BARCODE);
        Loanable storedOverdue = storedOverdueLookup.orElseThrow();
        assertEquals(borrowed, storedBorrowed);
        assertEquals(overdue, storedOverdue);
    }

    // Rejecting a repeat deletion of the same unit
    @Test
    void softDeleteRejectsAlreadyDeletedUnit() {

        // ARRANGE: Soft delete the available laptop.
        Optional<Loanable> availableLookup = loanableDao.findByBarcode(AVAILABLE_BARCODE);
        Loanable available = availableLookup.orElseThrow();
        int loanableId = available.id();
        loanableDao.softDelete(loanableId, AALBORG_OFFICE_ID);

        // ACT: Attempt to delete the same laptop again.
        assertThrows(AffectedRowsException.class, () -> loanableDao.softDelete(loanableId, AALBORG_OFFICE_ID));

        // ASSERT: The deleted laptop should remain hidden from barcode lookups.
        Optional<Loanable> result = loanableDao.findByBarcode(AVAILABLE_BARCODE);
        assertTrue(result.isEmpty());
    }

    // Excluding open loans and deleted units from available stock
    @Test
    void findQuantityExcludesOpenLoansAndDeletedUnits() {

        // ARRANGE: The laptop descriptor has one available unit and two open loans.
        Optional<Loanable> availableLookup = loanableDao.findByBarcode(AVAILABLE_BARCODE);
        Loanable available = availableLookup.orElseThrow();
        Optional<Loanable> borrowedLookup = loanableDao.findByBarcode(BORROWED_BARCODE);
        Loanable borrowed = borrowedLookup.orElseThrow();
        int borrowedId = borrowed.id();

        // ACT: Count stock before and after soft-deleting the available laptop.
        int quantityBeforeDeletion = loanableDao.findQuantity(borrowedId, AALBORG_OFFICE_ID);
        loanableDao.softDelete(available.id(), AALBORG_OFFICE_ID);
        int quantityAfterDeletion = loanableDao.findQuantity(borrowedId, AALBORG_OFFICE_ID);

        // ASSERT: Only the available laptop should count before deletion, leaving zero afterward.
        assertEquals(1, quantityBeforeDeletion);
        assertEquals(0, quantityAfterDeletion);
    }

    // Counting returned units as available stock
    @Test
    void findQuantityIncludesReturnedUnits() throws SQLException {

        // ARRANGE: Mark the laptop from the current loan as returned.
        Optional<Loanable> borrowedLookup = loanableDao.findByBarcode(BORROWED_BARCODE);
        Loanable borrowed = borrowedLookup.orElseThrow();
        int borrowedId = borrowed.id();
        String sql = """
                UPDATE loan_agreements
                SET actual_return_date = CURRENT_TIMESTAMP
                WHERE loanable_id = ? AND actual_return_date IS NULL
                """;
        DatabaseConnection database = new DatabaseConnection();
        try (Connection connection = database.getDbConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, borrowedId);
            int updatedRows = statement.executeUpdate();
            assertEquals(1, updatedRows);
        }

        // ACT: Count the available laptops in Aalborg.
        int quantity = loanableDao.findQuantity(borrowedId, AALBORG_OFFICE_ID);

        // ASSERT: The returned laptop should count alongside the originally available laptop.
        assertEquals(2, quantity);
    }

    // Finding no stock for the wrong office or an unknown unit
    @Test
    void findQuantityReturnsZeroForWrongOfficeOrUnknownUnit() {

        // ARRANGE: The available laptop belongs to Aalborg, and the unknown ID has no row.
        Optional<Loanable> availableLookup = loanableDao.findByBarcode(AVAILABLE_BARCODE);
        Loanable available = availableLookup.orElseThrow();

        // ACT: Count the seeded laptop's stock in Aarhus and the unknown unit's stock in Aalborg.
        int quantityForWrongOffice = loanableDao.findQuantity(available.id(), AARHUS_OFFICE_ID);
        int quantityForUnknownUnit = loanableDao.findQuantity(UNKNOWN_ID, AALBORG_OFFICE_ID);

        // ASSERT: Both lookups should return zero.
        assertEquals(0, quantityForWrongOffice);
        assertEquals(0, quantityForUnknownUnit);
    }
}
