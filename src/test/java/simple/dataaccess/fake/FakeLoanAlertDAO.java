package simple.dataaccess.fake;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Optional;
import simple.dataaccess.dao.LoanAlertDAO;
import simple.domain.alert.LoanAlert;
import simple.domain.alert.LoanAlertLogEntry;
import simple.domain.alert.Urgency;
import simple.domain.transactionmanagement.LoanAgreement;

public class FakeLoanAlertDAO implements LoanAlertDAO {
    // A row holds the loan's ID, like the table, so the alert always sees the
    // current return date
    private record Row(int id, int loanAgreementId, OffsetDateTime raised) {}

    private final FakeLoanAgreementRepository loanAgreements;
    private final ArrayList<Row> rows = new ArrayList<>();
    private int nextId = 1;

    public FakeLoanAlertDAO(FakeLoanAgreementRepository loanAgreements) {
        this.loanAgreements = loanAgreements;
    }

    // these are just used when setting up the tests
    public void seedLoanAlert(LoanAgreement loanAgreement, OffsetDateTime raised) {
        rows.add(new Row(nextId++, loanAgreement.id(), raised));
    }

    @Override
    public ArrayList<LoanAlert> getActiveAlerts(int officeId) {
        ArrayList<LoanAlert> result = new ArrayList<>();
        for (Row row : rows) {
            LoanAgreement loan = findLoan(row);
            if ((row.raised() != null) && isInOffice(loan, officeId) && isOverdue(loan)) {
                result.add(new LoanAlert(row.id(), Urgency.WARNING, row.raised(), false, loan));
            }
        }
        return result;
    }

    @Override
    public ArrayList<LoanAlert> raiseAlertsIfNeeded(int officeId) {
        ArrayList<LoanAlert> raised = new ArrayList<>();
        for (int i = 0; i < rows.size(); i++) {
            Row row = rows.get(i);
            LoanAgreement loan = findLoan(row);
            if ((row.raised() == null) && isInOffice(loan, officeId) && isOverdue(loan)) {
                Row raisedRow = new Row(row.id(), row.loanAgreementId(), OffsetDateTime.now());
                rows.set(i, raisedRow);
                raised.add(new LoanAlert(row.id(), Urgency.WARNING, raisedRow.raised(), false, loan));
            }
        }
        return raised;
    }

    @Override
    public Optional<LoanAlertLogEntry> clearAlertIfNeeded(int loanAgreementId) {
        for (int i = 0; i < rows.size(); i++) {
            Row row = rows.get(i);
            if (row.loanAgreementId() == loanAgreementId && (row.raised() != null) && !isOverdue(findLoan(row))) {
                rows.set(i, new Row(row.id(), row.loanAgreementId(), null));
                return Optional.of(new LoanAlertLogEntry(row.id(), Urgency.WARNING, false, false, loanAgreementId));
            }
        }
        return Optional.empty();
    }

    private LoanAgreement findLoan(Row row) {
        Optional<LoanAgreement> loan = loanAgreements.findById(row.loanAgreementId());
        if (loan.isEmpty()) {
            throw new IllegalStateException("Seed loan agreement " + row.loanAgreementId() + " before its alert");
        }
        return loan.get();
    }

    private boolean isOverdue(LoanAgreement loan) {
        return loan.actualReturnDate() == null && loan.agreedReturnDate().isBefore(OffsetDateTime.now());
    }

    private boolean isInOffice(LoanAgreement loan, int officeId) {
        return loan.loanable().descriptor().officeId() == officeId;
    }
}
