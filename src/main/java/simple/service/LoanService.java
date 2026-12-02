package simple.service;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Optional;
import simple.domain.itemmanagement.Barcodes;
import simple.domain.itemmanagement.Loanable;
import simple.domain.repository.LoanAgreementRepository;
import simple.domain.transactionmanagement.LoanAgreement;
import simple.domain.transactionmanagement.LoanAgreementRegistration;

public class LoanService {

    LoanAgreementRepository loanAgreementRepository;
    LoanableService loanableService;
    AlertService alertService;
    ITStaffService itStaffService;

    public LoanService(
            LoanAgreementRepository loanAgreementRepository,
            LoanableService loanableService,
            AlertService alertService,
            ITStaffService itStaffService) {
        this.loanAgreementRepository = loanAgreementRepository;
        this.loanableService = loanableService;
        this.alertService = alertService;
        this.itStaffService = itStaffService;
    }

    public void receive(String barcode, int officeId, String itStaffUsername) {
        itStaffService.requireId(itStaffUsername, officeId);
        loanAgreementRepository.softDelete(Barcodes.normalize(barcode));

        // Check quantity and clear stock alert if quantity is above threshold
        Optional<Loanable> optionalLoanable = loanableService.getLoanable(barcode);

        if (!optionalLoanable.isEmpty()) {

            int loanableId = optionalLoanable.get().id();
            int quantity = loanableService.getQuantity(loanableId, officeId);
            alertService.clearStockAlertIfNeeded(loanableId, quantity, officeId);
        }
    }

    public boolean lend(LoanAgreementRegistration loanAgreementRegistration, int lenderId, int officeId) {

        Optional<Loanable> loanable = loanableService.getLoanable(loanAgreementRegistration.loanableBarcode());

        if (loanable.isEmpty()) return false;

        if (loanable.get().deleted() != null) return false;

        loanAgreementRepository.create(loanAgreementRegistration, loanable.get().id(), lenderId);

        // Check quantity and clear stock alert if quantity is above threshold
        Optional<Loanable> optionalLoanable = loanableService.getLoanable(loanAgreementRegistration.loanableBarcode());

        if (!optionalLoanable.isEmpty()) {

            int loanableId = optionalLoanable.get().id();
            int quantity = loanableService.getQuantity(loanableId, officeId);
            alertService.raiseStockAlertIfNeeded(loanableId, quantity, officeId);
        }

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
