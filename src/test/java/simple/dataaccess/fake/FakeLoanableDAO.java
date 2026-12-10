package simple.dataaccess.fake;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Optional;
import simple.dataaccess.dao.LoanableDAO;
import simple.domain.exception.AffectedRowsException;
import simple.domain.itemmanagement.Barcodes;
import simple.domain.itemmanagement.Descriptor;
import simple.domain.itemmanagement.Loanable;
import simple.domain.itemmanagement.LoanableLogEntry;
import simple.domain.itemmanagement.LoanableRegistration;

public class FakeLoanableDAO implements LoanableDAO {
    private final FakeDescriptorRepository descriptors;
    private final FakeLoanTable loanTable;
    private final ArrayList<Loanable> loanables = new ArrayList<>();
    private int nextId = 1;

    public FakeLoanableDAO(FakeDescriptorRepository descriptors, FakeLoanTable loanTable) {
        this.descriptors = descriptors;
        this.loanTable = loanTable;
    }

    // these are just used when setting up the tests
    public Loanable seedLoanable(String barcode, int unitNumber, Descriptor descriptor) {
        Loanable loanable = new Loanable(nextId++, Barcodes.normalize(barcode), unitNumber, null, null, descriptor);
        loanables.add(loanable);
        return loanable;
    }

    // also used by the fakes that point at units. Includes deleted units, as the stock alert SQL joins them too.
    public Optional<Loanable> findById(int loanableId) {
        for (Loanable loanable : loanables) {
            if (loanable.id() == loanableId) {
                return Optional.of(loanable);
            }
        }
        return Optional.empty();
    }

    @Override
    public Optional<Loanable> findByBarcode(String barcode) {
        for (Loanable loanable : loanables) {
            if (loanable.barcode().equals(barcode) && loanable.deleted() == null) {
                return Optional.of(loanable);
            }
        }
        return Optional.empty();
    }

    // Sorted by unit number, like the SQL. LoanableService.create needs this to find the lowest free number.
    @Override
    public ArrayList<Loanable> findAllByDescriptor(int descriptorId) {
        ArrayList<Loanable> result = new ArrayList<>();
        for (Loanable loanable : loanables) {
            if (loanable.descriptor().id() == descriptorId && loanable.deleted() == null) {
                result.add(loanable);
            }
        }
        result.sort(Comparator.comparingInt(Loanable::unitNumber));
        return result;
    }

    @Override
    public LoanableLogEntry create(LoanableRegistration registration, int unitNumber) {
        Optional<Descriptor> descriptor = descriptors.findById(registration.descriptorId());
        if (descriptor.isEmpty()) {
            throw new IllegalStateException("Seed descriptor " + registration.descriptorId() + " before its units");
        }
        Loanable loanable = new Loanable(
                nextId++, registration.barcode(), unitNumber, registration.infoField(), null, descriptor.get());
        loanables.add(loanable);
        return toLogEntry(loanable);
    }

    @Override
    public LoanableLogEntry softDelete(int loanableId, int officeId) {
        for (int i = 0; i < loanables.size(); i++) {
            Loanable loanable = loanables.get(i);
            if (loanable.id() == loanableId
                    && loanable.descriptor().officeId() == officeId
                    && loanable.deleted() == null) {
                Loanable deleted = new Loanable(
                        loanable.id(),
                        loanable.barcode(),
                        loanable.unitNumber(),
                        loanable.infoField(),
                        OffsetDateTime.now(),
                        loanable.descriptor());
                loanables.set(i, deleted);
                return toLogEntry(deleted);
            }
        }
        throw new AffectedRowsException("Could not reach and delete a loanable");
    }

    @Override
    public int findQuantity(int loanableId, int officeId) {
        Optional<Loanable> unit = findById(loanableId);
        if (unit.isEmpty()) {
            return 0;
        }
        return findQuantityByDescriptor(unit.get().descriptor().id(), officeId);
    }

    @Override
    public int findQuantityByDescriptor(int descriptorId, int officeId) {
        int quantity = 0;
        for (Loanable loanable : findAllByDescriptor(descriptorId)) {
            if (loanable.descriptor().officeId() == officeId && !loanTable.hasActiveLoan(loanable.id())) {
                quantity++;
            }
        }
        return quantity;
    }

    private LoanableLogEntry toLogEntry(Loanable loanable) {
        return new LoanableLogEntry(
                loanable.id(),
                loanable.barcode(),
                loanable.unitNumber(),
                loanable.infoField(),
                loanable.deleted(),
                loanable.descriptor().id());
    }
}
