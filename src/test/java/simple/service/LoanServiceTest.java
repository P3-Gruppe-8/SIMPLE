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
import simple.domain.employee.ITStaff;
import simple.domain.exception.ImpossibleDateException;
import simple.domain.exception.NotFoundException;
import simple.domain.itemmanagement.Descriptor;
import simple.domain.itemmanagement.Loanable;
import simple.domain.transactionmanagement.LoanAgreement;
import simple.domain.transactionmanagement.LoanAgreementRegistration;

class LoanServiceTest {

    // Each test starts with empty fakes, one IT staff member and a laptop descriptor with one unit

    private static final int OFFICE_ID = 1;
    private static final String STAFF_USERNAME = "peha";
    private static final String BORROWER_USERNAME = "maan";
    private static final String LAPTOP_NAME = "ThinkPad T14";
    private static final String LAPTOP_BARCODE = "04a1b2c3d4e580";
    private static final String UNKNOWN_BARCODE = "04f9e8d7c6b580";
    private static final OffsetDateTime NEXT_WEEK = OffsetDateTime.now().plusDays(7);

    private FakeLoanAgreementRepository loans;
    private FakeStockAlertDAO stockAlerts;
    private LoanService loanService;
    private ITStaff lender;
    private Descriptor laptop;
    private Loanable unit;

    @BeforeEach
    void setUp() {
        FakeDescriptorRepository descriptors = new FakeDescriptorRepository();
        FakeITStaffDAO itStaff = new FakeITStaffDAO();
        FakeLoanTable loanTable = new FakeLoanTable();
        FakeLoanableDAO loanables = new FakeLoanableDAO(descriptors, loanTable);
        loans = new FakeLoanAgreementRepository(loanTable, loanables, itStaff);
        stockAlerts = new FakeStockAlertDAO(descriptors, loanables);
        FakeLogEntryDAO log = new FakeLogEntryDAO();

        AlertService alertService = new AlertService(stockAlerts, new FakeLoanAlertDAO(loans), log, loanables);
        ITStaffService itStaffService = new ITStaffService(itStaff, log);
        LoanableService loanableService = new LoanableService(loanables, alertService, itStaffService, log);
        loanService = new LoanService(loans, loanableService, alertService, itStaffService, log);

        lender = itStaff.seedITStaff(STAFF_USERNAME, OFFICE_ID);
        laptop = descriptors.seedLoanableDescriptor(LAPTOP_NAME, OFFICE_ID);
        unit = loanables.seedLoanable(LAPTOP_BARCODE, 1, laptop);
    }

    // A loan due back next week
    private LoanAgreementRegistration registration(String barcode) {
        return new LoanAgreementRegistration(NEXT_WEEK, BORROWER_USERNAME, null, barcode);
    }

    // Refusing to lend a barcode that is not a unit
    @Test
    void lendWithUnknownBarcodeIsRefused() {

        // ARRANGE: No unit has the barcode.
        LoanAgreementRegistration registration = registration(UNKNOWN_BARCODE);

        // ACT + ASSERT: Lending the unknown barcode should be refused.
        assertThrows(NotFoundException.class, () -> loanService.lend(registration, OFFICE_ID, STAFF_USERNAME));

        // ASSERT: No loan should exist.
        ArrayList<LoanAgreement> activeLoans = loans.findAll(OFFICE_ID);
        assertTrue(activeLoans.isEmpty());
    }

    // Refusing a loan that is due back before it starts
    @Test
    void lendWithPastReturnDateIsRefused() {

        // ARRANGE: The loan would be due back yesterday.
        OffsetDateTime yesterday = OffsetDateTime.now().minusDays(1);
        LoanAgreementRegistration registration =
                new LoanAgreementRegistration(yesterday, BORROWER_USERNAME, null, LAPTOP_BARCODE);

        // ACT + ASSERT: Lending should be refused.
        assertThrows(ImpossibleDateException.class, () -> loanService.lend(registration, OFFICE_ID, STAFF_USERNAME));

        // ASSERT: No loan should exist.
        ArrayList<LoanAgreement> activeLoans = loans.findAll(OFFICE_ID);
        assertTrue(activeLoans.isEmpty());
    }

    // Lending the last unit on the shelf raises the stock alert
    @Test
    void lendingLastUnitRaisesStockAlert() {

        // ARRANGE: The only unit is on the shelf, and the minimum is one.
        int minQuantity = 1;
        stockAlerts.seedStockAlert(laptop, minQuantity, null);
        LoanAgreementRegistration registration = registration(LAPTOP_BARCODE);

        // ACT: Lend the unit.
        Loanable lent = loanService.lend(registration, OFFICE_ID, STAFF_USERNAME);

        // ASSERT: The unit should be lent, and the stock alert should be raised.
        ArrayList<StockAlert> activeAlerts = stockAlerts.getAllActive(OFFICE_ID);
        assertEquals(unit.id(), lent.id());
        assertEquals(1, activeAlerts.size());
    }

    // Receiving a returned unit ends the loan and clears the stock alert
    @Test
    void receiveEndsLoanAndClearsStockAlert() {

        // ARRANGE: The only unit is lent out, so the stock alert with minimum one is raised.
        int minQuantity = 1;
        stockAlerts.seedStockAlert(laptop, minQuantity, null);
        loanService.lend(registration(LAPTOP_BARCODE), OFFICE_ID, STAFF_USERNAME);

        // ACT: Receive the unit back.
        loanService.receive(LAPTOP_BARCODE, OFFICE_ID, STAFF_USERNAME);

        // ASSERT: No loan should be active, and the stock alert should be cleared.
        ArrayList<LoanAgreement> activeLoans = loans.findAll(OFFICE_ID);
        ArrayList<StockAlert> activeAlerts = stockAlerts.getAllActive(OFFICE_ID);
        assertTrue(activeLoans.isEmpty());
        assertTrue(activeAlerts.isEmpty());
    }

    // Moving the return date to a later day
    @Test
    void changeDateToFutureMovesReturnDate() {

        // ARRANGE: The unit is lent out until next week.
        LoanAgreement loan =
                loans.seedLoanAgreement(OffsetDateTime.now(), registration(LAPTOP_BARCODE), unit.id(), lender.id());
        OffsetDateTime newDate = NEXT_WEEK.plusDays(7);

        // ACT: Move the return date one more week.
        loanService.changeDate(newDate, loan.id(), OFFICE_ID, STAFF_USERNAME);

        // ASSERT: The loan should have the new date.
        Optional<LoanAgreement> result = loans.findById(loan.id());
        LoanAgreement stored = result.orElseThrow();
        assertEquals(newDate, stored.agreedReturnDate());
    }

    // Refusing a return date in the past
    @Test
    void changeDateToPastIsRefused() {

        // ARRANGE: The unit is lent out until next week.
        LoanAgreement loan =
                loans.seedLoanAgreement(OffsetDateTime.now(), registration(LAPTOP_BARCODE), unit.id(), lender.id());
        OffsetDateTime yesterday = OffsetDateTime.now().minusDays(1);

        // ACT + ASSERT: Moving the return date to yesterday should be refused.
        assertThrows(
                ImpossibleDateException.class,
                () -> loanService.changeDate(yesterday, loan.id(), OFFICE_ID, STAFF_USERNAME));

        // ASSERT: The loan should keep its date.
        Optional<LoanAgreement> result = loans.findById(loan.id());
        LoanAgreement stored = result.orElseThrow();
        assertEquals(NEXT_WEEK, stored.agreedReturnDate());
    }
}
