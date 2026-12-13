package simple.presentation;

import static simple.presentation.RequestHeaders.requireOfficeId;
import static simple.presentation.RequestHeaders.requireStaffId;

import io.javalin.http.BadRequestResponse;
import io.javalin.http.Context;
import io.javalin.http.HttpStatus;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import simple.domain.exception.AlreadyExistsException;
import simple.domain.exception.DataAccessException;
import simple.domain.exception.LoanableOnLoanException;
import simple.domain.itemmanagement.ConsumableRegistration;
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
        for (Loanable loanable : inventoryService.getOverviewByOffice(requireOfficeId(context)).loanables()) {
            loanables.add(new LoanableDetails(
                    loanable.barcode(), loanable.descriptor().name(), loanable.descriptor().id(), loanable.unitNumber(),
                    loanable.infoField(), loanable.id()));
        }
        context.json(loanables);
    }

    public void getOne(Context context) {
        Optional<Loanable> loanable = loanableService.getLoanable(context.pathParam("barcode"));
        if (loanable.isEmpty()) {
            context.status(HttpStatus.NOT_FOUND);
            return;
        }
        context.json(loanable.get());
    }

    public void create(Context context) {
        context.status(HttpStatus.CREATED).result("Create begun");
        LoanableRegistration registration = context.bodyAsClass(LoanableRegistration.class);

        try {
            loanableService.create(registration, requireOfficeId(context), requireStaffId(context));
        } catch (AlreadyExistsException e) {
            context.status(HttpStatus.CONFLICT).result(e.getMessage());
            return;
        }
        context.status(HttpStatus.CREATED).result("Registered " + registration);
    }

    public void softDelete(Context context) {
        int id = context.pathParamAsClass("id", Integer.class).get();
        try {
            loanableService.softDelete(id, requireOfficeId(context), requireStaffId(context));
        } catch (LoanableOnLoanException e) {
            context.status(HttpStatus.CONFLICT).result(e.getMessage());
        } catch (DataAccessException e) {
            context.status(HttpStatus.CONFLICT).result(e.getMessage());
        }
    }

}
