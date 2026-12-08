package simple.dataaccess.fake;

import java.util.ArrayList;
import java.util.Optional;
import simple.domain.alert.StockAlert;
import simple.domain.alert.Urgency;
import simple.domain.dao.StockAlertDAO;
import simple.domain.itemmanagement.Descriptor;
import simple.domain.itemmanagement.Loanable;

public class FakeStockAlertDAO implements StockAlertDAO {
    // A row holds the descriptor's ID, like the table, so the alert always sees the
    // current quantity
    private record Row(int id, int descriptorId, int minQuantity, boolean raised) {
    }

    private final FakeDescriptorRepository descriptors;
    private final FakeLoanableDAO loanables;
    private final ArrayList<Row> rows = new ArrayList<>();
    private int nextId = 1;

    public FakeStockAlertDAO(FakeDescriptorRepository descriptors, FakeLoanableDAO loanables) {
        this.descriptors = descriptors;
        this.loanables = loanables;
    }

    // these are just used when setting up the tests
    public void seedStockAlert(Descriptor descriptor, int minQuantity, boolean raised) {
        rows.add(new Row(nextId++, descriptor.id(), minQuantity, raised));
    }

    @Override
    public ArrayList<StockAlert> getAllActive(int officeId) {
        ArrayList<StockAlert> result = new ArrayList<>();
        for (Row row : rows) {
            Optional<Descriptor> descriptor = descriptors.findById(row.descriptorId());
            if (row.raised() && descriptor.isPresent() && descriptor.get().officeId() == officeId) {
                result.add(toStockAlert(row, descriptor.get()));
            }
        }
        return result;
    }

    @Override
    public Optional<StockAlert> raiseAlertIfNeeded(Descriptor descriptor) {
        Optional<Descriptor> current = descriptors.findById(descriptor.id());
        if (current.isEmpty()) {
            return Optional.empty();
        }
        return raiseIfBelow(current.get(), current.get().quantity());
    }

    @Override
    public Optional<StockAlert> clearAlertIfNeeded(Descriptor descriptor) {
        Optional<Descriptor> current = descriptors.findById(descriptor.id());
        if (current.isEmpty()) {
            return Optional.empty();
        }
        return clearIfAtLeast(current.get(), current.get().quantity());
    }

    @Override
    public Optional<StockAlert> raiseAlertIfNeeded(int loanableId, int quantityOnShelf, int officeId) {
        Optional<Loanable> unit = loanables.findById(loanableId);
        if (unit.isEmpty() || unit.get().descriptor().officeId() != officeId) {
            return Optional.empty();
        }
        return raiseIfBelow(unit.get().descriptor(), quantityOnShelf);
    }

    // Unlike raising, the SQL skips deleted units here
    @Override
    public Optional<StockAlert> clearAlertIfNeeded(int loanableId, int quantityOnShelf, int officeId) {
        Optional<Loanable> unit = loanables.findById(loanableId);
        if (unit.isEmpty()
                || unit.get().deleted() != null
                || unit.get().descriptor().officeId() != officeId) {
            return Optional.empty();
        }
        return clearIfAtLeast(unit.get().descriptor(), quantityOnShelf);
    }

    private Optional<StockAlert> raiseIfBelow(Descriptor descriptor, int quantity) {
        for (int i = 0; i < rows.size(); i++) {
            Row row = rows.get(i);
            if (row.descriptorId() == descriptor.id() && !row.raised() && quantity < row.minQuantity()) {
                Row raised = new Row(row.id(), row.descriptorId(), row.minQuantity(), true);
                rows.set(i, raised);
                return Optional.of(toStockAlert(raised, descriptor));
            }
        }
        return Optional.empty();
    }

    private Optional<StockAlert> clearIfAtLeast(Descriptor descriptor, int quantity) {
        for (int i = 0; i < rows.size(); i++) {
            Row row = rows.get(i);
            if (row.descriptorId() == descriptor.id() && row.raised() && quantity >= row.minQuantity()) {
                Row cleared = new Row(row.id(), row.descriptorId(), row.minQuantity(), false);
                rows.set(i, cleared);
                return Optional.of(toStockAlert(cleared, descriptor));
            }
        }
        return Optional.empty();
    }

    private StockAlert toStockAlert(Row row, Descriptor descriptor) {
        return new StockAlert(row.id(), Urgency.WARNING, row.raised(), false, row.minQuantity(), descriptor);
    }
}
