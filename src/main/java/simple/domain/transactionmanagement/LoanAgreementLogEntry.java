package simple.domain.transactionmanagement;

import java.time.OffsetDateTime;

public record LoanAgreementLogEntry(
        int id,
        OffsetDateTime loanTime,
        OffsetDateTime agreedReturnDate,
        String borrower,
        String lender,
        String note,
        OffsetDateTime actualReturnDate,
        int loanableId) {

}
