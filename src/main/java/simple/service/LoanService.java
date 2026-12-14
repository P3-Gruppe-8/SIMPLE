package simple.service;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Optional;
import simple.dataaccess.dao.LogEntryDAO;
import simple.dataaccess.repository.LoanAgreementRepository;
import simple.domain.exception.ImpossibleDateException;
import simple.domain.exception.NotFoundException;
import simple.domain.itemmanagement.Barcodes;
import simple.domain.itemmanagement.Loanable;
import simple.domain.logging.LogEntry;
import simple.domain.logging.LogEntryType;
import simple.domain.transactionmanagement.LoanAgreement;
import simple.domain.transactionmanagement.LoanAgreementLogEntry;
import simple.domain.transactionmanagement.LoanAgreementRegistration;

public class LoanService {

    LoanAgreementRepository loanAgreementRepository;
    LoanableService loanableService;
    AlertService alertService;
    ITStaffService itStaffService;
    LogEntryDAO logEntryDAO;

    public LoanService(
            LoanAgreementRepository loanAgreementRepository,
            LoanableService loanableService,
            AlertService alertService,
            ITStaffService itStaffService,
            LogEntryDAO logEntryDAO) {
        this.loanAgreementRepository = loanAgreementRepository;
        this.loanableService = loanableService;
        this.alertService = alertService;
        this.itStaffService = itStaffService;
        this.logEntryDAO = logEntryDAO;
    }

    public void receive(String barcode, int officeId, String itStaffUsername) {
        int itStaffId = itStaffService.requireId(itStaffUsername, officeId);

        LoanAgreementLogEntry loanAgreement = loanAgreementRepository.softDelete(Barcodes.normalize(barcode));
        Optional<Loanable> optionalLoanable = loanableService.getLoanable(barcode);

        // Create log entry for deleting a loan agreement.
        // info keeps the due date, so the log can show whether it came back late.
        LogEntry entry = new LogEntry(LogEntryType.LOAN_RETURNED, officeId)
                .itStaff(itStaffId)
                .loan(loanAgreement.id())
                .loanable(loanAgreement.loanableId())
                .borrower(loanAgreement.borrower())
                .info(loanAgreement.agreedReturnDate().toString());
        if (optionalLoanable.isPresent()) {
            entry.descriptor(optionalLoanable.get().descriptor().id());
        }

        logEntryDAO.insert(entry);

        // Check quantity and clear stock alert if quantity is above threshold
        if (!optionalLoanable.isEmpty()) {

            int loanableId = optionalLoanable.get().id();
            int quantity = loanableService.getQuantity(loanableId, officeId);
            alertService.clearStockAlertIfNeeded(loanableId, quantity, officeId);
        }
    }

    public Loanable lend(LoanAgreementRegistration loanAgreementRegistration, int officeId, String itStaffUsername) {

        int itStaffId = itStaffService.requireId(itStaffUsername, officeId);
        Optional<Loanable> loanable = loanableService.getLoanable(loanAgreementRegistration.loanableBarcode());

        if (loanable.isEmpty() || loanable.get().descriptor().officeId() != officeId) {
            throw new NotFoundException("Loanable not found");
        }

        if (loanable.get().deleted() != null) throw new NotFoundException("Loanable has been deleted");

        if (!loanAgreementRegistration.agreedReturnDate().isAfter(OffsetDateTime.now())) {
            throw new ImpossibleDateException("The return date must be in the future");
        }

        LoanAgreementLogEntry loanAgreement = loanAgreementRepository.create(
                loanAgreementRegistration, loanable.get().id(), itStaffId);

        // Create log entry for making a loan agreement.
        // info keeps the due date, since extending the loan changes it on the loan.
        LogEntry entry = new LogEntry(LogEntryType.LOAN_CREATED, officeId)
                .itStaff(itStaffId)
                .loan(loanAgreement.id())
                .descriptor(loanable.get().descriptor().id())
                .loanable(loanAgreement.loanableId())
                .borrower(loanAgreement.borrower())
                .info(loanAgreement.agreedReturnDate().toString());

        logEntryDAO.insert(entry);

        // Check quantity and clear stock alert if quantity is above threshold
        int loanableId = loanable.get().id();
        int quantity = loanableService.getQuantity(loanableId, officeId);
        alertService.raiseStockAlertIfNeeded(loanableId, quantity, officeId);

        return loanable.get();
    }

    public void changeDate(OffsetDateTime newDate, int loanAgreementId, int officeId, String itStaffUsername) {
        int itStaffId = itStaffService.requireId(itStaffUsername, officeId);

        if (!newDate.isAfter(OffsetDateTime.now())) {
            throw new ImpossibleDateException("The return date must be in the future");
        }

        loanAgreementRepository.changeReturnDate(newDate, loanAgreementId);
        LoanAgreement loanAgreement =
                loanAgreementRepository.findById(loanAgreementId).orElseThrow();
        Loanable loanable = loanAgreement.loanable();

        // Create log entry for extending a loan agreement
        logEntryDAO.insert(new LogEntry(LogEntryType.LOAN_EXTENDED, officeId)
                .loan(loanAgreementId)
                .itStaff(itStaffId)
                .descriptor(loanable.descriptor().id())
                .loanable(loanable.id())
                .borrower(loanAgreement.borrower())
                .info(newDate.toString()));

        alertService.clearLoanAlertIfNeeded(loanAgreement, officeId);
    }

    public ArrayList<LoanAgreement> getAllLoans(int officeId) {

        return loanAgreementRepository.findAll(officeId);
    }

    public Optional<LoanAgreement> getOneLoan(String barcode, int officeId) {

        return loanAgreementRepository.findActiveByBarcode(Barcodes.normalize(barcode), officeId);
    }
}
