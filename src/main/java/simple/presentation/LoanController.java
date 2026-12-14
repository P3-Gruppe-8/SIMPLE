package simple.presentation;

import static simple.presentation.RequestHeaders.requireOfficeId;
import static simple.presentation.RequestHeaders.requireStaffId;

import io.javalin.http.BadRequestResponse;
import io.javalin.http.ConflictResponse;
import io.javalin.http.Context;
import io.javalin.http.HttpStatus;
import io.javalin.http.NotFoundResponse;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import simple.domain.exception.AffectedRowsException;
import simple.domain.exception.AlreadyExistsException;
import simple.domain.exception.ImpossibleDateException;
import simple.domain.exception.NotFoundException;
import simple.domain.itemmanagement.Loanable;
import simple.domain.transactionmanagement.LoanAgreement;
import simple.domain.transactionmanagement.LoanAgreementRegistration;
import simple.service.LoanService;

/** Handles the /loan-agreements routes. */
public class LoanController {
    // a loan is due at the end of the chosen day in Denmark, not in UTC
    private static final ZoneId NOWACO_TIME_ZONE = ZoneId.of("Europe/Copenhagen");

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
                    loan.lender().userName(),
                    loan.loanTime().toString(),
                    loan.agreedReturnDate().toString(),
                    loan.note(),
                    loan.agreedReturnDate().isBefore(now)));
        }
        context.json(loans);
    }

    public void getOne(Context context) {
        OffsetDateTime now = OffsetDateTime.now();
        Optional<LoanAgreement> optionalLoan =
                loanService.getOneLoan(context.pathParam("barcode"), requireOfficeId(context));
        if (optionalLoan.isEmpty()) {
            throw new NotFoundResponse("No active loan for this barcode");
        }

        LoanAgreement loan = optionalLoan.get();
        Loanable loanable = loan.loanable();
        context.json(new LoanAgreementDetails(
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

    public void create(Context context) {
        LoanAgreementRegistration loanAgreementRegistration = context.bodyAsClass(LoanAgreementRegistration.class);
        try {
            Loanable loanable =
                    loanService.lend(loanAgreementRegistration, requireOfficeId(context), requireStaffId(context));
            context.status(HttpStatus.CREATED)
                    .result("Lent " + loanable.descriptor().name() + " #" + loanable.unitNumber());
        } catch (AlreadyExistsException e) {
            throw new ConflictResponse(e.getMessage());
        } catch (NotFoundException e) {
            throw new NotFoundResponse(e.getMessage());
        } catch (ImpossibleDateException e) {
            throw new BadRequestResponse(e.getMessage());
        }
    }

    public void changeDate(Context context) {
        int id = context.pathParamAsClass("id", Integer.class).get();
        LoanAgreementNewDate loanAgreementNewDate = context.bodyAsClass(LoanAgreementNewDate.class);
        OffsetDateTime newAgreedReturnDateTime = LocalDate.parse(loanAgreementNewDate.newAgreedReturnDate())
                .atTime(23, 59, 59)
                .atZone(NOWACO_TIME_ZONE)
                .toOffsetDateTime();

        try {
            loanService.changeDate(newAgreedReturnDateTime, id, requireOfficeId(context), requireStaffId(context));
        } catch (ImpossibleDateException e) {
            throw new BadRequestResponse(e.getMessage());
        } catch (AffectedRowsException e) {
            throw new NotFoundResponse("No such loan, it may already be returned");
        }
        context.result("Changed the return date to " + loanAgreementNewDate.newAgreedReturnDate());
    }
}
