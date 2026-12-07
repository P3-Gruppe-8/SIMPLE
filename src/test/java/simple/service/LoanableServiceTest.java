package simple.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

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
import simple.domain.exception.UnknownStaffException;
import simple.domain.itemmanagement.Descriptor;
import simple.domain.itemmanagement.Loanable;
import simple.domain.itemmanagement.LoanableRegistration;

class LoanableServiceTest {
    private static final int OFFICE = 1;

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

        AlertService alertService = new AlertService(stockAlerts, new FakeLoanAlertDAO(loans), log);
        loanableService = new LoanableService(loanables, alertService, new ITStaffService(itStaff, log), log);

        itStaff.seedITStaff("peha", OFFICE);
        laptop = descriptors.seedLoanableDescriptor("ThinkPad T14", OFFICE);
    }

    @Test
    void createGivesNextUnitNumber() {
        loanables.seedLoanable("lap-1", 1, laptop);
        loanables.seedLoanable("lap-2", 2, laptop);

        loanableService.create(new LoanableRegistration("lap-3", null, laptop.id()), OFFICE, "peha");

        assertEquals(3, loanables.findByBarcode("lap-3").orElseThrow().unitNumber());
    }

    @Test
    void createFillsGapInUnitNumbers() {
        loanables.seedLoanable("lap-1", 1, laptop);
        loanables.seedLoanable("lap-3", 3, laptop);

        loanableService.create(new LoanableRegistration("lap-new", null, laptop.id()), OFFICE, "peha");

        assertEquals(2, loanables.findByBarcode("lap-new").orElseThrow().unitNumber());
    }

    @Test
    void createAboveMinimumClearsStockAlert() {
        stockAlerts.seedStockAlert(laptop, 1, true);

        loanableService.create(new LoanableRegistration("lap-1", null, laptop.id()), OFFICE, "peha");

        assertTrue(stockAlerts.getAllActive(OFFICE).isEmpty());
    }

    @Test
    void softDeleteBelowMinimumRaisesStockAlert() {
        Loanable unit = loanables.seedLoanable("lap-1", 1, laptop);
        stockAlerts.seedStockAlert(laptop, 1, false);

        loanableService.softDelete(unit.id(), OFFICE, "peha");

        assertEquals(1, stockAlerts.getAllActive(OFFICE).size());
    }

    @Test
    void createByUnknownStaffCreatesNothing() {
        LoanableRegistration registration = new LoanableRegistration("lap-1", null, laptop.id());

        assertThrows(UnknownStaffException.class, () -> loanableService.create(registration, OFFICE, "kila"));
        assertTrue(loanables.findAllByDescriptor(laptop.id()).isEmpty());
    }
}
