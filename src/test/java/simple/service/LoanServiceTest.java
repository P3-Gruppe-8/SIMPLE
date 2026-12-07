package simple.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.OffsetDateTime;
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
import simple.domain.employee.ITStaff;
import simple.domain.itemmanagement.Descriptor;
import simple.domain.itemmanagement.Loanable;
import simple.domain.transactionmanagement.LoanAgreement;
import simple.domain.transactionmanagement.LoanAgreementRegistration;

class LoanServiceTest {
    private static final int OFFICE = 1;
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

        AlertService alertService = new AlertService(stockAlerts, new FakeLoanAlertDAO(loans), log);
        ITStaffService itStaffService = new ITStaffService(itStaff, log);
        LoanableService loanableService = new LoanableService(loanables, alertService, itStaffService, log);
        loanService = new LoanService(loans, loanableService, alertService, itStaffService, log);

        lender = itStaff.seedITStaff("peha", OFFICE);
        laptop = descriptors.seedLoanableDescriptor("ThinkPad T14", OFFICE);
        unit = loanables.seedLoanable("lap-1", 1, laptop);
    }

    private LoanAgreementRegistration registration(String barcode) {
        return new LoanAgreementRegistration(OffsetDateTime.now(), NEXT_WEEK, "maan", null, barcode);
    }

    @Test
    void lendWithUnknownBarcodeIsRefused() {
        assertFalse(loanService.lend(registration("999"), lender.id(), OFFICE, "peha"));
        assertTrue(loans.findAll(OFFICE).isEmpty());
    }

    @Test
    void lendingLastUnitRaisesStockAlert() {
        stockAlerts.seedStockAlert(laptop, 1, false);

        assertTrue(loanService.lend(registration("lap-1"), lender.id(), OFFICE, "peha"));

        assertEquals(1, stockAlerts.getAllActive(OFFICE).size());
    }

    @Test
    void receiveEndsLoanAndClearsStockAlert() {
        stockAlerts.seedStockAlert(laptop, 1, false);
        loanService.lend(registration("lap-1"), lender.id(), OFFICE, "peha");

        loanService.receive("lap-1", OFFICE, "peha");

        assertTrue(loans.findAll(OFFICE).isEmpty());
        assertTrue(stockAlerts.getAllActive(OFFICE).isEmpty());
    }

    @Test
    void changeDateToFutureMovesReturnDate() {
        LoanAgreement loan = loans.seedLoanAgreement(registration("lap-1"), unit.id(), lender.id());
        OffsetDateTime newDate = NEXT_WEEK.plusDays(7);

        assertTrue(loanService.changeDate(newDate, loan.id(), OFFICE, "peha"));

        assertEquals(newDate, loans.findById(loan.id()).orElseThrow().agreedReturnDate());
    }

    @Test
    void changeDateToPastIsRefused() {
        LoanAgreement loan = loans.seedLoanAgreement(registration("lap-1"), unit.id(), lender.id());

        assertFalse(loanService.changeDate(OffsetDateTime.now().minusDays(1), loan.id(), OFFICE, "peha"));

        assertEquals(NEXT_WEEK, loans.findById(loan.id()).orElseThrow().agreedReturnDate());
    }
}
