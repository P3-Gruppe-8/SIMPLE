package simple.service;

import static org.junit.jupiter.api.Assertions.assertEquals;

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

class AlertServiceTest {
    private static final int OFFICE = 1;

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

        alertService =
                new AlertService(new FakeStockAlertDAO(descriptors, loanables), loanAlerts, new FakeLogEntryDAO());
    }

    @Test
    void getActiveRaisesAlertsForOverdueLoans() {
        ITStaff lender = itStaff.seedITStaff("peha", OFFICE);
        Descriptor laptop = descriptors.seedLoanableDescriptor("ThinkPad T14", OFFICE);
        Loanable unit = loanables.seedLoanable("lap-1", 1, laptop);
        LoanAgreementRegistration overdue = new LoanAgreementRegistration(
                OffsetDateTime.now().minusDays(10), OffsetDateTime.now().minusDays(1), "maan", null, "lap-1");
        LoanAgreement loan = loans.seedLoanAgreement(overdue, unit.id(), lender.id());
        loanAlerts.seedLoanAlert(loan, false);

        assertEquals(1, alertService.getActiveByOfficeId(OFFICE).loanAlerts().size());
    }
}
