package simple.service;

import java.util.Optional;
import simple.dataaccess.jdbc.JdbcLogEntryDAO;
import simple.domain.employee.ITStaff;
import simple.domain.itemmanagement.Barcodes;
import simple.domain.itemmanagement.ConsumableRegistration;
import simple.domain.itemmanagement.Descriptor;
import simple.domain.itemmanagement.LoanableDescriptorRegistration;
import simple.domain.logging.LogEntry;
import simple.domain.logging.LogEntryType;
import simple.domain.repository.DescriptorRepository;

public class DescriptorService {
    private final DescriptorRepository descriptorRepository;
    private final AlertService alertService;
    private final ITStaffService itStaffService;

    public DescriptorService(
            DescriptorRepository descriptorRepository, AlertService alertService, ITStaffService itStaffService) {
        this.descriptorRepository = descriptorRepository;
        this.alertService = alertService;
        this.itStaffService = itStaffService;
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

            // Create log entry for write-off
            JdbcLogEntryDAO.insert(new LogEntry(LogEntryType.WRITEOFF, officeId)
                    .descriptor(changedDescriptor.id())
                    .quantity(-amount));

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

            // Create log entry for restock
            JdbcLogEntryDAO.insert(new LogEntry(LogEntryType.RESTOCK, officeId)
                    .descriptor(changedDescriptor.id())
                    .quantity(amount));

            // Clear stock alert if needed
            alertService.clearStockAlertIfNeeded(changedDescriptor);
        }
        return optionalChangedDescriptor;
    }

    public Optional<Descriptor> deregisterConsumable(String barcode, int officeId, String itStaffUsername) {
        Optional<Descriptor> descriptor = descriptorRepository.findByBarcode(Barcodes.normalize(barcode), officeId);
        if (descriptor.isPresent()) {
            descriptorRepository.softDelete(descriptor.get().id(), officeId);

            // Log entry for delete descriptor
            Optional<ITStaff> itStaff = itStaffService.findByUsername(itStaffUsername, officeId);

            LogEntry entry = new LogEntry(LogEntryType.CONSUMABLE_DESCRIPTOR_DELETED, officeId)
                    .descriptor(descriptor.get().id())
                    .itStaff(itStaff.get().id());

            JdbcLogEntryDAO.insert(entry);
        }
        return descriptor;
    }

    public void registerConsumable(
            ConsumableRegistration consumableRegistration, int officeId, String itStaffUsername) {
        String descriptorName = consumableRegistration.name();
        Boolean isLoanable = false;
        String infoField = null;
        String barcode = consumableRegistration.barcode();
        String shelfName = consumableRegistration.shelf();
        int minQuantity = consumableRegistration.minQuantity();
        Descriptor descriptor = descriptorRepository.createNewConsumableDescriptor(
                descriptorName, isLoanable, infoField, officeId, barcode, shelfName, minQuantity);

        // Create log-entry for registering consumable descriptor
        Optional<ITStaff> itStaff = itStaffService.findByUsername(itStaffUsername, officeId);

        LogEntry entry = new LogEntry(LogEntryType.CONSUMABLE_DESCRIPTOR_CREATED, officeId)
                .descriptor(descriptor.id())
                .itStaff(itStaff.get().id());

        JdbcLogEntryDAO.insert(entry);
    }

    public void registerLoanableDescriptor(
            LoanableDescriptorRegistration registration, int officeId, String itStaffUsername) {

        Descriptor descriptor = descriptorRepository.createLoanableDescriptor(registration, officeId);

        // Create log-entry for registering loanable descriptor
        Optional<ITStaff> itStaff = itStaffService.findByUsername(itStaffUsername, officeId);

        LogEntry entry = new LogEntry(LogEntryType.LOANABLE_DESCRIPTOR_CREATED, officeId)
                .descriptor(descriptor.id())
                .itStaff(itStaff.get().id());

        JdbcLogEntryDAO.insert(entry);
    }

    public void getItemDetails(String barcode) {
    }

    public void removeShelf(String barcode, int shelf_id) {
    }

    public void addShelf(String barcode, int shelf_id) {
    }
}
