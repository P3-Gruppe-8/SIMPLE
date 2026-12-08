package simple.service;

import java.util.List;
import java.util.Optional;
import simple.dataaccess.dao.LogEntryDAO;
import simple.dataaccess.repository.DescriptorRepository;
import simple.domain.itemmanagement.Barcodes;
import simple.domain.itemmanagement.ConsumableRegistration;
import simple.domain.itemmanagement.Descriptor;
import simple.domain.itemmanagement.LoanableDescriptorRegistration;
import simple.domain.logging.LogEntry;
import simple.domain.logging.LogEntryType;

public class DescriptorService {
    private final DescriptorRepository descriptorRepository;
    private final AlertService alertService;
    private final ITStaffService itStaffService;
    private final LogEntryDAO logEntryDAO;

    public DescriptorService(
            DescriptorRepository descriptorRepository,
            AlertService alertService,
            ITStaffService itStaffService,
            LogEntryDAO logEntryDAO) {
        this.descriptorRepository = descriptorRepository;
        this.alertService = alertService;
        this.itStaffService = itStaffService;
        this.logEntryDAO = logEntryDAO;
    }

    public Optional<Descriptor> findByBarcode(String barcode, int officeId) {
        return descriptorRepository.findByBarcode(Barcodes.normalize(barcode), officeId);
    }

    public List<String> findBarcodes(int descriptorId, int officeId) {
        return descriptorRepository.findBarcodes(descriptorId, officeId);
    }

    public Optional<Descriptor> writeOff(String barcode, int officeId, int amount) {
        Optional<Descriptor> optionalChangedDescriptor =
                descriptorRepository.changeQuantity(Barcodes.normalize(barcode), officeId, -amount);
        if (!optionalChangedDescriptor.isEmpty()) {

            // Convert from optional to descriptor
            Descriptor changedDescriptor = optionalChangedDescriptor.get();

            // Create log entry for write-off
            logEntryDAO.insert(new LogEntry(LogEntryType.WRITEOFF, officeId)
                    .descriptor(changedDescriptor.id())
                    .quantity(-amount));

            // Raise stock alert if needed
            alertService.raiseStockAlertIfNeeded(changedDescriptor);
        }
        return optionalChangedDescriptor;
    }

    public Optional<Descriptor> restock(String barcode, int officeId, int amount) {
        Optional<Descriptor> optionalChangedDescriptor =
                descriptorRepository.changeQuantity(Barcodes.normalize(barcode), officeId, amount);
        if (!optionalChangedDescriptor.isEmpty()) {

            // Convert from optional to descriptor
            Descriptor changedDescriptor = optionalChangedDescriptor.get();

            // Create log entry for restock
            logEntryDAO.insert(new LogEntry(LogEntryType.RESTOCK, officeId)
                    .descriptor(changedDescriptor.id())
                    .quantity(amount));

            // Clear stock alert if needed
            alertService.clearStockAlertIfNeeded(changedDescriptor);
        }
        return optionalChangedDescriptor;
    }

    public Optional<Descriptor> deregisterConsumable(String barcode, int officeId, String itStaffUsername) {
        int itStaffId = itStaffService.requireId(itStaffUsername, officeId);
        Optional<Descriptor> descriptor = descriptorRepository.findByBarcode(Barcodes.normalize(barcode), officeId);
        if (descriptor.isPresent()) {
            descriptorRepository.softDelete(descriptor.get().id(), officeId);

            // Log entry for delete descriptor
            LogEntry entry = new LogEntry(LogEntryType.CONSUMABLE_DESCRIPTOR_DELETED, officeId)
                    .descriptor(descriptor.get().id())
                    .itStaff(itStaffId);

            logEntryDAO.insert(entry);
        }
        return descriptor;
    }

    public void deregisterLoanableDescriptor(int descriptorId, int officeId, String itStaffUsername) {
        int itStaffId = itStaffService.requireId(itStaffUsername, officeId);
        List<Integer> loanableIds = descriptorRepository.softDeleteLoanableDescriptor(descriptorId, officeId);

        for (int loanableId : loanableIds) {
            logEntryDAO.insert(new LogEntry(LogEntryType.LOANABLE_DELETED, officeId)
                    .descriptor(descriptorId)
                    .loanable(loanableId)
                    .itStaff(itStaffId));
        }
        logEntryDAO.insert(new LogEntry(LogEntryType.LOANABLE_DESCRIPTOR_DELETED, officeId)
                .descriptor(descriptorId)
                .itStaff(itStaffId));
    }

    public void registerConsumable(ConsumableRegistration registration, int officeId, String itStaffUsername) {
        int itStaffId = itStaffService.requireId(itStaffUsername, officeId);
        Descriptor descriptor = descriptorRepository.createNewConsumableDescriptor(registration, officeId);

        // Create log-entry for registering consumable descriptor
        LogEntry entry = new LogEntry(LogEntryType.CONSUMABLE_DESCRIPTOR_CREATED, officeId)
                .descriptor(descriptor.id())
                .itStaff(itStaffId);

        logEntryDAO.insert(entry);
    }

    public void registerLoanableDescriptor(
            LoanableDescriptorRegistration registration, int officeId, String itStaffUsername) {

        int itStaffId = itStaffService.requireId(itStaffUsername, officeId);
        Descriptor descriptor = descriptorRepository.createLoanableDescriptor(registration, officeId);

        // Create log-entry for registering loanable descriptor
        LogEntry entry = new LogEntry(LogEntryType.LOANABLE_DESCRIPTOR_CREATED, officeId)
                .descriptor(descriptor.id())
                .itStaff(itStaffId);

        logEntryDAO.insert(entry);
    }

    public Optional<Descriptor> addBarcode(int descriptorId, String barcode, int officeId, String itStaffUsername) {
        int itStaffId = itStaffService.requireId(itStaffUsername, officeId);
        String normalizedBarcode = Barcodes.normalize(barcode);
        Optional<Descriptor> descriptor = descriptorRepository.addBarcode(descriptorId, normalizedBarcode, officeId);
        if (descriptor.isPresent()) {
            logEntryDAO.insert(new LogEntry(LogEntryType.BARCODE_ADDED, officeId)
                    .descriptor(descriptorId)
                    .itStaff(itStaffId)
                    .info(normalizedBarcode));
        }
        return descriptor;
    }

    public boolean deleteBarcode(int descriptorId, String barcode, int officeId, String itStaffUsername) {
        int itStaffId = itStaffService.requireId(itStaffUsername, officeId);
        String normalizedBarcode = Barcodes.normalize(barcode);
        boolean deleted = descriptorRepository.deleteBarcode(descriptorId, normalizedBarcode, officeId);
        if (deleted) {
            logEntryDAO.insert(new LogEntry(LogEntryType.BARCODE_DELETED, officeId)
                    .descriptor(descriptorId)
                    .itStaff(itStaffId)
                    .info(normalizedBarcode));
        }
        return deleted;
    }

    public void getItemDetails(String barcode) {}
}
