package simple.service;

import java.util.ArrayList;
import java.util.Optional;
import simple.domain.dao.LoanableDAO;
import simple.domain.itemmanagement.Barcodes;
import simple.domain.itemmanagement.Loanable;
import simple.domain.itemmanagement.LoanableRegistration;

public class LoanableService {

    LoanableDAO loanableDao;
    AlertService alertService;

    public LoanableService(LoanableDAO loanableDao, AlertService alertService) {
        this.loanableDao = loanableDao;
        this.alertService = alertService;
    }

    public Optional<Loanable> getLoanable(String barcode) {

        return loanableDao.findByBarcode(Barcodes.normalize(barcode));
    }

    public void create(LoanableRegistration loanableRegistration, int officeId) {

        ArrayList<Loanable> loanables = loanableDao.findAllByDescriptor(loanableRegistration.descriptorId());

        // finds the lowest unit number that is not in use
        int expected = 1;

        for (Loanable loanable : loanables) {
            if (loanable.unitNumber() == expected)
                expected++;
            else
                break;
        }

        loanableDao.create(loanableRegistration, expected);

        // Check quantity and clear stock alert if quantity is above threshold
        Optional<Loanable> optionalLoanable = getLoanable(loanableRegistration.barcode());

        if (!optionalLoanable.isEmpty()) {

            int loanableId = optionalLoanable.get().id();
            int quantity = getQuantity(loanableId, officeId);
            alertService.clearStockAlertIfNeeded(loanableId, quantity, officeId);
        }
    }

    void softDelete(int loanableId, int officeId) {
        loanableDao.softDelete(loanableId, officeId);

        // Check quantity and raise stock alert if quantity is below threshold
        int quantity = getQuantity(loanableId, officeId);
        alertService.raiseStockAlertIfNeeded(loanableId, quantity, officeId);
    }

    int getQuantity(int loanableId, int officeId) {
        return loanableDao.findQuantity(loanableId, officeId);
    }
}
