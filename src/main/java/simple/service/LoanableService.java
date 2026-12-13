package simple.service;

import java.util.ArrayList;
import java.util.Optional;
import simple.dataaccess.dao.LoanableDAO;
import simple.dataaccess.dao.LogEntryDAO;
import simple.domain.itemmanagement.Barcodes;
import simple.domain.itemmanagement.Loanable;
import simple.domain.itemmanagement.LoanableLogEntry;
import simple.domain.itemmanagement.LoanableRegistration;
import simple.domain.logging.LogEntry;
import simple.domain.logging.LogEntryType;

public class LoanableService {

    LoanableDAO loanableDao;
    AlertService alertService;
    ITStaffService itStaffService;
    LogEntryDAO logEntryDAO;

    public LoanableService(
            LoanableDAO loanableDao,
            AlertService alertService,
            ITStaffService itStaffService,
            LogEntryDAO logEntryDAO) {
        this.loanableDao = loanableDao;
        this.alertService = alertService;
        this.itStaffService = itStaffService;
        this.logEntryDAO = logEntryDAO;
    }

    public Optional<Loanable> getLoanable(String barcode) {

        return loanableDao.findByBarcode(Barcodes.normalize(barcode));
    }

    public void create(LoanableRegistration loanableRegistration, int officeId, String itStaffUsername) {
        int itStaffId = itStaffService.requireId(itStaffUsername, officeId);
        ArrayList<Loanable> loanables = loanableDao.findAllByDescriptor(loanableRegistration.descriptorId());

        // finds the lowest unit number that is not in use
        int expected = 1;

        for (Loanable loanable : loanables) {
            if (loanable.unitNumber() == expected)
                expected++;
            else
                break;
        }

        LoanableLogEntry loanable = loanableDao.create(loanableRegistration, expected);

        // Create log entry for creation of a loanable
        LogEntry entry = new LogEntry(LogEntryType.LOANABLE_CREATED, officeId)
                .itStaff(itStaffId)
                .descriptor(loanable.descriptorId())
                .loanable(loanable.id());

        logEntryDAO.insert(entry);

        // Check quantity and clear stock alert if quantity is above threshold
        Optional<Loanable> optionalLoanable = getLoanable(loanableRegistration.barcode());

        if (!optionalLoanable.isEmpty()) {

            int loanableId = optionalLoanable.get().id();
            int quantity = getQuantity(loanableId, officeId);
            alertService.clearStockAlertIfNeeded(loanableId, quantity, officeId);
        }
    }

    public void softDelete(int loanableId, int officeId, String itStaffUsername) {
        int itStaffId = itStaffService.requireId(itStaffUsername, officeId);
        LoanableLogEntry loanable = loanableDao.softDelete(loanableId, officeId);

        // Create log entry for creation of a loanable
        LogEntry entry = new LogEntry(LogEntryType.LOANABLE_DELETED, officeId)
                .itStaff(itStaffId)
                .descriptor(loanable.descriptorId())
                .loanable(loanable.id());

        logEntryDAO.insert(entry);

        // Check quantity and raise stock alert if quantity is below threshold
        int quantity = getQuantity(loanableId, officeId);
        alertService.raiseStockAlertIfNeeded(loanableId, quantity, officeId);
    }

    int getQuantity(int loanableId, int officeId) {
        return loanableDao.findQuantity(loanableId, officeId);
    }
}
