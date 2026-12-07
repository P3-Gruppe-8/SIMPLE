package simple.domain.repository;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import simple.domain.transactionmanagement.LoanAgreement;
import simple.domain.transactionmanagement.LoanAgreementLogEntry;
import simple.domain.transactionmanagement.LoanAgreementRegistration;

public interface LoanAgreementRepository {

    public LoanAgreementLogEntry softDelete(String barcode);

    public LoanAgreementLogEntry create(
            LoanAgreementRegistration loanAgreementRegistration, int loanableId, int lenderId);

    public void changeReturnDate(OffsetDateTime newDate, int loanAgreementId);

    public ArrayList<LoanAgreement> findAll(int officeId);

    public LoanAgreement getOne(String barcode, int officeId);
}
