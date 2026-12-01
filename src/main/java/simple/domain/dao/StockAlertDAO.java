package simple.domain.dao;

import java.util.ArrayList;
import simple.domain.alert.StockAlert;
import simple.domain.itemmanagement.Descriptor;
import simple.domain.itemmanagement.Loanable;

public interface StockAlertDAO {
    ArrayList<StockAlert> getAllActive(int officeId);

    void raiseConsumableAlertIfNeeded(Descriptor descriptor);

    void clearConsumableAlertIfNeeded(Descriptor descriptor);

    void raiseLoanableAlertIfNeeded(Loanable loanable, int quantityOnShelf);

    void clearLoanableAlertIfNeeded(Loanable loanable, int quantityOnShelf);
}
