package simple.dataaccess.jdbc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.sql.SQLException;
import org.junit.jupiter.api.Test;
import simple.domain.employee.ITStaffRegistration;
import simple.domain.exception.AffectedRowsException;
import simple.domain.exception.AlreadyExistsException;

class JdbcITStaffDAOIT extends DatabaseTest {

    private final JdbcITStaffDAO dao = new JdbcITStaffDAO();
    private final ITStaffRegistration anna = new ITStaffRegistration("anni", "Anna", "Nielsen");

    @Test
    void createdStaffAreFoundInTheirOwnOfficeOnly() {
        dao.create(anna, aalborg);

        assertEquals("Anna", dao.findByUsername("anni", aalborg).orElseThrow().firstName());
        assertEquals(1, dao.findAll(aalborg).size());

        assertTrue(dao.findByUsername("anni", aarhus).isEmpty());
        assertTrue(dao.findAll(aarhus).isEmpty());
    }

    @Test
    void usernamesMustBeUnique() {
        dao.create(anna, aalborg);

        assertThrows(AlreadyExistsException.class, () -> dao.create(anna, aalborg));
    }

    @Test
    void deletedStaffAreGoneAndTheUsernameIsFree() throws SQLException {
        int id = TestDatabase.addStaff("anni", aalborg);

        dao.softDelete(id, aalborg);
        assertTrue(dao.findByUsername("anni", aalborg).isEmpty());
        assertTrue(dao.findAll(aalborg).isEmpty());

        dao.create(anna, aalborg);
        assertTrue(dao.findByUsername("anni", aalborg).isPresent());
    }

    @Test
    void staffCannotBeDeletedTwiceOrByAnotherOffice() throws SQLException {
        int id = TestDatabase.addStaff("anni", aalborg);

        assertThrows(AffectedRowsException.class, () -> dao.softDelete(id, aarhus));

        dao.softDelete(id, aalborg);
        assertThrows(AffectedRowsException.class, () -> dao.softDelete(id, aalborg));
    }
}
