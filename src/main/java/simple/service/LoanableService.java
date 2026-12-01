package simple.service;

import java.util.ArrayList;
import java.util.Optional;
import simple.domain.dao.LoanableDAO;
import simple.domain.itemmanagement.Barcodes;
import simple.domain.itemmanagement.Loanable;
import simple.domain.itemmanagement.LoanableRegistration;

public class LoanableService {

    LoanableDAO loanableDao;

    public LoanableService(LoanableDAO loanableDao) {
        this.loanableDao = loanableDao;
    }

    public Optional<Loanable> getLoanable(String barcode) {

        return loanableDao.findByBarcode(Barcodes.normalize(barcode));
    }

    public void create(LoanableRegistration loanableRegistration) {

        ArrayList<Loanable> loanables = loanableDao.findAllByDescriptor(loanableRegistration.descriptorId());

        // finds the lowest unit number that is not in use
        int expected = 1;

        for (Loanable loanable : loanables) {
            if (loanable.unitNumber() == expected) expected++;
            else break;
        }

        loanableDao.create(loanableRegistration, expected);
    }

    void softDelete(int loanableId, int officeId) {
        loanableDao.softDelete(loanableId, officeId);
    }

    int getQuantity(int loanableId, int officeId) {
        return loanableDao.findQuantity(loanableId, officeId);
    }
}
