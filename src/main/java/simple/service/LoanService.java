package simple.service;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Optional;

import io.javalin.compression.LeveledGzipStream;
import simple.dataaccess.jdbc.JdbcLogEntryDAO;
import simple.domain.itemmanagement.Barcodes;
import simple.domain.itemmanagement.Loanable;
import simple.domain.logging.LogEntry;
import simple.domain.logging.LogEntryType;
import simple.domain.repository.LoanAgreementRepository;
import simple.domain.transactionmanagement.LoanAgreement;
import simple.domain.transactionmanagement.LoanAgreementLogEntry;
import simple.domain.transactionmanagement.LoanAgreementRegistration;

public class LoanService {

    LoanAgreementRepository loanAgreementRepository;
    LoanableService loanableService;
    AlertService alertService;
    ITStaffService itStaffService;

    public LoanService(
            LoanAgreementRepository loanAgreementRepository,
            LoanableService loanableService,
            AlertService alertService,
            ITStaffService itStaffService) {
        this.loanAgreementRepository = loanAgreementRepository;
        this.loanableService = loanableService;
        this.alertService = alertService;
        this.itStaffService = itStaffService;
    }

    public void receive(String barcode, int officeId, String itStaffUsername) {
        int itStaffId = itStaffService.requireId(itStaffUsername, officeId);

        LoanAgreementLogEntry loanAgreement = loanAgreementRepository.softDelete(Barcodes.normalize(barcode));

        // Create log entry for deleting a loan agreement
        LogEntry entry = new LogEntry(LogEntryType.LOAN_RETURNED, officeId)
                .itStaff(itStaffId)
                .loan(loanAgreement.id())
                .loanable(loanAgreement.loanableId())
                .borrower(loanAgreement.borrower());

        JdbcLogEntryDAO.insert(entry);

        // Check quantity and clear stock alert if quantity is above threshold
        Optional<Loanable> optionalLoanable = loanableService.getLoanable(barcode);

        if (!optionalLoanable.isEmpty()) {

            int loanableId = optionalLoanable.get().id();
            int quantity = loanableService.getQuantity(loanableId, officeId);
            alertService.clearStockAlertIfNeeded(loanableId, quantity, officeId);
        }
    }

    public boolean lend(
            LoanAgreementRegistration loanAgreementRegistration, int lenderId, int officeId, String itStaffUsername) {

        int itStaffId = itStaffService.requireId(itStaffUsername, officeId);
        Optional<Loanable> loanable = loanableService.getLoanable(loanAgreementRegistration.loanableBarcode());

        if (loanable.isEmpty())
            return false;

        if (loanable.get().deleted() != null)
            return false;

        LoanAgreementLogEntry loanAgreement = loanAgreementRepository.create(
                loanAgreementRegistration, loanable.get().id(), lenderId);

        // Create log entry for making a loan agreement
        LogEntry entry = new LogEntry(LogEntryType.LOAN_CREATED, officeId)
                .itStaff(itStaffId)
                .loan(loanAgreement.id())
                .loanable(loanAgreement.loanableId())
                .borrower(loanAgreement.borrower());

        JdbcLogEntryDAO.insert(entry);

        // Check quantity and clear stock alert if quantity is above threshold
        Optional<Loanable> optionalLoanable = loanableService.getLoanable(loanAgreementRegistration.loanableBarcode());

        if (!optionalLoanable.isEmpty()) {

            int loanableId = optionalLoanable.get().id();
            int quantity = loanableService.getQuantity(loanableId, officeId);
            alertService.raiseStockAlertIfNeeded(loanableId, quantity, officeId);
        }

        return true;
    }

    public boolean changeDate(OffsetDateTime newDate, int loanAgreementId, int officeId, String itStaffUsername) {
        int itStaffId = itStaffService.requireId(itStaffUsername, officeId);

        if (newDate.isAfter(OffsetDateTime.now())) {

            loanAgreementRepository.changeReturnDate(newDate, loanAgreementId);

            // Create log entry for extending a loan agreement
            JdbcLogEntryDAO.insert(new LogEntry(LogEntryType.LOAN_EXTENDED, officeId)
                    .loan(loanAgreementId)
                    .itStaff(itStaffId)
                    .info(newDate.toString()));

            alertService.clearLoanAlertIfNeeded(loanAgreementId, officeId);
        } else
            return false;

        return true;
    }

    public ArrayList<LoanAgreement> getAllLoans(int officeId) {

        return loanAgreementRepository.findAll(officeId);
    }
}
