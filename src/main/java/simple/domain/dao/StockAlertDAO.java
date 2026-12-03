package simple.domain.dao;

import java.util.ArrayList;
import java.util.Optional;

import simple.domain.alert.StockAlert;
import simple.domain.alert.StockAlertLogEntry;
import simple.domain.itemmanagement.Descriptor;

public interface StockAlertDAO {
    ArrayList<StockAlert> getAllActive(int officeId);

    // For consumable descriptors
    Optional<StockAlertLogEntry> raiseAlertIfNeeded(Descriptor descriptor);

    Optional<StockAlertLogEntry> clearAlertIfNeeded(Descriptor descriptor);

    // For loanable descriptors
    Optional<StockAlertLogEntry> raiseAlertIfNeeded(int loanableId, int quantityOnShelf, int officeId);

    Optional<StockAlertLogEntry> clearAlertIfNeeded(int loanableId, int quantityOnShelf, int officeId);
}
