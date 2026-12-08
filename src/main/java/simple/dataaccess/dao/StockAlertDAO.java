package simple.dataaccess.dao;

import java.util.ArrayList;
import java.util.Optional;
import simple.domain.alert.StockAlert;
import simple.domain.itemmanagement.Descriptor;

public interface StockAlertDAO {
    ArrayList<StockAlert> getAllActive(int officeId);

    // For consumable descriptors
    Optional<StockAlert> raiseAlertIfNeeded(Descriptor descriptor);

    Optional<StockAlert> clearAlertIfNeeded(Descriptor descriptor);

    // For loanable descriptors
    Optional<StockAlert> raiseAlertIfNeeded(int loanableId, int quantityOnShelf, int officeId);

    Optional<StockAlert> clearAlertIfNeeded(int loanableId, int quantityOnShelf, int officeId);
}
