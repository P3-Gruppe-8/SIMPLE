package simple.dataaccess.jdbc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import simple.domain.exception.AffectedRowsException;
import simple.domain.transactionmanagement.LoanAgreement;
import simple.domain.transactionmanagement.LoanAgreementRegistration;

class JdbcLoanAgreementRepositoryIT extends DatabaseTest {

    private final JdbcLoanAgreementRepository repository = new JdbcLoanAgreementRepository();

    private final OffsetDateTime returnDate = OffsetDateTime.parse("2100-01-08T12:00:00Z");
    private int laptopId;
    private int lenderId;

    @BeforeEach
    void addLaptop() throws SQLException {
        lenderId = TestDatabase.addStaff("anni", aalborg);
        int laptops = TestDatabase.addLoanableDescriptor("Laptop", aalborg);
        laptopId = TestDatabase.addLoanable("aaa", 1, laptops);
    }

    private void lendLaptop() {
        repository.create(
                new LoanAgreementRegistration(OffsetDateTime.now(), returnDate, "maan", "", "aaa"), laptopId, lenderId);
    }

    @Test
    void createdLoanIsListedInItsOwnOfficeOnly() {
        lendLaptop();

        assertEquals(1, repository.findAll(aalborg).size());
        LoanAgreement loan = repository.findAll(aalborg).get(0);
        assertEquals("aaa", loan.loanable().barcode());
        assertEquals("maan", loan.borrower());
        assertEquals("anni", loan.lender());

        assertTrue(repository.findAll(aarhus).isEmpty());
    }

    @Test
    void lenderIsStillShownAfterBeingDeleted() {
        lendLaptop();

        new JdbcITStaffDAO().softDelete(lenderId, aalborg);

        assertEquals("anni", repository.findAll(aalborg).get(0).lender());
    }

    // doesn't check which exception the other tablets get, as there is no specific one yet
    @Test
    void severalTabletsCannotLendTheSameLoanable() throws InterruptedException {
        AtomicInteger successes = new AtomicInteger();

        List<Thread> tablets = new ArrayList<>();
        for (int i = 0; i < 10; i++) {
            Thread tablet = new Thread(() -> {
                try {
                    lendLaptop();
                    successes.incrementAndGet();
                } catch (RuntimeException e) {
                    // expected for the tablets that came too late
                }
            });
            tablets.add(tablet);
            tablet.start();
        }
        for (Thread tablet : tablets) {
            tablet.join();
        }

        assertEquals(1, successes.get());
        assertEquals(1, repository.findAll(aalborg).size());
    }

    @Test
    void receivedLoanableCanBeLentAgain() {
        lendLaptop();

        repository.softDelete("aaa");
        assertTrue(repository.findAll(aalborg).isEmpty());

        lendLaptop();
        assertEquals(1, repository.findAll(aalborg).size());
    }

    @Test
    void loanableThatIsNotOnLoanCannotBeReceived() {
        assertThrows(AffectedRowsException.class, () -> repository.softDelete("aaa"));
    }

    @Test
    void returnDateIsChanged() {
        lendLaptop();
        int loanId = repository.findAll(aalborg).get(0).id();
        OffsetDateTime later = returnDate.plusDays(7);

        repository.changeReturnDate(later, loanId);

        assertTrue(repository.findAll(aalborg).get(0).agreedReturnDate().isEqual(later));
    }
}
