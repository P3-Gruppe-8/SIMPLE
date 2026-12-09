package simple.service;

import java.util.ArrayList;
import java.util.Optional;
import simple.dataaccess.dao.LoanAlertDAO;
import simple.dataaccess.dao.LoanableDAO;
import simple.dataaccess.dao.LogEntryDAO;
import simple.dataaccess.dao.StockAlertDAO;
import simple.domain.alert.AlertOverview;
import simple.domain.alert.LoanAlert;
import simple.domain.alert.LoanAlertLogEntry;
import simple.domain.alert.StockAlert;
import simple.domain.itemmanagement.Descriptor;
import simple.domain.logging.LogEntry;
import simple.domain.logging.LogEntryType;
import simple.domain.transactionmanagement.LoanAgreement;

public class AlertService {
    private final StockAlertDAO stockAlertDAO;
    private final LoanAlertDAO loanAlertDAO;
    private final LogEntryDAO logEntryDAO;
    private final LoanableDAO loanableDAO;

    public AlertService(
            StockAlertDAO stockAlertDAO, LoanAlertDAO loanAlertDAO, LogEntryDAO logEntryDAO, LoanableDAO loanableDAO) {
        this.stockAlertDAO = stockAlertDAO;
        this.loanAlertDAO = loanAlertDAO;
        this.logEntryDAO = logEntryDAO;
        this.loanableDAO = loanableDAO;
    }

    public void raiseLoanAlertsIfNeeded(int officeId) {

        ArrayList<LoanAlert> loanAlerts = loanAlertDAO.raiseAlertsIfNeeded(officeId);

        // Create log entries for raised loan alerts
        for (LoanAlert l : loanAlerts) {
            logEntryDAO.insert(new LogEntry(LogEntryType.RAISED_LOAN_ALERT, officeId)
                    .loan(l.loanAgreement().id())
                    .descriptor(l.loanAgreement().loanable().descriptor().id())
                    .loanable(l.loanAgreement().loanable().id())
                    .borrower(l.loanAgreement().borrower())
                    .loanAlert(l.id()));
        }
    }

    public void clearLoanAlertIfNeeded(LoanAgreement loanAgreement, int officeId) {
        Optional<LoanAlertLogEntry> loanAlert = loanAlertDAO.clearAlertIfNeeded(loanAgreement.id());

        if (loanAlert.isEmpty()) {
            return;
        }

        logEntryDAO.insert(new LogEntry(LogEntryType.CLEARED_LOAN_ALERT, officeId)
                .loan(loanAgreement.id())
                .descriptor(loanAgreement.loanable().descriptor().id())
                .loanable(loanAgreement.loanable().id())
                .borrower(loanAgreement.borrower())
                .loanAlert(loanAlert.get().id()));
    }

    public void raiseStockAlertIfNeeded(Descriptor descriptor) {
        requireConsumable(descriptor);
        Optional<StockAlert> stockAlert = stockAlertDAO.raiseAlertIfNeeded(descriptor);

        if (stockAlert.isEmpty()) {
            return;
        }

        // Create log entry for raised comsoumeable stock alert
        logEntryDAO.insert(new LogEntry(LogEntryType.RAISED_STOCK_ALERT, descriptor.officeId())
                .descriptor(stockAlert.get().descriptor().id())
                .stockAlert(stockAlert.get().id())
                .info(String.valueOf(stockAlert.get().minQuantity())));
    }

    public void clearStockAlertIfNeeded(Descriptor descriptor) {
        requireConsumable(descriptor);
        Optional<StockAlert> stockAlert = stockAlertDAO.clearAlertIfNeeded(descriptor);

        if (stockAlert.isEmpty()) {
            return;
        }

        // Create log entry for cleared comsoumeable stock alert
        logEntryDAO.insert(new LogEntry(LogEntryType.CLEARED_STOCK_ALERT, descriptor.officeId())
                .descriptor(stockAlert.get().descriptor().id())
                .stockAlert(stockAlert.get().id())
                .info(String.valueOf(stockAlert.get().minQuantity())));
    }

    public void raiseStockAlertIfNeeded(int loanableId, int quantityOnShelf, int officeId) {
        Optional<StockAlert> stockAlert = stockAlertDAO.raiseAlertIfNeeded(loanableId, quantityOnShelf, officeId);

        if (stockAlert.isEmpty()) {
            return;
        }

        // Create log entry for raised loanable stock alert
        logEntryDAO.insert(new LogEntry(LogEntryType.RAISED_STOCK_ALERT, officeId)
                .descriptor(stockAlert.get().descriptor().id())
                .stockAlert(stockAlert.get().id())
                .info(String.valueOf(stockAlert.get().minQuantity())));
    }

    public void clearStockAlertIfNeeded(int loanableId, int quantityOnShelf, int officeId) {
        Optional<StockAlert> stockAlert = stockAlertDAO.clearAlertIfNeeded(loanableId, quantityOnShelf, officeId);

        if (stockAlert.isEmpty()) {
            return;
        }

        // Create log entry for cleared loanable stock alert
        logEntryDAO.insert(new LogEntry(LogEntryType.CLEARED_STOCK_ALERT, officeId)
                .descriptor(stockAlert.get().descriptor().id())
                .stockAlert(stockAlert.get().id())
                .info(String.valueOf(stockAlert.get().minQuantity())));
    }

    public AlertOverview getActiveByOfficeId(int officeId) {
        ArrayList<StockAlert> stockAlerts = new ArrayList<>();
        for (StockAlert stockAlert : stockAlertDAO.getAllActive(officeId)) {
            stockAlerts.add(withQuantityOnShelf(stockAlert, officeId));
        }
        raiseLoanAlertsIfNeeded(officeId);
        ArrayList<LoanAlert> loanAlerts = loanAlertDAO.getActiveAlerts(officeId);
        return new AlertOverview(stockAlerts, loanAlerts);
    }

    // Loanable descriptors have no saved quantity, so use the number of units on the shelf
    private StockAlert withQuantityOnShelf(StockAlert stockAlert, int officeId) {
        Descriptor descriptor = stockAlert.descriptor();
        if (!descriptor.isLoanable()) {
            return stockAlert;
        }
        int quantity = loanableDAO.findQuantityByDescriptor(descriptor.id(), officeId);
        return stockAlert.withDescriptor(descriptor.withQuantity(quantity));
    }

    private void requireConsumable(Descriptor descriptor) {
        if (descriptor.isLoanable()) {
            throw new IllegalArgumentException(
                    "Expected a consumable descriptor, but descriptor " + descriptor.id() + " is loanable.");
        }
    }
}
