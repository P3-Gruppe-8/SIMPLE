package simple.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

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
import simple.domain.exception.UnknownStaffException;
import simple.domain.itemmanagement.Descriptor;

class DescriptorServiceTest {
    private static final int OFFICE = 1;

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

        AlertService alertService = new AlertService(stockAlerts, new FakeLoanAlertDAO(loans), log);
        descriptorService = new DescriptorService(descriptors, alertService, new ITStaffService(itStaff, log), log);

        itStaff.seedITStaff("peha", OFFICE);
    }

    @Test
    void writeOffLowersQuantity() {
        descriptors.seedConsumable("HP 305 ink cartridge", 3, "123", OFFICE);

        Descriptor changed = descriptorService.writeOff("123", OFFICE, 1).orElseThrow();

        assertEquals(2, changed.quantity());
    }

    @Test
    void writeOffBelowMinimumRaisesStockAlert() {
        Descriptor ink = descriptors.seedConsumable("HP 305 ink cartridge", 3, "123", OFFICE);
        stockAlerts.seedStockAlert(ink, 3, false);

        descriptorService.writeOff("123", OFFICE, 1);

        assertEquals(1, stockAlerts.getAllActive(OFFICE).size());
    }

    @Test
    void restockAboveMinimumClearsStockAlert() {
        Descriptor ink = descriptors.seedConsumable("HP 305 ink cartridge", 1, "123", OFFICE);
        stockAlerts.seedStockAlert(ink, 3, true);

        descriptorService.restock("123", OFFICE, 5);

        assertTrue(stockAlerts.getAllActive(OFFICE).isEmpty());
    }

    @Test
    void writeOffWithUnknownBarcodeReturnsEmpty() {
        assertTrue(descriptorService.writeOff("999", OFFICE, 1).isEmpty());
    }

    @Test
    void deregisterByUnknownStaffKeepsDescriptor() {
        descriptors.seedConsumable("HP 305 ink cartridge", 3, "123", OFFICE);

        assertThrows(UnknownStaffException.class, () -> descriptorService.deregisterConsumable("123", OFFICE, "kila"));
        assertTrue(descriptorService.findByBarcode("123", OFFICE).isPresent());
    }
}
