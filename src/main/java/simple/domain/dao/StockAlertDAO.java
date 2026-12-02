package simple.domain.dao;

import java.util.ArrayList;
import simple.domain.alert.StockAlert;
import simple.domain.itemmanagement.Descriptor;

public interface StockAlertDAO {
    ArrayList<StockAlert> getAllActive(int officeId);

    // For consumable descriptors
    void raiseAlertIfNeeded(Descriptor descriptor);

    void clearAlertIfNeeded(Descriptor descriptor);

    // For loanable descriptors
    void raiseAlertIfNeeded(int loanableId, int quantityOnShelf, int officeId);

    void clearAlertIfNeeded(int loanableId, int quantityOnShelf, int officeId);
}
