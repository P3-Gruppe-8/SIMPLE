package simple.domain.repository;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import simple.domain.transactionmanagement.LoanAgreement;
import simple.domain.transactionmanagement.LoanAgreementRegistration;

public interface LoanAgreementRepository {

    public void softDelete(String barcode);

    public LoanAgreement create(LoanAgreementRegistration loanAgreementRegistration, int loanableId, int lenderId);

    public void changeReturnDate(OffsetDateTime newDate, int loanAgreementId);

    public ArrayList<LoanAgreement> findAll(int officeId);
}
