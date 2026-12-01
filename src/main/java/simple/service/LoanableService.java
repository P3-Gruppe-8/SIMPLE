package simple.service;

import java.util.ArrayList;
import java.util.Optional;
import simple.domain.dao.LoanableDAO;
import simple.domain.itemmanagement.Barcodes;
import simple.domain.itemmanagement.Loanable;
import simple.domain.itemmanagement.LoanableRegistration;

public class LoanableService {

    LoanableDAO dao;

    public LoanableService(LoanableDAO dao) {
        this.dao = dao;
    }

    public Optional<Loanable> getLoanable(String barcode) {

        return dao.findByBarcode(Barcodes.normalize(barcode));
    }

    public void create(LoanableRegistration loanableRegistration) {

        ArrayList<Loanable> loanables = dao.findAllByDescriptor(loanableRegistration.descriptorId());

        // finds the lowest unit number that is not in use
        int expected = 1;

        for (Loanable loanable : loanables) {
            if (loanable.unitNumber() == expected) expected++;
            else break;
        }

        dao.create(loanableRegistration, expected);
    }

    public void softDelete(int loanableId, int officeId) {
        dao.softDelete(loanableId, officeId);
    }

    public int getQuantity(int loanableId, int officeId) {
        return dao.findQuantity(loanableId, officeId);
    }
}
