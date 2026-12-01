package simple.service;

import java.util.ArrayList;
import simple.domain.alert.AlertOverview;
import simple.domain.alert.LoanAlert;
import simple.domain.alert.StockAlert;
import simple.domain.dao.LoanAlertDAO;
import simple.domain.dao.StockAlertDAO;
import simple.domain.itemmanagement.Descriptor;

public class AlertService {
    private final StockAlertDAO stockAlertDAO;
    private final LoanAlertDAO loanAlertDAO;

    public AlertService(StockAlertDAO stockAlertDAO, LoanAlertDAO loanAlertDAO) {
        this.stockAlertDAO = stockAlertDAO;
        this.loanAlertDAO = loanAlertDAO;
    }

    public AlertOverview getActiveByOfficeId(int officeId) {
        ArrayList<StockAlert> stockAlerts = stockAlertDAO.getAllActive(officeId);
        ArrayList<LoanAlert> loanAlerts = loanAlertDAO.getActiveAlerts(officeId);
        return new AlertOverview(stockAlerts, loanAlerts);
    }

    public void raiseStockAlertIfNeeded(Descriptor descriptor) {
        requireConsumable(descriptor);
        stockAlertDAO.raiseAlertIfNeeded(descriptor);
    }

    public void clearStockAlertIfNeeded(Descriptor descriptor) {
        requireConsumable(descriptor);
        stockAlertDAO.clearAlertIfNeeded(descriptor);
    }

    public void raiseStockAlertIfNeeded(int loanableId, int quantityOnShelf, int officeId) {
        stockAlertDAO.raiseAlertIfNeeded(loanableId, quantityOnShelf, officeId);
    }

    public void clearStockAlertIfNeeded(int loanableId, int quantityOnShelf, int officeId) {
        stockAlertDAO.clearAlertIfNeeded(loanableId, quantityOnShelf, officeId);
    }

    private void requireConsumable(Descriptor descriptor) {
        if (descriptor.is_loanable()) {
            throw new IllegalArgumentException(
                    "Expected a consumable descriptor, but descriptor "
                            + descriptor.id() + " is loanable.");
        }
    }
}
