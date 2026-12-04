package simple.presentation;

import static simple.presentation.RequestHeaders.requireOfficeId;

import io.javalin.http.Context;
import java.util.ArrayList;
import java.util.List;
import simple.domain.itemmanagement.Loanable;
import simple.service.InventoryService;

/** Handles the /loanables routes. */
public class LoanableController {
    private final InventoryService inventoryService;

    public LoanableController(InventoryService inventoryService) {
        this.inventoryService = inventoryService;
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
}
