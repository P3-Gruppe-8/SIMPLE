package simple.service;

import java.util.ArrayList;
import java.util.Optional;
import simple.domain.dao.LoanableDAO;
import simple.domain.itemmanagement.Loanable;
import simple.domain.itemmanagement.LoanableRegistration;

/** Keeps loanables in a list instead of the database, and remembers what it was asked to do. */
class FakeLoanableDAO implements LoanableDAO {

    final ArrayList<Loanable> loanables = new ArrayList<>();
    int createdUnitNumber;

    @Override
    public Optional<Loanable> findByBarcode(String barcode) {
        for (Loanable loanable : loanables) {
            if (loanable.barcode().equals(barcode)) {
                return Optional.of(loanable);
            }
        }
        return Optional.empty();
    }

    @Override
    public ArrayList<Loanable> findAllByDescriptor(int descriptorId) {
        return loanables;
    }

    @Override
    public void create(LoanableRegistration loanableRegistration, int unitNumber) {
        createdUnitNumber = unitNumber;
    }

    @Override
    public void softDelete(int loanableId, int officeId) {
        throw new UnsupportedOperationException();
    }

    @Override
    public int findQuantity(int loanableId, int officeId) {
        throw new UnsupportedOperationException();
    }
}
