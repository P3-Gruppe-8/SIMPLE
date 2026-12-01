package simple.service;

import java.util.ArrayList;
import simple.domain.alert.StockAlert;
import simple.domain.dao.StockAlertDAO;
import simple.domain.itemmanagement.Descriptor;

/** Remembers which check it was asked to do instead of changing the database. */
class FakeStockAlertDAO implements StockAlertDAO {

    Descriptor checkedForRaise;
    Descriptor checkedForClear;

    @Override
    public void checkAndRaiseNewAlert(Descriptor descriptor) {
        checkedForRaise = descriptor;
    }

    @Override
    public void checkAndClearAlert(Descriptor descriptor) {
        checkedForClear = descriptor;
    }

    @Override
    public ArrayList<StockAlert> getAllActive(int officeId) {
        throw new UnsupportedOperationException();
    }
}
