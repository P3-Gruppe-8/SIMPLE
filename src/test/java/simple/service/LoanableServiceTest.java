package simple.service;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import simple.domain.itemmanagement.Loanable;
import simple.domain.itemmanagement.LoanableRegistration;

class LoanableServiceTest {

    private int newUnitNumber(int... existingUnitNumbers) {
        FakeLoanableDAO dao = new FakeLoanableDAO();
        for (int unitNumber : existingUnitNumbers) {
            dao.loanables.add(new Loanable(unitNumber, "", unitNumber, "", null, null));
        }
        new LoanableService(dao).create(new LoanableRegistration("aaa", "", 1));
        return dao.createdUnitNumber;
    }

    @Test
    void firstUnitIsNumberOne() {
        assertEquals(1, newUnitNumber());
    }

    @Test
    void newUnitComesAfterTheOthers() {
        assertEquals(3, newUnitNumber(1, 2));
    }

    @Test
    void lowestFreeNumberIsUsed() {
        assertEquals(1, newUnitNumber(2, 3));
        assertEquals(2, newUnitNumber(1, 3, 5));
    }
}
