package simple.dataaccess.dao;

import java.util.ArrayList;
import java.util.Optional;
import simple.domain.itemmanagement.Loanable;
import simple.domain.itemmanagement.LoanableLogEntry;
import simple.domain.itemmanagement.LoanableRegistration;

public interface LoanableDAO {

    public Optional<Loanable> findByBarcode(String barcode);

    public ArrayList<Loanable> findAllByDescriptor(int descriptorId);

    public LoanableLogEntry create(LoanableRegistration loanableRegistration, int unitNumber);

    public LoanableLogEntry softDelete(int loanableId, int officeId);

    public int findQuantity(int loanableId, int officeId);

    public int findQuantityByDescriptor(int descriptorId, int officeId);
}
