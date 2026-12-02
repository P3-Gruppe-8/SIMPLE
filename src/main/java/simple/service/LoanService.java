package simple.service;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Optional;

import simple.dataaccess.jdbc.JdbcLogEntryDAO;
import simple.domain.employee.ITStaff;
import simple.domain.itemmanagement.Barcodes;
import simple.domain.itemmanagement.Loanable;
import simple.domain.logging.LogEntry;
import simple.domain.logging.LogEntryType;
import simple.domain.repository.LoanAgreementRepository;
import simple.domain.transactionmanagement.LoanAgreement;
import simple.domain.transactionmanagement.LoanAgreementRegistration;

public class LoanService {

    private final LoanAgreementRepository loanAgreementRepository;
    private final LoanableService loanableService;
    private final ITStaffService itStaffService;

    public LoanService(LoanAgreementRepository loanAgreementRepository, LoanableService loanableService,
            ITStaffService itStaffService) {
        this.loanAgreementRepository = loanAgreementRepository;
        this.loanableService = loanableService;
        this.itStaffService = itStaffService;

    }

    public void receive(String barcode) {
        
        loanAgreementRepository.softDelete(Barcodes.normalize(barcode));

    }

    public boolean lend(LoanAgreementRegistration loanAgreementRegistration, int lenderId, String itStaffUsername,
            int officeId) {

        Optional<Loanable> loanable = loanableService.getLoanable(loanAgreementRegistration.loanableBarcode());

        if (loanable.isEmpty())
            return false;

        if (loanable.get().deleted() != null)
            return false;

        LoanAgreement loanAgreement = loanAgreementRepository.create(loanAgreementRegistration, loanable.get().id(),
                lenderId);

        // Create log entry for making a loan agreement
        Optional<ITStaff> itStaff = itStaffService.findByUsername(itStaffUsername, officeId);

        LogEntry entry = new LogEntry(LogEntryType.LOAN_CREATED, officeId)
                .itStaff(itStaff.get().id())
                .loan(loanAgreement.id()).loanable(loanAgreement.loanable().id()).borrower(loanAgreement.borrower());

        JdbcLogEntryDAO.insert(entry);

        return true;
    }

    public boolean changeDate(OffsetDateTime newDate, int loanAgreementId) {

        if (newDate.isAfter(OffsetDateTime.now()))
            loanAgreementRepository.changeReturnDate(newDate, loanAgreementId);
        else
            return false;

        return true;
    }

    public ArrayList<LoanAgreement> getAllLoans(int officeId) {

        return loanAgreementRepository.findAll(officeId);
    }
}
