package simple.domain.transactionmanagement;

import java.time.OffsetDateTime;

import simple.domain.employee.ITStaff;
import simple.domain.itemmanagement.Loanable;

public record LoanAgreement(
                int id,
                OffsetDateTime loanTime,
                OffsetDateTime agreedReturnDate,
                String borrower,
                ITStaff lender,
                String note,
                OffsetDateTime actualReturnDate,
                Loanable loanable) {
}
