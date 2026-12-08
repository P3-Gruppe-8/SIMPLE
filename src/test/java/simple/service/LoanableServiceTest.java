package simple.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import simple.dataaccess.fake.FakeDescriptorRepository;
import simple.dataaccess.fake.FakeITStaffDAO;
import simple.dataaccess.fake.FakeLoanAgreementRepository;
import simple.dataaccess.fake.FakeLoanAlertDAO;
import simple.dataaccess.fake.FakeLoanTable;
import simple.dataaccess.fake.FakeLoanableDAO;
import simple.dataaccess.fake.FakeLogEntryDAO;
import simple.dataaccess.fake.FakeStockAlertDAO;
import simple.domain.alert.StockAlert;
import simple.domain.exception.UnknownStaffException;
import simple.domain.itemmanagement.Descriptor;
import simple.domain.itemmanagement.Loanable;
import simple.domain.itemmanagement.LoanableRegistration;

class LoanableServiceTest {

    // Each test starts with empty fakes, one IT staff member and a laptop descriptor with no units

    private static final int OFFICE_ID = 1;
    private static final String STAFF_USERNAME = "peha";
    private static final String UNKNOWN_STAFF_USERNAME = "kila";
    private static final String LAPTOP_NAME = "ThinkPad T14";
    private static final String FIRST_UNIT_BARCODE = "04a1b2c3d4e580";
    private static final String SECOND_UNIT_BARCODE = "04a1b2c3d4e581";
    private static final String THIRD_UNIT_BARCODE = "04a1b2c3d4e582";
    private static final String NEW_UNIT_BARCODE = "04f9e8d7c6b580";

    private FakeLoanableDAO loanables;
    private FakeStockAlertDAO stockAlerts;
    private LoanableService loanableService;
    private Descriptor laptop;

    @BeforeEach
    void setUp() {
        FakeDescriptorRepository descriptors = new FakeDescriptorRepository();
        FakeITStaffDAO itStaff = new FakeITStaffDAO();
        FakeLoanTable loanTable = new FakeLoanTable();
        loanables = new FakeLoanableDAO(descriptors, loanTable);
        FakeLoanAgreementRepository loans = new FakeLoanAgreementRepository(loanTable, loanables, itStaff);
        stockAlerts = new FakeStockAlertDAO(descriptors, loanables);
        FakeLogEntryDAO log = new FakeLogEntryDAO();

        AlertService alertService = new AlertService(stockAlerts, new FakeLoanAlertDAO(loans), log, loanables);
        loanableService = new LoanableService(loanables, alertService, new ITStaffService(itStaff, log), log);

        itStaff.seedITStaff(STAFF_USERNAME, OFFICE_ID);
        laptop = descriptors.seedLoanableDescriptor(LAPTOP_NAME, OFFICE_ID);
    }

    // Numbering a new unit after the existing units
    @Test
    void createGivesNextUnitNumber() {

        // ARRANGE: Units 1 and 2 exist.
        loanables.seedLoanable(FIRST_UNIT_BARCODE, 1, laptop);
        loanables.seedLoanable(SECOND_UNIT_BARCODE, 2, laptop);
        LoanableRegistration registration = new LoanableRegistration(NEW_UNIT_BARCODE, null, laptop.id());

        // ACT: Register a new unit.
        loanableService.create(registration, OFFICE_ID, STAFF_USERNAME);

        // ASSERT: The new unit should be unit 3.
        Optional<Loanable> result = loanables.findByBarcode(NEW_UNIT_BARCODE);
        Loanable created = result.orElseThrow();
        assertEquals(3, created.unitNumber());
    }

    // Reusing the lowest free unit number
    @Test
    void createFillsGapInUnitNumbers() {

        // ARRANGE: Units 1 and 3 exist, so unit number 2 is free.
        loanables.seedLoanable(FIRST_UNIT_BARCODE, 1, laptop);
        loanables.seedLoanable(THIRD_UNIT_BARCODE, 3, laptop);
        LoanableRegistration registration = new LoanableRegistration(NEW_UNIT_BARCODE, null, laptop.id());

        // ACT: Register a new unit.
        loanableService.create(registration, OFFICE_ID, STAFF_USERNAME);

        // ASSERT: The new unit should fill the gap as unit 2.
        Optional<Loanable> result = loanables.findByBarcode(NEW_UNIT_BARCODE);
        Loanable created = result.orElseThrow();
        assertEquals(2, created.unitNumber());
    }

    // Registering a unit up to the minimum clears the stock alert
    @Test
    void createAboveMinimumClearsStockAlert() {

        // ARRANGE: No units exist, the minimum is one, so the alert is raised.
        int minQuantity = 1;
        stockAlerts.seedStockAlert(laptop, minQuantity, OffsetDateTime.now());
        LoanableRegistration registration = new LoanableRegistration(NEW_UNIT_BARCODE, null, laptop.id());

        // ACT: Register a new unit.
        loanableService.create(registration, OFFICE_ID, STAFF_USERNAME);

        // ASSERT: The stock alert should be cleared.
        ArrayList<StockAlert> activeAlerts = stockAlerts.getAllActive(OFFICE_ID);
        assertTrue(activeAlerts.isEmpty());
    }

    // Deleting a unit below the minimum raises the stock alert
    @Test
    void softDeleteBelowMinimumRaisesStockAlert() {

        // ARRANGE: One unit exists, and the minimum is one.
        int minQuantity = 1;
        Loanable unit = loanables.seedLoanable(FIRST_UNIT_BARCODE, 1, laptop);
        stockAlerts.seedStockAlert(laptop, minQuantity, null);

        // ACT: Delete the unit.
        loanableService.softDelete(unit.id(), OFFICE_ID, STAFF_USERNAME);

        // ASSERT: The stock alert should be raised.
        ArrayList<StockAlert> activeAlerts = stockAlerts.getAllActive(OFFICE_ID);
        assertEquals(1, activeAlerts.size());
    }

    // Refusing a registration from someone who is not IT staff
    @Test
    void createByUnknownStaffCreatesNothing() {

        // ARRANGE: Prepare a registration for a new unit.
        LoanableRegistration registration = new LoanableRegistration(NEW_UNIT_BARCODE, null, laptop.id());

        // ACT + ASSERT: An unknown username should be refused with an exception.
        assertThrows(
                UnknownStaffException.class,
                () -> loanableService.create(registration, OFFICE_ID, UNKNOWN_STAFF_USERNAME));

        // ASSERT: No unit should have been created.
        ArrayList<Loanable> units = loanables.findAllByDescriptor(laptop.id());
        assertTrue(units.isEmpty());
    }
}
