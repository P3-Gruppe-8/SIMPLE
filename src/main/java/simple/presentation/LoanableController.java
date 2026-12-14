package simple.presentation;

import static simple.presentation.RequestHeaders.requireOfficeId;
import static simple.presentation.RequestHeaders.requireStaffId;

import io.javalin.http.Context;
import io.javalin.http.HttpStatus;
import io.javalin.http.NotFoundResponse;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import simple.domain.exception.AffectedRowsException;
import simple.domain.exception.AlreadyExistsException;
import simple.domain.exception.LoanableOnLoanException;
import simple.domain.itemmanagement.Loanable;
import simple.domain.itemmanagement.LoanableRegistration;
import simple.service.InventoryService;
import simple.service.LoanableService;

/** Handles the /loanables routes. */
public class LoanableController {
    private final InventoryService inventoryService;
    private final LoanableService loanableService;

    public LoanableController(InventoryService inventoryService, LoanableService loanableService) {
        this.inventoryService = inventoryService;
        this.loanableService = loanableService;
    }

    public void getAll(Context context) {
        List<LoanableDetails> loanables = new ArrayList<>();
        for (Loanable loanable :
                inventoryService.getOverviewByOffice(requireOfficeId(context)).loanables()) {
            loanables.add(new LoanableDetails(
                    loanable.barcode(),
                    loanable.descriptor().name(),
                    loanable.descriptor().id(),
                    loanable.unitNumber(),
                    loanable.infoField(),
                    loanable.id()));
        }
        context.json(loanables);
    }

    public void getOne(Context context) {
        Optional<Loanable> optionalLoanable = loanableService.getLoanable(context.pathParam("barcode"));
        if (optionalLoanable.isEmpty()
                || optionalLoanable.get().deleted() != null
                || optionalLoanable.get().descriptor().officeId() != requireOfficeId(context)) {
            throw new NotFoundResponse("No loanable with this barcode");
        }
        Loanable loanable = optionalLoanable.get();
        context.json(new LoanableDetails(
                loanable.barcode(),
                loanable.descriptor().name(),
                loanable.descriptor().id(),
                loanable.unitNumber(),
                loanable.infoField(),
                loanable.id()));
    }

    // replies with the new unit number
    public void create(Context context) {
        LoanableRegistration registration = context.bodyAsClass(LoanableRegistration.class);
        int unitNumber;
        try {
            unitNumber = loanableService.create(registration, requireOfficeId(context), requireStaffId(context));
        } catch (AlreadyExistsException e) {
            context.status(HttpStatus.CONFLICT).result(e.getMessage());
            return;
        }
        context.status(HttpStatus.CREATED).result(String.valueOf(unitNumber));
    }

    public void softDelete(Context context) {
        int id = context.pathParamAsClass("id", Integer.class).get();
        try {
            loanableService.softDelete(id, requireOfficeId(context), requireStaffId(context));
        } catch (LoanableOnLoanException e) {
            context.status(HttpStatus.CONFLICT).result(e.getMessage());
            return;
        } catch (AffectedRowsException e) {
            throw new NotFoundResponse("No such loanable, it may already be deleted");
        }
        context.result("Deleted the loanable");
    }
}
