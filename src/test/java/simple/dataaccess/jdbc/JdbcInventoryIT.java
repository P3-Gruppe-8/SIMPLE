package simple.dataaccess.jdbc;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import simple.domain.itemmanagement.Descriptor;
import simple.domain.itemmanagement.Inventory;
import simple.domain.itemmanagement.Loanable;
import simple.domain.itemmanagement.LoanableDescriptorRegistration;
import simple.domain.itemmanagement.LoanableRegistration;

class JdbcInventoryIT extends DatabaseTest {

    // Tests arranged by default before each test with flyway.clean() and migration
    // of test seed

    private static final String TONER_BARCODE = "2001000000029";
    private static final String AVAILABLE_LAPTOP_BARCODE = "04a3f21a6b5c80";
    private static final String BORROWED_LAPTOP_BARCODE = "04b71e9a2c4d80";
    private static final String OVERDUE_LAPTOP_BARCODE = "04c58b3e7f1a80";
    private static final String NEW_LAPTOP_BARCODE = "04d49c6f2e8b80";
    private static final String CABLE_NAME = "USB-C cable";
    private static final String BATTERY_NAME = "AA batteries";
    private static final String TONER_NAME = "Black toner";
    private static final String LAPTOP_NAME = "Loan laptop";
    private static final String CAMERA_NAME = "Camera";
    private static final int AALBORG_OFFICE_ID = 1;
    private static final int AARHUS_OFFICE_ID = 2;
    private static final int UNKNOWN_OFFICE_ID = -1;

    private final JdbcInventory inventoryRepository = new JdbcInventory();
    private final JdbcDescriptorRepository descriptorRepository = new JdbcDescriptorRepository();
    private final JdbcLoanableDAO loanableDao = new JdbcLoanableDAO();

    // Listing consumables in name order, including items out of stock
    @Test
    void getInventoryByOfficeReturnsConsumablesInNameOrder() {

        // ARRANGE: Aalborg has batteries, toner and cables. The batteries are out of stock.

        // ACT: Load the inventory for Aalborg.
        Inventory inventory = inventoryRepository.getInventoryByOffice(AALBORG_OFFICE_ID);

        // ASSERT: Extract the names and quantities from the returned consumables.
        List<Descriptor> consumables = inventory.consumables();
        List<String> names = consumables.stream().map(Descriptor::name).toList();
        List<Integer> quantities =
                consumables.stream().map(Descriptor::quantity).toList();

        // Expect the seeded quantities in the same order as the sorted names.
        List<String> expectedNames = List.of(BATTERY_NAME, TONER_NAME, CABLE_NAME);
        List<Integer> expectedQuantities = List.of(0, 2, 24);
        assertEquals(expectedNames, names);
        assertEquals(expectedQuantities, quantities);
    }

    // Listing a shared descriptor once and ordering its units by number
    @Test
    void getInventoryByOfficeListsOneDescriptorAndOrdersItsUnits() {

        // ARRANGE: Add unit 0 after the three seeded laptops.
        Optional<Loanable> lookup = loanableDao.findByBarcode(AVAILABLE_LAPTOP_BARCODE);
        Loanable availableLaptop = lookup.orElseThrow();
        Descriptor laptopDescriptor = availableLaptop.descriptor();
        String newLaptopInfo = "Serial number: TEST-L000";
        LoanableRegistration registration =
                new LoanableRegistration(NEW_LAPTOP_BARCODE, newLaptopInfo, laptopDescriptor.id());
        loanableDao.create(registration, 0);

        // ACT: Load the inventory for Aalborg.
        Inventory inventory = inventoryRepository.getInventoryByOffice(AALBORG_OFFICE_ID);

        // ASSERT: Expect one shared descriptor in the inventory result.
        List<Descriptor> loanableDescriptors = inventory.loanableDescriptors();
        List<Descriptor> expectedDescriptors = List.of(laptopDescriptor);
        assertEquals(expectedDescriptors, loanableDescriptors);

        // Extract the unit numbers, barcodes and descriptors returned by getInventoryByOffice.
        List<Loanable> loanables = inventory.loanables();
        List<Integer> unitNumbers = loanables.stream().map(Loanable::unitNumber).toList();
        List<String> barcodes = loanables.stream().map(Loanable::barcode).toList();
        List<Descriptor> unitDescriptors =
                loanables.stream().map(Loanable::descriptor).toList();

        // Expect the new unit first, followed by the seeded laptops. All four share the same descriptor.
        List<Integer> expectedUnitNumbers = List.of(0, 1, 2, 3);
        List<String> expectedBarcodes =
                List.of(NEW_LAPTOP_BARCODE, AVAILABLE_LAPTOP_BARCODE, BORROWED_LAPTOP_BARCODE, OVERDUE_LAPTOP_BARCODE);
        List<Descriptor> expectedUnitDescriptors =
                List.of(laptopDescriptor, laptopDescriptor, laptopDescriptor, laptopDescriptor);
        assertEquals(expectedUnitNumbers, unitNumbers);
        assertEquals(expectedBarcodes, barcodes);
        assertEquals(expectedUnitDescriptors, unitDescriptors);

        // Check the returned details of the newly registered unit.
        Loanable firstUnit = loanables.getFirst();
        assertEquals(newLaptopInfo, firstUnit.infoField());
        assertNull(firstUnit.deleted());
    }

    // Limiting inventory to the selected office
    @Test
    void getInventoryByOfficeOnlyReturnsStockForSelectedOffice() {

        // ARRANGE: Aarhus has its own cable stock. The loan laptops belong to Aalborg.

        // ACT: Load the inventory for Aarhus.
        Inventory inventory = inventoryRepository.getInventoryByOffice(AARHUS_OFFICE_ID);

        // ASSERT: Aarhus should have only its 12 cables and no loanable items.
        List<Descriptor> consumables = inventory.consumables();
        assertEquals(1, consumables.size());
        Descriptor cable = consumables.getFirst();
        assertEquals(CABLE_NAME, cable.name());
        assertEquals(12, cable.quantity());
        assertEquals(AARHUS_OFFICE_ID, cable.officeId());

        // The returned loanable lists should exclude Aalborg's laptops and their descriptor.
        List<Descriptor> loanableDescriptors = inventory.loanableDescriptors();
        List<Loanable> loanables = inventory.loanables();
        assertTrue(loanableDescriptors.isEmpty());
        assertTrue(loanables.isEmpty());
    }

    // Looking up inventory for an unknown office
    @Test
    void getInventoryByOfficeReturnsEmptyInventoryForUnknownOffice() {

        // ARRANGE: The test seed has no office with the requested ID.

        // ACT: Load the inventory for the unknown office.
        Inventory inventory = inventoryRepository.getInventoryByOffice(UNKNOWN_OFFICE_ID);

        // ASSERT: All three inventory lists should be empty.
        List<Descriptor> consumables = inventory.consumables();
        List<Descriptor> loanableDescriptors = inventory.loanableDescriptors();
        List<Loanable> loanables = inventory.loanables();
        assertTrue(consumables.isEmpty());
        assertTrue(loanableDescriptors.isEmpty());
        assertTrue(loanables.isEmpty());
    }

    // Including a loanable descriptor before any units are registered
    @Test
    void getInventoryByOfficeIncludesLoanableDescriptorWithoutUnits() {

        // ARRANGE: Register a camera descriptor in Aalborg without adding any cameras.
        LoanableDescriptorRegistration registration =
                new LoanableDescriptorRegistration(CAMERA_NAME, "Serial number:", 0);
        Descriptor camera = descriptorRepository.createLoanableDescriptor(registration, AALBORG_OFFICE_ID);

        // ACT: Load the inventory for Aalborg.
        Inventory inventory = inventoryRepository.getInventoryByOffice(AALBORG_OFFICE_ID);

        // ASSERT: Read the descriptor names from the inventory result.
        List<Descriptor> loanableDescriptors = inventory.loanableDescriptors();
        List<String> descriptorNames =
                loanableDescriptors.stream().map(Descriptor::name).toList();

        // Expect the camera before the laptop and verify the full camera descriptor.
        List<String> expectedNames = List.of(CAMERA_NAME, LAPTOP_NAME);
        assertEquals(expectedNames, descriptorNames);
        Descriptor firstDescriptor = loanableDescriptors.getFirst();
        assertEquals(camera, firstDescriptor);

        // The returned unit barcodes should match only the three seeded laptops.
        List<Loanable> loanables = inventory.loanables();
        List<String> barcodes = loanables.stream().map(Loanable::barcode).toList();
        List<String> expectedBarcodes =
                List.of(AVAILABLE_LAPTOP_BARCODE, BORROWED_LAPTOP_BARCODE, OVERDUE_LAPTOP_BARCODE);
        assertEquals(expectedBarcodes, barcodes);
    }

    // Excluding soft-deleted consumable and loanable descriptors
    @Test
    void getInventoryByOfficeExcludesSoftDeletedDescriptors() {

        // ARRANGE: Soft delete the toner and a newly registered camera descriptor.
        Optional<Descriptor> tonerLookup = descriptorRepository.findByBarcode(TONER_BARCODE, AALBORG_OFFICE_ID);
        Descriptor toner = tonerLookup.orElseThrow();
        descriptorRepository.softDelete(toner.id(), AALBORG_OFFICE_ID);

        LoanableDescriptorRegistration registration =
                new LoanableDescriptorRegistration(CAMERA_NAME, "Serial number:", 0);
        Descriptor camera = descriptorRepository.createLoanableDescriptor(registration, AALBORG_OFFICE_ID);
        descriptorRepository.softDeleteLoanableDescriptor(camera.id(), AALBORG_OFFICE_ID);

        // ACT: Load the inventory for Aalborg.
        Inventory inventory = inventoryRepository.getInventoryByOffice(AALBORG_OFFICE_ID);

        // ASSERT: Compare the returned consumable names with the expected names after deleting the toner.
        List<Descriptor> consumables = inventory.consumables();
        List<String> consumableNames =
                consumables.stream().map(Descriptor::name).toList();
        List<String> expectedConsumableNames = List.of(BATTERY_NAME, CABLE_NAME);
        assertEquals(expectedConsumableNames, consumableNames);

        // Compare the returned loanable descriptor names with the expected names after deleting the camera.
        List<Descriptor> loanableDescriptors = inventory.loanableDescriptors();
        List<String> loanableNames =
                loanableDescriptors.stream().map(Descriptor::name).toList();
        List<String> expectedLoanableNames = List.of(LAPTOP_NAME);
        assertEquals(expectedLoanableNames, loanableNames);
    }

    // Excluding a soft-deleted unit while keeping its descriptor and sibling units
    @Test
    void getInventoryByOfficeExcludesSoftDeletedLoanables() {

        // ARRANGE: Soft delete the available laptop and leave the two open loans in place.
        Optional<Loanable> lookup = loanableDao.findByBarcode(AVAILABLE_LAPTOP_BARCODE);
        Loanable availableLaptop = lookup.orElseThrow();
        Descriptor laptopDescriptor = availableLaptop.descriptor();
        loanableDao.softDelete(availableLaptop.id(), AALBORG_OFFICE_ID);

        // ACT: Load the inventory for Aalborg.
        Inventory inventory = inventoryRepository.getInventoryByOffice(AALBORG_OFFICE_ID);

        // ASSERT: The laptop descriptor should still be returned after deleting one of its units.
        List<Descriptor> loanableDescriptors = inventory.loanableDescriptors();
        List<Descriptor> expectedDescriptors = List.of(laptopDescriptor);
        assertEquals(expectedDescriptors, loanableDescriptors);

        // The returned unit barcodes should match the two laptops that are out on loan.
        List<Loanable> loanables = inventory.loanables();
        List<String> barcodes = loanables.stream().map(Loanable::barcode).toList();
        List<String> expectedBarcodes = List.of(BORROWED_LAPTOP_BARCODE, OVERDUE_LAPTOP_BARCODE);
        assertEquals(expectedBarcodes, barcodes);
    }
}
