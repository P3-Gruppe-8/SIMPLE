package simple.dataaccess.fake;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Optional;
import simple.dataaccess.repository.LoanAgreementRepository;
import simple.domain.employee.ITStaff;
import simple.domain.exception.AffectedRowsException;
import simple.domain.itemmanagement.Loanable;
import simple.domain.transactionmanagement.LoanAgreement;
import simple.domain.transactionmanagement.LoanAgreementLogEntry;
import simple.domain.transactionmanagement.LoanAgreementRegistration;

// Like the SQL joins, it finds the unit and the lender in their own fakes.
public class FakeLoanAgreementRepository implements LoanAgreementRepository {
    private final FakeLoanableDAO loanables;
    private final FakeITStaffDAO itStaff;
    private final ArrayList<LoanAgreement> loanAgreements;
    private int nextId = 1;

    public FakeLoanAgreementRepository(FakeLoanTable loanTable, FakeLoanableDAO loanables, FakeITStaffDAO itStaff) {
        this.loanAgreements = loanTable.all();
        this.loanables = loanables;
        this.itStaff = itStaff;
    }

    // these are just used when setting up the tests. Unlike create(), it takes a loan time,
    // so a test can make a loan that is already overdue.
    public LoanAgreement seedLoanAgreement(
            OffsetDateTime loanTime, LoanAgreementRegistration registration, int loanableId, int lenderId) {
        return add(loanTime, registration, loanableId, lenderId);
    }

    // also used by FakeLoanAlertDAO. Includes returned loans.
    @Override
    public Optional<LoanAgreement> findById(int loanAgreementId) {
        for (LoanAgreement loan : loanAgreements) {
            if (loan.id() == loanAgreementId) {
                return Optional.of(loan);
            }
        }
        return Optional.empty();
    }

    @Override
    public LoanAgreementLogEntry softDelete(String barcode) {
        for (int i = 0; i < loanAgreements.size(); i++) {
            LoanAgreement loan = loanAgreements.get(i);
            if (loan.loanable().barcode().equals(barcode) && loan.actualReturnDate() == null) {
                LoanAgreement returned = new LoanAgreement(
                        loan.id(),
                        loan.loanTime(),
                        loan.agreedReturnDate(),
                        loan.borrower(),
                        loan.lender(),
                        loan.note(),
                        OffsetDateTime.now(),
                        loan.loanable());
                loanAgreements.set(i, returned);
                return toLogEntry(returned);
            }
        }
        throw new AffectedRowsException("Expected 1 row affected, but was 0");
    }

    @Override
    public LoanAgreementLogEntry create(LoanAgreementRegistration registration, int loanableId, int lenderId) {
        return toLogEntry(add(OffsetDateTime.now(), registration, loanableId, lenderId));
    }

    private LoanAgreement add(
            OffsetDateTime loanTime, LoanAgreementRegistration registration, int loanableId, int lenderId) {
        Loanable loanable = findLoanable(loanableId);
        ITStaff lender = findLender(lenderId, loanable.descriptor().officeId());

        LoanAgreement loan = new LoanAgreement(
                nextId++,
                loanTime,
                registration.agreedReturnDate(),
                registration.borrower(),
                lender,
                registration.note(),
                null,
                loanable);
        loanAgreements.add(loan);
        return loan;
    }

    @Override
    public void changeReturnDate(OffsetDateTime newDate, int loanAgreementId) {
        for (int i = 0; i < loanAgreements.size(); i++) {
            LoanAgreement loan = loanAgreements.get(i);
            if (loan.id() == loanAgreementId && loan.actualReturnDate() == null) {
                LoanAgreement changed = new LoanAgreement(
                        loan.id(),
                        loan.loanTime(),
                        newDate,
                        loan.borrower(),
                        loan.lender(),
                        loan.note(),
                        loan.actualReturnDate(),
                        loan.loanable());
                loanAgreements.set(i, changed);
                return;
            }
        }
    }

    // Active loans only, like the SQL
    @Override
    public ArrayList<LoanAgreement> findAll(int officeId) {
        ArrayList<LoanAgreement> result = new ArrayList<>();
        for (LoanAgreement loan : loanAgreements) {
            if (loan.actualReturnDate() == null && loan.loanable().descriptor().officeId() == officeId) {
                result.add(loan);
            }
        }
        return result;
    }

    // Active loans only, like the SQL
    @Override
    public Optional<LoanAgreement> findActiveByBarcode(String barcode, int officeId) {
        for (LoanAgreement loan : loanAgreements) {
            if (loan.actualReturnDate() == null
                    && loan.loanable().barcode().equals(barcode)
                    && loan.loanable().descriptor().officeId() == officeId) {
                return Optional.of(loan);
            }
        }
        return Optional.empty();
    }

    private Loanable findLoanable(int loanableId) {
        Optional<Loanable> loanable = loanables.findById(loanableId);
        if (loanable.isEmpty()) {
            throw new IllegalStateException("Seed loanable " + loanableId + " before lending it");
        }
        return loanable.get();
    }

    private ITStaff findLender(int lenderId, int officeId) {
        for (ITStaff staff : itStaff.findAll(officeId)) {
            if (staff.id() == lenderId) {
                return staff;
            }
        }
        throw new IllegalStateException("Seed IT staff " + lenderId + " before they lend anything");
    }

    // The real log row holds the lender's ID as text
    private LoanAgreementLogEntry toLogEntry(LoanAgreement loan) {
        return new LoanAgreementLogEntry(
                loan.id(),
                loan.loanTime(),
                loan.agreedReturnDate(),
                loan.borrower(),
                String.valueOf(loan.lender().id()),
                loan.note(),
                loan.actualReturnDate(),
                loan.loanable().id());
    }
}
