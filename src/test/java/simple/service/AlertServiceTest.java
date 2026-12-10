package simple.service;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.OffsetDateTime;
import java.util.ArrayList;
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
import simple.domain.alert.AlertOverview;
import simple.domain.alert.LoanAlert;
import simple.domain.employee.ITStaff;
import simple.domain.itemmanagement.Descriptor;
import simple.domain.itemmanagement.Loanable;
import simple.domain.transactionmanagement.LoanAgreement;
import simple.domain.transactionmanagement.LoanAgreementRegistration;

class AlertServiceTest {

    // Each test starts with empty fakes, wired together in setUp()

    private static final int OFFICE_ID = 1;
    private static final String STAFF_USERNAME = "peha";
    private static final String BORROWER_USERNAME = "maan";
    private static final String LAPTOP_NAME = "ThinkPad T14";
    private static final String LAPTOP_BARCODE = "04a1b2c3d4e580";

    private FakeDescriptorRepository descriptors;
    private FakeITStaffDAO itStaff;
    private FakeLoanableDAO loanables;
    private FakeLoanAgreementRepository loans;
    private FakeLoanAlertDAO loanAlerts;
    private AlertService alertService;

    @BeforeEach
    void setUp() {
        descriptors = new FakeDescriptorRepository();
        itStaff = new FakeITStaffDAO();
        FakeLoanTable loanTable = new FakeLoanTable();
        loanables = new FakeLoanableDAO(descriptors, loanTable);
        loans = new FakeLoanAgreementRepository(loanTable, loanables, itStaff);
        loanAlerts = new FakeLoanAlertDAO(loans);

        alertService = new AlertService(
                new FakeStockAlertDAO(descriptors, loanables), loanAlerts, new FakeLogEntryDAO(), loanables);
    }

    // Raising loan alerts for overdue loans when the alerts are fetched
    @Test
    void getActiveRaisesAlertsForOverdueLoans() {

        // ARRANGE: A laptop was due back yesterday, and its loan alert is not raised
        // yet.
        ITStaff lender = itStaff.seedITStaff(STAFF_USERNAME, OFFICE_ID);
        Descriptor laptop = descriptors.seedLoanableDescriptor(LAPTOP_NAME, OFFICE_ID);
        Loanable unit = loanables.seedLoanable(LAPTOP_BARCODE, 1, laptop);
        OffsetDateTime loanTime = OffsetDateTime.now().minusDays(10);
        OffsetDateTime returnDate = OffsetDateTime.now().minusDays(1);
        LoanAgreementRegistration registration =
                new LoanAgreementRegistration(returnDate, BORROWER_USERNAME, null, LAPTOP_BARCODE);
        LoanAgreement loan = loans.seedLoanAgreement(loanTime, registration, unit.id(), lender.id());
        loanAlerts.seedLoanAlert(loan, null);

        // ACT: Fetch the active alerts for the office.
        AlertOverview overview = alertService.getActiveByOfficeId(OFFICE_ID);

        // ASSERT: The overdue loan's alert should now be active.
        ArrayList<LoanAlert> activeLoanAlerts = overview.loanAlerts();
        assertEquals(1, activeLoanAlerts.size());
    }
}
