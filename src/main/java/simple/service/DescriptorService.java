package simple.service;

import java.util.Optional;

import simple.domain.alert.AlertOverview;
import simple.domain.itemmanagement.Descriptor;
import simple.domain.repository.DescriptorRepository;
import simple.presentation.ConsumableRegistration;

public class DescriptorService {
    private final DescriptorRepository descriptorRepository;
    private final AlertService alertService;

    public DescriptorService(DescriptorRepository descriptorRepository, AlertService alertService) {
        this.descriptorRepository = descriptorRepository;
        this.alertService = alertService;
    }

    public Optional<Descriptor> findByBarcode(String barcode, int officeId) {
        return descriptorRepository.findByBarcode(barcode, officeId);
    }

    public Optional<Descriptor> writeOff(String barcode, int officeId, int amount) {
        Optional<Descriptor> optionalChangedDescriptor = descriptorRepository.changeQuantity(barcode, officeId,
                -amount);
        if (!optionalChangedDescriptor.isEmpty()) {

            // Convert from optional to descriptor
            Descriptor changedDescriptor = optionalChangedDescriptor.get();

            // Raise stock alert if needed
            alertService.checkAndRaiseStockAlert(changedDescriptor);

        }
        return optionalChangedDescriptor;
    }

    public Optional<Descriptor> restock(String barcode, int officeId, int amount) {
        Optional<Descriptor> optionalChangedDescriptor = descriptorRepository.changeQuantity(barcode, officeId, amount);
        if (!optionalChangedDescriptor.isEmpty()) {

            // Convert from optional to descriptor
            Descriptor changedDescriptor = optionalChangedDescriptor.get();

            // Clear stock alert if needed
            alertService.checkAndClearStockAlert(changedDescriptor);
        }
        return optionalChangedDescriptor;
    }

    public Optional<Descriptor> deregister(String barcode, int officeId) {
        Optional<Descriptor> descriptor = descriptorRepository.findByBarcode(barcode, officeId);
        if (descriptor.isPresent()) {
            descriptorRepository.softDelete(descriptor.get().id(), officeId);
        }
        return descriptor;
    }

    public void registerConsumable(
            ConsumableRegistration consumableRegistration, int officeId) {
        String descriptorName = consumableRegistration.name();
        Boolean isLoanable = false;
        String infoField = null;
        String barcode = consumableRegistration.barcode();
        String shelfName = consumableRegistration.shelf();
        int minQuantity = consumableRegistration.minQuantity();
        descriptorRepository.createNew(
                    descriptorName,
                    isLoanable,
                    infoField,
                    officeId,
                    barcode,
                    shelfName,
                    minQuantity);
    }

    public void getItemDetails(String barcode) {
    }

    public void removeShelf(String barcode, int shelf_id) {
    }

    public void addShelf(String barcode, int shelf_id) {
    }
}
