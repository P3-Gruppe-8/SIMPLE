package simple.domain.transactionmanagement;

import java.time.OffsetDateTime;
import simple.domain.employee.Usernames;
import simple.domain.itemmanagement.Barcodes;

public record LoanAgreementRegistration(
        OffsetDateTime loan_time,
        OffsetDateTime agreed_return_date,
        String borrower,
        String note,
        String loanable_barcode) {
    public LoanAgreementRegistration {
        borrower = Usernames.normalize(borrower);
        loanable_barcode = Barcodes.normalize(loanable_barcode);
    }
}
