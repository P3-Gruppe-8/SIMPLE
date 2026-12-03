package simple.service;

import java.util.ArrayList;
import java.util.Optional;
import simple.dataaccess.jdbc.JdbcLogEntryDAO;
import simple.domain.alert.AlertOverview;
import simple.domain.alert.LoanAlert;
import simple.domain.alert.LoanAlertLogEntry;
import simple.domain.alert.StockAlert;
import simple.domain.alert.StockAlertLogEntry;
import simple.domain.dao.LoanAlertDAO;
import simple.domain.dao.StockAlertDAO;
import simple.domain.itemmanagement.Descriptor;
import simple.domain.logging.LogEntry;
import simple.domain.logging.LogEntryType;

public class AlertService {
    private final StockAlertDAO stockAlertDAO;
    private final LoanAlertDAO loanAlertDAO;

    public AlertService(StockAlertDAO stockAlertDAO, LoanAlertDAO loanAlertDAO) {
        this.stockAlertDAO = stockAlertDAO;
        this.loanAlertDAO = loanAlertDAO;
    }

    public void raiseLoanAlertsIfNeeded(int officeId) {

        ArrayList<LoanAlert> loanAlerts = loanAlertDAO.raiseAlertsIfNeeded(officeId);

        // Create log entries for raised loan alerts
        for (LoanAlert l : loanAlerts) {
            JdbcLogEntryDAO.insert(new LogEntry(LogEntryType.RAISED_LOAN_ALERT, officeId)
                    .loan(l.loanAgreement().id())
                    .loanAlert(l.id()));
        }
    }

    public void clearLoanAlertIfNeeded(int loanAgreementId, int officeId) {
        Optional<LoanAlertLogEntry> loanAlert = loanAlertDAO.clearAlertIfNeeded(loanAgreementId);

        if (loanAlert.isEmpty()) {
            return;
        }

        JdbcLogEntryDAO.insert(new LogEntry(LogEntryType.CLEARED_LOAN_ALERT, officeId)
                .loan(loanAlert.get().loanAgreementId())
                .loanAlert(loanAlert.get().id()));

    }

    public void raiseStockAlertIfNeeded(Descriptor descriptor) {
        requireConsumable(descriptor);
        Optional<StockAlertLogEntry> stockAlert = stockAlertDAO.raiseAlertIfNeeded(descriptor);

        if (stockAlert.isEmpty()) {
            return;
        }

        // Create log entry for raised comsoumeable stock alert
        JdbcLogEntryDAO.insert(new LogEntry(LogEntryType.RAISED_STOCK_ALERT, descriptor.officeId())
                .descriptor(stockAlert.get().descriptorId())
                .stockAlert(stockAlert.get().id()));
    }

    public void clearStockAlertIfNeeded(Descriptor descriptor) {
        requireConsumable(descriptor);
        Optional<StockAlertLogEntry> stockAlert = stockAlertDAO.clearAlertIfNeeded(descriptor);

        if (stockAlert.isEmpty()) {
            return;
        }

        // Create log entry for cleared comsoumeable stock alert
        JdbcLogEntryDAO.insert(new LogEntry(LogEntryType.CLEARED_STOCK_ALERT, descriptor.officeId())
                .descriptor(stockAlert.get().descriptorId())
                .stockAlert(stockAlert.get().id()));
    }

    public void raiseStockAlertIfNeeded(int loanableId, int quantityOnShelf, int officeId) {
        Optional<StockAlertLogEntry> stockAlert = stockAlertDAO.raiseAlertIfNeeded(loanableId, quantityOnShelf,
                officeId);

        if (stockAlert.isEmpty()) {
            return;
        }

        // Create log entry for raised loanable stock alert
        JdbcLogEntryDAO.insert(new LogEntry(LogEntryType.RAISED_STOCK_ALERT, officeId)
                .descriptor(stockAlert.get().descriptorId())
                .stockAlert(stockAlert.get().id()));
    }

    public void clearStockAlertIfNeeded(int loanableId, int quantityOnShelf, int officeId) {
        Optional<StockAlertLogEntry> stockAlert = stockAlertDAO.clearAlertIfNeeded(loanableId, quantityOnShelf,
                officeId);

        if (stockAlert.isEmpty()) {
            return;
        }

        // Create log entry for cleared loanable stock alert
        JdbcLogEntryDAO.insert(new LogEntry(LogEntryType.CLEARED_STOCK_ALERT, officeId)
                .descriptor(stockAlert.get().descriptorId())
                .stockAlert(stockAlert.get().id()));
    }

    public AlertOverview getActiveByOfficeId(int officeId) {
        ArrayList<StockAlert> stockAlerts = stockAlertDAO.getAllActive(officeId);
        raiseLoanAlertsIfNeeded(officeId);
        ArrayList<LoanAlert> loanAlerts = loanAlertDAO.getActiveAlerts(officeId);
        return new AlertOverview(stockAlerts, loanAlerts);
    }

    private void requireConsumable(Descriptor descriptor) {
        if (descriptor.isLoanable()) {
            throw new IllegalArgumentException(
                    "Expected a consumable descriptor, but descriptor " + descriptor.id() + " is loanable.");
        }
    }
}
