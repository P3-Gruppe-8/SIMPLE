package simple.service;

import java.util.Optional;
import simple.domain.exception.QuantityException;
import simple.domain.itemmanagement.ConsumableRegistration;
import simple.domain.itemmanagement.Descriptor;
import simple.domain.itemmanagement.LoanableDescriptorRegistration;
import simple.domain.repository.DescriptorRepository;

/** Has one consumable, "Toner" with id 1 and barcode "111", instead of a database. */
class FakeDescriptorRepository implements DescriptorRepository {

    int quantity = 5;
    boolean deleted = false;

    private Descriptor toner() {
        return new Descriptor(1, "Toner", false, quantity, null, null, 1);
    }

    @Override
    public Optional<Descriptor> findByBarcode(String barcode, int officeId) {
        return barcode.equals("111") ? Optional.of(toner()) : Optional.empty();
    }

    @Override
    public Optional<Descriptor> changeQuantity(String barcode, int officeId, int delta) {
        if (!barcode.equals("111")) {
            return Optional.empty();
        }
        if (quantity + delta < 0) {
            throw new QuantityException("Not enough in stock", null);
        }
        quantity += delta;
        return Optional.of(toner());
    }

    @Override
    public boolean softDelete(int descriptorId, int officeId) {
        deleted = true;
        return true;
    }

    @Override
    public void createConsumable(ConsumableRegistration registration, int officeId) {
        throw new UnsupportedOperationException();
    }

    @Override
    public void createLoanableDescriptor(LoanableDescriptorRegistration registration, int officeId) {
        throw new UnsupportedOperationException();
    }
}
