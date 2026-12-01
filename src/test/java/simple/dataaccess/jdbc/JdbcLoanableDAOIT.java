package simple.dataaccess.jdbc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.sql.SQLException;
import java.time.OffsetDateTime;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import simple.domain.exception.AffectedRowsException;
import simple.domain.exception.AlreadyExistsException;
import simple.domain.itemmanagement.Loanable;
import simple.domain.itemmanagement.LoanableRegistration;

class JdbcLoanableDAOIT extends DatabaseTest {

    private final JdbcLoanableDAO dao = new JdbcLoanableDAO();
    private int laptops;

    @BeforeEach
    void addDescriptor() throws SQLException {
        laptops = TestDatabase.addLoanableDescriptor("Laptop", aalborg);
    }

    private void create(String barcode, int unitNumber) {
        dao.create(new LoanableRegistration(barcode, "", laptops), unitNumber);
    }

    @Test
    void createdLoanableIsFoundWithItsDescriptor() {
        create("aaa", 1);

        Loanable loanable = dao.findByBarcode("aaa").orElseThrow();
        assertEquals(1, loanable.unitNumber());
        assertEquals("Laptop", loanable.descriptor().name());
    }

    @Test
    void barcodesAndUnitNumbersMustBeUnique() {
        create("aaa", 1);

        assertThrows(AlreadyExistsException.class, () -> create("aaa", 2));
        assertThrows(AlreadyExistsException.class, () -> create("bbb", 1));
    }

    @Test
    void unitsOfADescriptorAreSortedByNumber() throws SQLException {
        int headsets = TestDatabase.addLoanableDescriptor("Headset", aalborg);
        TestDatabase.addLoanable("ccc", 1, headsets);
        TestDatabase.addLoanable("bbb", 2, laptops);
        TestDatabase.addLoanable("aaa", 1, laptops);

        assertEquals(2, dao.findAllByDescriptor(laptops).size());
        assertEquals("aaa", dao.findAllByDescriptor(laptops).get(0).barcode());
        assertEquals("bbb", dao.findAllByDescriptor(laptops).get(1).barcode());
    }

    @Test
    void deletedLoanableIsGoneAndItsBarcodeAndNumberAreFree() throws SQLException {
        int id = TestDatabase.addLoanable("aaa", 1, laptops);

        dao.softDelete(id, aalborg);
        assertTrue(dao.findByBarcode("aaa").isEmpty());
        assertTrue(dao.findAllByDescriptor(laptops).isEmpty());

        create("aaa", 1);
        assertTrue(dao.findByBarcode("aaa").isPresent());
    }

    @Test
    void loanableOfAnotherOfficeCannotBeDeleted() throws SQLException {
        int id = TestDatabase.addLoanable("aaa", 1, laptops);

        assertThrows(AffectedRowsException.class, () -> dao.softDelete(id, aarhus));
    }

    @Test
    void loanableOnLoanCannotBeDeletedAndIsNotCounted() throws SQLException {
        int id = TestDatabase.addLoanable("aaa", 1, laptops);
        TestDatabase.addLoanable("bbb", 2, laptops);
        assertEquals(2, dao.findQuantity(id, aalborg));

        int lenderId = TestDatabase.addStaff("anni", aalborg);
        TestDatabase.addLoan(id, lenderId, OffsetDateTime.now().plusDays(7));

        assertEquals(1, dao.findQuantity(id, aalborg));
        assertThrows(AffectedRowsException.class, () -> dao.softDelete(id, aalborg));
    }
}
