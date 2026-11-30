package simple.service;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Optional;
import simple.domain.employee.Usernames;
import simple.domain.itemmanagement.Barcodes;
import simple.domain.itemmanagement.Loanable;
import simple.domain.repository.LoanAgreementRepository;
import simple.domain.transactionmanagement.LoanAgreement;
import simple.domain.transactionmanagement.LoanAgreementRegistration;

public class LoanService {

    LoanAgreementRepository loanAgreementRepository;
    LoanableService loanableService;

    public LoanService(LoanAgreementRepository loanAgreementRepository, LoanableService loanableService) {
        this.loanAgreementRepository = loanAgreementRepository;
        this.loanableService = loanableService;
    }

    public void receive(String barcode) {
        loanAgreementRepository.softDelete(Barcodes.normalize(barcode));
    }

    public boolean lend(LoanAgreementRegistration loanAgreementRegistration, int lenderId) {

        Optional<Loanable> loanable = loanableService.getLoanable(loanAgreementRegistration.loanable_barcode());

        if (loanable.isEmpty()) return false;

        if (loanable.get().deleted() != null) return false;

        LoanAgreementRegistration normalized = new LoanAgreementRegistration(
                loanAgreementRegistration.loan_time(),
                loanAgreementRegistration.agreed_return_date(),
                Usernames.normalize(loanAgreementRegistration.borrower()),
                loanAgreementRegistration.note(),
                loanable.get().barcode());
        loanAgreementRepository.create(normalized, loanable.get().id(), lenderId);

        return true;
    }

    public boolean changeDate(OffsetDateTime newDate, int loanAgreementId) {

        if (newDate.isAfter(OffsetDateTime.now())) loanAgreementRepository.changeReturnDate(newDate, loanAgreementId);
        else return false;

        return true;
    }

    public ArrayList<LoanAgreement> getAllLoans(int officeId) {

        return loanAgreementRepository.findAll(officeId);
    }
}
