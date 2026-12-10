package simple.presentation;

import static simple.presentation.RequestHeaders.requireOfficeId;

import io.javalin.http.Context;
import io.javalin.http.HttpStatus;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import simple.domain.itemmanagement.Loanable;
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
                    loanable.barcode(), loanable.descriptor().id(), loanable.unitNumber(), loanable.infoField()));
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

    public void addLoanableItem(Context context) {}
}
