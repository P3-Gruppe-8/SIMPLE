package simple.domain.transactionmanagement;

import java.time.OffsetDateTime;
import simple.domain.employee.Usernames;
import simple.domain.itemmanagement.Barcodes;

public record LoanAgreementRegistration(
                OffsetDateTime loanTime,
                OffsetDateTime agreedReturnDate,
                String borrower,
                String note,
                String loanableBarcode) {

    public LoanAgreementRegistration {
        borrower = Usernames.normalize(borrower);
        loanableBarcode = Barcodes.normalize(loanableBarcode);
    }
}
