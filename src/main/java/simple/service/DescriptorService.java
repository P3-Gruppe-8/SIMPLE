package simple.service;

import java.util.Optional;
import simple.domain.itemmanagement.Barcodes;
import simple.domain.itemmanagement.ConsumableRegistration;
import simple.domain.itemmanagement.Descriptor;
import simple.domain.itemmanagement.LoanableDescriptorRegistration;
import simple.domain.repository.DescriptorRepository;

public class DescriptorService {
    private final DescriptorRepository descriptorRepository;
    private final AlertService alertService;

    public DescriptorService(DescriptorRepository descriptorRepository, AlertService alertService) {
        this.descriptorRepository = descriptorRepository;
        this.alertService = alertService;
    }

    public Optional<Descriptor> findByBarcode(String barcode, int officeId) {
        return descriptorRepository.findByBarcode(Barcodes.normalize(barcode), officeId);
    }

    public Optional<Descriptor> writeOff(String barcode, int officeId, int amount) {
        Optional<Descriptor> optionalChangedDescriptor = descriptorRepository
                .changeQuantity(Barcodes.normalize(barcode), officeId, -amount);
        if (!optionalChangedDescriptor.isEmpty()) {

            // Convert from optional to descriptor
            Descriptor changedDescriptor = optionalChangedDescriptor.get();

            // Raise stock alert if needed
            alertService.raiseStockAlertIfNeeded(changedDescriptor);
        }
        return optionalChangedDescriptor;
    }

    public Optional<Descriptor> restock(String barcode, int officeId, int amount) {
        Optional<Descriptor> optionalChangedDescriptor = descriptorRepository
                .changeQuantity(Barcodes.normalize(barcode), officeId, amount);
        if (!optionalChangedDescriptor.isEmpty()) {

            // Convert from optional to descriptor
            Descriptor changedDescriptor = optionalChangedDescriptor.get();

            // Clear stock alert if needed
            alertService.clearStockAlertIfNeeded(changedDescriptor);
        }
        return optionalChangedDescriptor;
    }

    public Optional<Descriptor> deregister(String barcode, int officeId) {
        Optional<Descriptor> descriptor = descriptorRepository.findByBarcode(Barcodes.normalize(barcode), officeId);
        if (descriptor.isPresent()) {
            descriptorRepository.softDelete(descriptor.get().id(), officeId);
        }
        return descriptor;
    }

    public void registerConsumable(ConsumableRegistration consumableRegistration, int officeId) {
        String descriptorName = consumableRegistration.name();
        Boolean isLoanable = false;
        String infoField = null;
        String barcode = consumableRegistration.barcode();
        String shelfName = consumableRegistration.shelf();
        int minQuantity = consumableRegistration.minQuantity();
        descriptorRepository.createNewConsumableDescriptor(
                descriptorName, isLoanable, infoField, officeId, barcode, shelfName, minQuantity);
    }

    public void registerLoanableDescriptor(LoanableDescriptorRegistration registration, int officeId) {
        descriptorRepository.createLoanableDescriptor(registration, officeId);
    }

    public void getItemDetails(String barcode) {
    }

    public void removeShelf(String barcode, int shelf_id) {
    }

    public void addShelf(String barcode, int shelf_id) {
    }
}
