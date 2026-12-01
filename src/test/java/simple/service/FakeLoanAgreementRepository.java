package simple.service;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import simple.domain.repository.LoanAgreementRepository;
import simple.domain.transactionmanagement.LoanAgreement;
import simple.domain.transactionmanagement.LoanAgreementRegistration;

/** Remembers what it was asked to do instead of changing the database. */
class FakeLoanAgreementRepository implements LoanAgreementRepository {

    Integer lentLoanableId;
    Integer lenderId;
    OffsetDateTime newReturnDate;

    @Override
    public void create(LoanAgreementRegistration loanAgreementRegistration, int loanableId, int lenderId) {
        this.lentLoanableId = loanableId;
        this.lenderId = lenderId;
    }

    @Override
    public void changeReturnDate(OffsetDateTime newDate, int loanAgreementId) {
        newReturnDate = newDate;
    }

    @Override
    public void softDelete(String barcode) {
        throw new UnsupportedOperationException();
    }

    @Override
    public ArrayList<LoanAgreement> findAll(int officeId) {
        throw new UnsupportedOperationException();
    }
}
