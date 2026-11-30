package simple.domain.dao;

import java.util.ArrayList;
import simple.domain.alert.StockAlert;
import simple.domain.itemmanagement.Descriptor;

public interface StockAlertDAO {
    ArrayList<StockAlert> getAllActiveConsumable(int officeId);

    void checkAndRaiseNewAlert(Descriptor descriptor);

    void checkAndClearAlert(Descriptor descriptor);
}
