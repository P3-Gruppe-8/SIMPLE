package simple.dataaccess.jdbc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import simple.domain.exception.AlreadyExistsException;
import simple.domain.exception.QuantityException;
import simple.domain.itemmanagement.ConsumableRegistration;
import simple.domain.itemmanagement.LoanableDescriptorRegistration;

class JdbcDescriptorRepositoryIT extends DatabaseTest {

    private final JdbcDescriptorRepository repository = new JdbcDescriptorRepository();

    private void createToner(String name, String barcode) {
        repository.createConsumable(new ConsumableRegistration(name, barcode, 0), aalborg);
    }

    private int quantity(String barcode) {
        return repository.findByBarcode(barcode, aalborg).orElseThrow().quantity();
    }

    @Test
    void createdConsumableIsFoundAndStartsEmpty() {
        createToner("Toner", "111");

        assertEquals(
                "Toner", repository.findByBarcode("111", aalborg).orElseThrow().name());
        assertEquals(0, quantity("111"));
    }

    @Test
    void namesAndBarcodesMustBeUniqueInAnOffice() {
        createToner("Toner", "111");

        assertThrows(AlreadyExistsException.class, () -> createToner("toner", "222"));
        assertThrows(AlreadyExistsException.class, () -> createToner("Ink", "111"));
    }

    @Test
    void loanableDescriptorHasNoStoredQuantity() throws SQLException {
        repository.createLoanableDescriptor(new LoanableDescriptorRegistration("Laptop", ""), aalborg);

        assertEquals(
                1, TestDatabase.queryInt("SELECT count(*) FROM descriptors WHERE is_loanable AND quantity IS NULL"));
    }

    @Test
    void quantityIsChanged() throws SQLException {
        TestDatabase.addConsumable("Toner", "111", 5, aalborg);

        assertEquals(
                8, repository.changeQuantity("111", aalborg, 3).orElseThrow().quantity());
        assertEquals(
                6, repository.changeQuantity("111", aalborg, -2).orElseThrow().quantity());
        assertEquals(6, quantity("111"));
    }

    @Test
    void quantityCannotBecomeNegative() throws SQLException {
        TestDatabase.addConsumable("Toner", "111", 1, aalborg);

        assertThrows(QuantityException.class, () -> repository.changeQuantity("111", aalborg, -2));

        assertEquals(1, quantity("111"));
    }

    @Test
    void itemsOfAnotherOfficeAreNotFoundOrChanged() throws SQLException {
        TestDatabase.addConsumable("Toner", "111", 5, aalborg);

        assertTrue(repository.findByBarcode("111", aarhus).isEmpty());
        assertTrue(repository.changeQuantity("111", aarhus, -1).isEmpty());
        assertEquals(5, quantity("111"));
    }

    @Test
    void severalTabletsCannotTakeTheSameItem() throws SQLException, InterruptedException {
        TestDatabase.addConsumable("Toner", "111", 3, aalborg);
        AtomicInteger successes = new AtomicInteger();

        List<Thread> tablets = new ArrayList<>();
        for (int i = 0; i < 10; i++) {
            Thread tablet = new Thread(() -> {
                try {
                    repository.changeQuantity("111", aalborg, -1);
                    successes.incrementAndGet();
                } catch (QuantityException e) {
                    // expected for the tablets that came too late
                }
            });
            tablets.add(tablet);
            tablet.start();
        }
        for (Thread tablet : tablets) {
            tablet.join();
        }

        assertEquals(3, successes.get());
        assertEquals(0, quantity("111"));
    }

    @Test
    void nameAndBarcodeOfADeletedItemCanBeReused() throws SQLException {
        int id = TestDatabase.addConsumable("Toner", "111", 5, aalborg);

        repository.softDelete(id, aalborg);
        assertTrue(repository.findByBarcode("111", aalborg).isEmpty());

        createToner("Toner", "111");
        assertTrue(repository.findByBarcode("111", aalborg).isPresent());
    }
}
