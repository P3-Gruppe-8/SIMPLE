package simple.service;

import java.util.List;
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
        Optional<Descriptor> optionalChangedDescriptor =
                descriptorRepository.changeQuantity(Barcodes.normalize(barcode), officeId, -amount);
        if (!optionalChangedDescriptor.isEmpty()) {

            // Convert from optional to descriptor
            Descriptor changedDescriptor = optionalChangedDescriptor.get();

            // Create log entry for write-off
            JdbcLogEntryDAO.insert(new LogEntry(LogEntryType.WRITEOFF, officeId)
                    .descriptor(changedDescriptor.id())
                    .quantity(-amount));

            // Raise stock alert if needed
            alertService.checkAndRaiseStockAlert(changedDescriptor);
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
            JdbcLogEntryDAO.insert(new LogEntry(LogEntryType.RESTOCK, officeId)
                    .descriptor(changedDescriptor.id())
                    .quantity(amount));

            // Clear stock alert if needed
            alertService.checkAndClearStockAlert(changedDescriptor);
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

    public void deregisterLoanableDescriptor(int descriptorId, int officeId, String itStaffUsername) {
        List<Integer> unitIds = descriptorRepository.softDeleteLoanableDescriptor(descriptorId, officeId);

        int itStaffId =
                itStaffService.findByUsername(itStaffUsername, officeId).get().id();
        for (int unitId : unitIds) {
            JdbcLogEntryDAO.insert(new LogEntry(LogEntryType.LOANABLE_DELETED, officeId)
                    .descriptor(descriptorId)
                    .loanable(unitId)
                    .itStaff(itStaffId));
        }
        JdbcLogEntryDAO.insert(new LogEntry(LogEntryType.LOANABLE_DESCRIPTOR_DELETED, officeId)
                .descriptor(descriptorId)
                .itStaff(itStaffId));
    }

    public void registerConsumable(ConsumableRegistration registration, int officeId, String itStaffUsername) {
        Descriptor descriptor = descriptorRepository.createConsumable(registration, officeId);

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

    public void getItemDetails(String barcode) {}
}
