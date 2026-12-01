package simple.dataaccess.jdbc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.sql.SQLException;
import org.junit.jupiter.api.Test;
import simple.domain.itemmanagement.Inventory;

class JdbcInventoryIT extends DatabaseTest {

    private final JdbcInventory inventoryRepository = new JdbcInventory();

    @Test
    void inventoryHasTheItemsOfItsOfficeOnly() throws SQLException {
        TestDatabase.addConsumable("Toner", "111", 5, aalborg);
        int laptops = TestDatabase.addLoanableDescriptor("Laptop", aalborg);
        TestDatabase.addLoanable("aaa", 1, laptops);
        TestDatabase.addLoanable("bbb", 2, laptops);

        Inventory inventory = inventoryRepository.getInventoryByOffice(aalborg);
        assertEquals(1, inventory.consumables().size());
        assertEquals(1, inventory.loanableDescriptors().size());
        assertEquals(2, inventory.loanables().size());

        Inventory otherInventory = inventoryRepository.getInventoryByOffice(aarhus);
        assertTrue(otherInventory.consumables().isEmpty());
        assertTrue(otherInventory.loanableDescriptors().isEmpty());
        assertTrue(otherInventory.loanables().isEmpty());
    }

    @Test
    void loanableDescriptorWithoutUnitsIsIncluded() throws SQLException {
        TestDatabase.addLoanableDescriptor("Laptop", aalborg);

        Inventory inventory = inventoryRepository.getInventoryByOffice(aalborg);
        assertEquals(1, inventory.loanableDescriptors().size());
        assertTrue(inventory.loanables().isEmpty());
    }
}
