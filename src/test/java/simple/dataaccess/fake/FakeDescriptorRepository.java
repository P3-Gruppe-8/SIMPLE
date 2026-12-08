package simple.dataaccess.fake;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import simple.dataaccess.repository.DescriptorRepository;
import simple.domain.itemmanagement.Barcodes;
import simple.domain.itemmanagement.ConsumableRegistration;
import simple.domain.itemmanagement.Descriptor;
import simple.domain.itemmanagement.LoanableDescriptorRegistration;

public class FakeDescriptorRepository implements DescriptorRepository {
    private record Barcode(String barcode, int descriptorId) {}

    private final ArrayList<Descriptor> descriptors = new ArrayList<>();
    private final ArrayList<Barcode> barcodes = new ArrayList<>();
    private int nextId = 1;

    // these are just used when setting up the tests
    public Descriptor seedConsumable(String name, int quantity, String barcode, int officeId) {
        Descriptor descriptor = new Descriptor(nextId++, name, false, quantity, null, null, officeId);
        descriptors.add(descriptor);
        barcodes.add(new Barcode(Barcodes.normalize(barcode), descriptor.id()));
        return descriptor;
    }

    // these are just used when setting up the tests
    public Descriptor seedLoanableDescriptor(String name, int officeId) {
        Descriptor descriptor = new Descriptor(nextId++, name, true, 0, null, null, officeId);
        descriptors.add(descriptor);
        return descriptor;
    }

    // also used by the fakes that point at descriptors
    public Optional<Descriptor> findById(int descriptorId) {
        for (Descriptor descriptor : descriptors) {
            if (descriptor.id() == descriptorId) {
                return Optional.of(descriptor);
            }
        }
        return Optional.empty();
    }

    @Override
    public Optional<Descriptor> changeQuantity(String barcode, int officeId, int delta) {
        Optional<Descriptor> found = findByBarcode(barcode, officeId);
        if (found.isEmpty()) {
            return Optional.empty();
        }
        Descriptor old = found.get();
        Descriptor changed = new Descriptor(
                old.id(),
                old.name(),
                old.isLoanable(),
                old.quantity() + delta,
                old.infoField(),
                old.infoTemplate(),
                officeId);
        descriptors.set(descriptors.indexOf(old), changed);
        return Optional.of(changed);
    }

    @Override
    public Optional<Descriptor> findByBarcode(String barcode, int officeId) {
        for (Barcode b : barcodes) {
            if (b.barcode().equals(barcode)) {
                Optional<Descriptor> descriptor = findInOffice(b.descriptorId(), officeId);
                if (descriptor.isPresent()) {
                    return descriptor;
                }
            }
        }
        return Optional.empty();
    }

    @Override
    public List<String> findBarcodes(int descriptorId, int officeId) {
        ArrayList<String> result = new ArrayList<>();
        if (findInOffice(descriptorId, officeId).isEmpty()) {
            return result;
        }
        for (Barcode b : barcodes) {
            if (b.descriptorId() == descriptorId) {
                result.add(b.barcode());
            }
        }
        return result;
    }

    @Override
    public boolean softDelete(int descriptorId, int officeId) {
        Optional<Descriptor> descriptor = findInOffice(descriptorId, officeId);
        if (descriptor.isEmpty()) {
            return false;
        }
        for (String barcode : findBarcodes(descriptorId, officeId)) {
            removeBarcode(barcode, descriptorId);
        }
        descriptors.remove(descriptor.get());
        return true;
    }

    // The SQL also deletes the units in the same transaction. That is integration tested, so no unit IDs here.
    @Override
    public List<Integer> softDeleteLoanableDescriptor(int descriptorId, int officeId) {
        Optional<Descriptor> descriptor = findInOffice(descriptorId, officeId);
        if (descriptor.isPresent()) {
            descriptors.remove(descriptor.get());
        }
        return new ArrayList<>();
    }

    @Override
    public Descriptor createNewConsumableDescriptor(ConsumableRegistration registration, int officeId) {
        Descriptor descriptor = new Descriptor(nextId++, registration.name(), false, 0, null, null, officeId);
        descriptors.add(descriptor);
        barcodes.add(new Barcode(registration.barcode(), descriptor.id()));
        return descriptor;
    }

    @Override
    public Descriptor createLoanableDescriptor(LoanableDescriptorRegistration registration, int officeId) {
        Descriptor descriptor =
                new Descriptor(nextId++, registration.name(), true, 0, null, registration.infoTemplate(), officeId);
        descriptors.add(descriptor);
        return descriptor;
    }

    @Override
    public Optional<Descriptor> addBarcode(int descriptorId, String barcode, int officeId) {
        Optional<Descriptor> descriptor = findInOffice(descriptorId, officeId);
        if (descriptor.isEmpty() || descriptor.get().isLoanable()) {
            return Optional.empty();
        }
        barcodes.add(new Barcode(barcode, descriptorId));
        return descriptor;
    }

    @Override
    public boolean deleteBarcode(int descriptorId, String barcode, int officeId) {
        if (!findBarcodes(descriptorId, officeId).contains(barcode)) {
            return false;
        }
        removeBarcode(barcode, descriptorId);
        return true;
    }

    private void removeBarcode(String barcode, int descriptorId) {
        for (int i = 0; i < barcodes.size(); i++) {
            if (barcodes.get(i).barcode().equals(barcode) && barcodes.get(i).descriptorId() == descriptorId) {
                barcodes.remove(i);
                return;
            }
        }
    }

    private Optional<Descriptor> findInOffice(int descriptorId, int officeId) {
        Optional<Descriptor> descriptor = findById(descriptorId);
        if (descriptor.isPresent() && descriptor.get().officeId() == officeId) {
            return descriptor;
        }
        return Optional.empty();
    }
}
