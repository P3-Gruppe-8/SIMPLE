package simple.presentation;

import static simple.presentation.RequestHeaders.requireOfficeId;

import io.javalin.http.Context;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import simple.domain.itemmanagement.Loanable;
import simple.domain.transactionmanagement.LoanAgreement;
import simple.service.LoanService;

/** Handles the /loan-agreements routes. */
public class LoanController {
    private final LoanService loanService;

    public LoanController(LoanService loanService) {
        this.loanService = loanService;
    }

    public void getAll(Context context) {
        OffsetDateTime now = OffsetDateTime.now();
        List<LoanAgreementDetails> loans = new ArrayList<>();
        for (LoanAgreement loan : loanService.getAllLoans(requireOfficeId(context))) {
            Loanable loanable = loan.loanable();
            loans.add(new LoanAgreementDetails(
                    loan.id(),
                    loanable.descriptor().name(),
                    loanable.unitNumber(),
                    loanable.barcode(),
                    loan.borrower(),
                    loan.lender().userName(),
                    loan.loanTime().toString(),
                    loan.agreedReturnDate().toString(),
                    loan.note(),
                    loan.agreedReturnDate().isBefore(now)));
        }
        context.json(loans);
    }
}
