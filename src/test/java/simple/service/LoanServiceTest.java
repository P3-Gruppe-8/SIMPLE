package simple.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.OffsetDateTime;
import org.junit.jupiter.api.Test;
import simple.domain.itemmanagement.Loanable;
import simple.domain.transactionmanagement.LoanAgreementRegistration;

class LoanServiceTest {

    private static final int LENDER_ID = 7;

    private final FakeLoanableDAO loanableDAO = new FakeLoanableDAO();
    private final FakeLoanAgreementRepository loanRepository = new FakeLoanAgreementRepository();
    private final LoanService service = new LoanService(loanRepository, new LoanableService(loanableDAO));

    private final OffsetDateTime yesterday = OffsetDateTime.now().minusDays(1);
    private final OffsetDateTime nextWeek = OffsetDateTime.now().plusDays(7);

    private void addLaptop(int id, String barcode, OffsetDateTime deleted) {
        loanableDAO.loanables.add(new Loanable(id, barcode, 1, "", deleted, null));
    }

    private boolean lend(String barcode) {
        return service.lend(
                new LoanAgreementRegistration(OffsetDateTime.now(), nextWeek, "maan", "", barcode), LENDER_ID);
    }

    @Test
    void scannedLoanableIsLentByTheLender() {
        addLaptop(1, "aaa", null);
        addLaptop(2, "bbb", null);

        assertTrue(lend("bbb"));

        assertEquals(2, loanRepository.lentLoanableId);
        assertEquals(LENDER_ID, loanRepository.lenderId);
    }

    @Test
    void unknownLoanableIsNotLent() {
        assertFalse(lend("aaa"));

        assertNull(loanRepository.lentLoanableId);
    }

    @Test
    void deletedLoanableIsNotLent() {
        addLaptop(1, "aaa", yesterday);

        assertFalse(lend("aaa"));

        assertNull(loanRepository.lentLoanableId);
    }

    @Test
    void returnDateCanBeMovedToTheFuture() {
        assertTrue(service.changeDate(nextWeek, 1));

        assertEquals(nextWeek, loanRepository.newReturnDate);
    }

    @Test
    void returnDateCannotBeMovedToThePast() {
        assertFalse(service.changeDate(yesterday, 1));

        assertNull(loanRepository.newReturnDate);
    }
}
