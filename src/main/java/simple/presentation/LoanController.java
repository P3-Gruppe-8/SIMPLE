package simple.presentation;

import static simple.presentation.RequestHeaders.requireOfficeId;
import static simple.presentation.RequestHeaders.requireStaffId;

import io.javalin.http.Context;
import io.javalin.http.NotFoundResponse;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import simple.domain.exception.AffectedRowsException;
import simple.domain.itemmanagement.Loanable;
import simple.domain.transactionmanagement.LoanAgreement;
import simple.service.LoanService;

/** Handles the /loan-agreements routes. */
public class LoanController {
    private final LoanService loanService;

    public LoanController(LoanService loanService) {
        this.loanService = loanService;
    }

    public void delete(Context context) {
        String staffId = requireStaffId(context);
        try {
            loanService.receive(context.pathParam("barcode"), requireOfficeId(context), staffId);
        } catch (AffectedRowsException e) {
            throw new NotFoundResponse("No such loan, it may already be returned");
        }
        context.result("Ended the loan");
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
                    loan.lender(),
                    loan.loanTime().toString(),
                    loan.agreedReturnDate().toString(),
                    loan.note(),
                    loan.agreedReturnDate().isBefore(now)));
        }
        context.json(loans);
    }

    public void create(Context context) {
        
    }
}
