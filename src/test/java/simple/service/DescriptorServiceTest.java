package simple.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import simple.domain.exception.QuantityException;

class DescriptorServiceTest {

    private final FakeDescriptorRepository repository = new FakeDescriptorRepository();
    private final FakeStockAlertDAO stockAlertDAO = new FakeStockAlertDAO();
    private final DescriptorService service = new DescriptorService(repository, new AlertService(stockAlertDAO, null));

    @Test
    void writeOffLowersTheQuantityAndChecksForAnAlertToRaise() {
        service.writeOff("111", 1, 2);

        assertEquals(3, repository.quantity);
        assertNotNull(stockAlertDAO.checkedForRaise);
        assertNull(stockAlertDAO.checkedForClear);
    }

    @Test
    void restockRaisesTheQuantityAndChecksForAnAlertToClear() {
        service.restock("111", 1, 2);

        assertEquals(7, repository.quantity);
        assertNotNull(stockAlertDAO.checkedForClear);
        assertNull(stockAlertDAO.checkedForRaise);
    }

    @Test
    void writingOffTooManyChecksNoAlerts() {
        assertThrows(QuantityException.class, () -> service.writeOff("111", 1, 6));

        assertNull(stockAlertDAO.checkedForRaise);
    }

    @Test
    void unknownBarcodesAreNotFoundAndCheckNoAlerts() {
        assertTrue(service.writeOff("999", 1, 1).isEmpty());
        assertTrue(service.restock("999", 1, 1).isEmpty());

        assertNull(stockAlertDAO.checkedForRaise);
        assertNull(stockAlertDAO.checkedForClear);
    }

    @Test
    void knownBarcodeIsDeregistered() {
        assertTrue(service.deregister("111", 1).isPresent());
        assertTrue(repository.deleted);
    }

    @Test
    void unknownBarcodeIsNotDeregistered() {
        assertTrue(service.deregister("999", 1).isEmpty());
        assertFalse(repository.deleted);
    }
}
