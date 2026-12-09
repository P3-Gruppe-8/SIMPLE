package simple.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import simple.dataaccess.fake.FakeDescriptorRepository;
import simple.dataaccess.fake.FakeITStaffDAO;
import simple.dataaccess.fake.FakeLoanAgreementRepository;
import simple.dataaccess.fake.FakeLoanAlertDAO;
import simple.dataaccess.fake.FakeLoanTable;
import simple.dataaccess.fake.FakeLoanableDAO;
import simple.dataaccess.fake.FakeLogEntryDAO;
import simple.dataaccess.fake.FakeStockAlertDAO;
import simple.domain.alert.StockAlert;
import simple.domain.exception.UnknownStaffException;
import simple.domain.itemmanagement.Descriptor;

class DescriptorServiceTest {

    // Each test starts with empty fakes and one IT staff member, set up in setUp()

    private static final int OFFICE_ID = 1;
    private static final String STAFF_USERNAME = "peha";
    private static final String UNKNOWN_STAFF_USERNAME = "kila";
    private static final String INK_NAME = "HP 305 ink cartridge";
    private static final String INK_BARCODE = "5701234567892";
    private static final String UNKNOWN_BARCODE = "5709999999994";

    private FakeDescriptorRepository descriptors;
    private FakeStockAlertDAO stockAlerts;
    private DescriptorService descriptorService;

    @BeforeEach
    void setUp() {
        descriptors = new FakeDescriptorRepository();
        FakeITStaffDAO itStaff = new FakeITStaffDAO();
        FakeLoanTable loanTable = new FakeLoanTable();
        FakeLoanableDAO loanables = new FakeLoanableDAO(descriptors, loanTable);
        FakeLoanAgreementRepository loans = new FakeLoanAgreementRepository(loanTable, loanables, itStaff);
        stockAlerts = new FakeStockAlertDAO(descriptors, loanables);
        FakeLogEntryDAO log = new FakeLogEntryDAO();

        AlertService alertService = new AlertService(stockAlerts, new FakeLoanAlertDAO(loans), log, loanables);
        descriptorService = new DescriptorService(descriptors, alertService, new ITStaffService(itStaff, log), log);

        itStaff.seedITStaff(STAFF_USERNAME, OFFICE_ID);
    }

    // Writing off consumables lowers the quantity
    @Test
    void writeOffLowersQuantity() {

        // ARRANGE: Three ink cartridges are in stock.
        int startQuantity = 3;
        descriptors.seedConsumable(INK_NAME, startQuantity, INK_BARCODE, OFFICE_ID);

        // ACT: Write off one cartridge.
        Optional<Descriptor> result = descriptorService.writeOff(INK_BARCODE, OFFICE_ID, 1);

        // ASSERT: Two cartridges should be left.
        Descriptor changed = result.orElseThrow();
        assertEquals(2, changed.quantity());
    }

    // Writing off below the minimum raises the stock alert
    @Test
    void writeOffBelowMinimumRaisesStockAlert() {

        // ARRANGE: Three cartridges are in stock, and the minimum is three.
        int startQuantity = 3;
        int minQuantity = 3;
        Descriptor ink = descriptors.seedConsumable(INK_NAME, startQuantity, INK_BARCODE, OFFICE_ID);
        stockAlerts.seedStockAlert(ink, minQuantity, null);

        // ACT: Write off one cartridge.
        descriptorService.writeOff(INK_BARCODE, OFFICE_ID, 1);

        // ASSERT: The stock alert should be raised.
        ArrayList<StockAlert> activeAlerts = stockAlerts.getAllActive(OFFICE_ID);
        assertEquals(1, activeAlerts.size());
    }

    // Restocking up to the minimum clears the stock alert
    @Test
    void restockAboveMinimumClearsStockAlert() {

        // ARRANGE: One cartridge is in stock, below the minimum of three, so the alert is raised.
        int startQuantity = 1;
        int minQuantity = 3;
        Descriptor ink = descriptors.seedConsumable(INK_NAME, startQuantity, INK_BARCODE, OFFICE_ID);
        stockAlerts.seedStockAlert(ink, minQuantity, OffsetDateTime.now());

        // ACT: Restock five cartridges.
        descriptorService.restock(INK_BARCODE, OFFICE_ID, 5);

        // ASSERT: The stock alert should be cleared.
        ArrayList<StockAlert> activeAlerts = stockAlerts.getAllActive(OFFICE_ID);
        assertTrue(activeAlerts.isEmpty());
    }

    // Writing off an unknown barcode
    @Test
    void writeOffWithUnknownBarcodeReturnsEmpty() {

        // ARRANGE: No descriptor has the barcode.

        // ACT: Write off one item with the unknown barcode.
        Optional<Descriptor> result = descriptorService.writeOff(UNKNOWN_BARCODE, OFFICE_ID, 1);

        // ASSERT: The write off should return an empty Optional.
        assertTrue(result.isEmpty());
    }

    // Refusing a deregister from someone who is not IT staff
    @Test
    void deregisterByUnknownStaffKeepsDescriptor() {

        // ARRANGE: Ink cartridges are registered.
        descriptors.seedConsumable(INK_NAME, 3, INK_BARCODE, OFFICE_ID);

        // ACT + ASSERT: An unknown username should be refused with an exception.
        assertThrows(
                UnknownStaffException.class,
                () -> descriptorService.deregisterConsumable(INK_BARCODE, OFFICE_ID, UNKNOWN_STAFF_USERNAME));

        // ASSERT: The descriptor should still be registered.
        Optional<Descriptor> stored = descriptorService.findByBarcode(INK_BARCODE, OFFICE_ID);
        assertTrue(stored.isPresent());
    }
}
