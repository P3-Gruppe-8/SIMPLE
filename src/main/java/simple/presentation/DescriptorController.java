package simple.presentation;

import static simple.presentation.RequestBody.requireNotBlank;
import static simple.presentation.RequestHeaders.requireOfficeId;
import static simple.presentation.RequestHeaders.requireStaffId;

import io.javalin.http.BadRequestResponse;
import io.javalin.http.Context;
import io.javalin.http.HttpStatus;
import io.javalin.http.NotFoundResponse;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import simple.domain.exception.ActiveLoanException;
import simple.domain.exception.AffectedRowsException;
import simple.domain.exception.AlreadyExistsException;
import simple.domain.exception.LastBarcodeException;
import simple.domain.exception.QuantityException;
import simple.domain.itemmanagement.ConsumableRegistration;
import simple.domain.itemmanagement.Descriptor;
import simple.domain.itemmanagement.Inventory;
import simple.domain.itemmanagement.LoanableDescriptorRegistration;
import simple.service.DescriptorService;
import simple.service.InventoryService;

/** Handles the /descriptors routes. */
public class DescriptorController {

    private final DescriptorService descriptorService;
    private final InventoryService inventoryService;

    public DescriptorController(DescriptorService descriptorService, InventoryService inventoryService) {
        this.descriptorService = descriptorService;
        this.inventoryService = inventoryService;
    }

    private static NotFoundResponse noSuchItemType(String barcode) {
        return new NotFoundResponse("No item type with barcode " + barcode);
    }

    public void create(Context context) {
        ConsumableRegistration registration = context.bodyAsClass(ConsumableRegistration.class);
        requireNotBlank(registration.name(), "name");
        requireNotBlank(registration.barcode(), "barcode");
        if (registration.minQuantity() < 0) {
            throw new BadRequestResponse("The minimum quantity can't be negative");
        }
        // the register dialog only registers consumables, and has no info field yet
        try {
            descriptorService.registerConsumable(registration, requireOfficeId(context), requireStaffId(context));
        } catch (AlreadyExistsException e) {
            context.status(HttpStatus.CONFLICT).result(e.getMessage());
            return;
        }
        context.status(HttpStatus.CREATED).result("Registered " + registration.name());
    }

    public void createLoanable(Context context) {
        LoanableDescriptorRegistration registration = context.bodyAsClass(LoanableDescriptorRegistration.class);
        requireNotBlank(registration.name(), "name");
        try {
            descriptorService.registerLoanableDescriptor(
                    registration, requireOfficeId(context), requireStaffId(context));
        } catch (AlreadyExistsException e) {
            context.status(HttpStatus.CONFLICT).result(e.getMessage());
            return;
        }
        context.status(HttpStatus.CREATED).result("Registered " + registration.name());
    }

    // started from a list of item types, so the item type is picked by id (like
    // staff)
    public void addBarcode(Context context) {
        int id = context.pathParamAsClass("id", Integer.class).get();
        NewBarcode newBarcode = context.bodyAsClass(NewBarcode.class);
        requireNotBlank(newBarcode.barcode(), "barcode");
        Descriptor descriptor;
        try {
            descriptor = descriptorService
                    .addBarcode(id, newBarcode.barcode(), requireOfficeId(context), requireStaffId(context))
                    .orElseThrow(() -> new NotFoundResponse("No such item type, it may have been deleted"));
        } catch (AlreadyExistsException e) {
            context.status(HttpStatus.CONFLICT).result("Another item type already has this barcode");
            return;
        }
        context.status(HttpStatus.CREATED).result("Added the barcode to " + descriptor.name());
    }

    public void getBarcodes(Context context) {
        int id = context.pathParamAsClass("id", Integer.class).get();
        context.json(descriptorService.findBarcodes(id, requireOfficeId(context)));
    }

    public void deleteBarcode(Context context) {
        int id = context.pathParamAsClass("id", Integer.class).get();
        String barcode = context.pathParam("barcode");
        boolean deleted;
        try {
            deleted = descriptorService.deleteBarcode(id, barcode, requireOfficeId(context), requireStaffId(context));
        } catch (LastBarcodeException e) {
            context.status(HttpStatus.CONFLICT).result("Can't delete the barcode: " + e.getMessage());
            return;
        }
        if (!deleted) {
            throw new NotFoundResponse("The item type doesn't have this barcode, it may already be deleted");
        }
        context.result("Deleted barcode " + barcode);
    }

    public void getAll(Context context) {
        Inventory inventory = inventoryService.getOverviewByOffice(requireOfficeId(context));
        List<DescriptorSummary> summaries = new ArrayList<>();
        for (Descriptor consumable : inventory.consumables()) {
            summaries
                    .add(new DescriptorSummary(consumable.id(), false, consumable.name(), consumable.quantity(), null));
        }
        for (Descriptor descriptor : inventory.loanableDescriptors()) {
            summaries
                    .add(new DescriptorSummary(descriptor.id(), true, descriptor.name(), null,
                            descriptor.infoTemplate()));
        }
        context.json(summaries);
    }

    public void getOne(Context context) {
        String barcode = context.pathParam("barcode");
        int officeId = requireOfficeId(context);
        Descriptor descriptor = descriptorService.findByBarcode(barcode, officeId)
                .orElseThrow(() -> noSuchItemType(barcode));
        List<String> barcodes = descriptorService.findBarcodes(descriptor.id(), officeId);
        context.json(new DescriptorDetails(barcode, descriptor.name(), descriptor.quantity(), barcodes));
    }

    public void delete(Context context) {
        String barcode = context.pathParam("barcode");
        Descriptor deleted = descriptorService
                .deregisterConsumable(barcode, requireOfficeId(context), requireStaffId(context))
                .orElseThrow(() -> noSuchItemType(barcode));
        context.result("Deleted item type " + deleted.name());
    }

    public void deleteLoanable(Context context) {
        int id = context.pathParamAsClass("id", Integer.class).get();
        try {
            descriptorService.deregisterLoanableDescriptor(id, requireOfficeId(context), requireStaffId(context));
        } catch (AffectedRowsException e) {
            throw new NotFoundResponse("No such item type, it may already be deleted");
        } catch (ActiveLoanException e) {
            context.status(HttpStatus.CONFLICT).result("Can't delete the item type: " + e.getMessage());
            return;
        }
        context.result("Deleted item type");
    }

    private static int requirePositiveAmount(Context context) {
        StockChange change = context.bodyAsClass(StockChange.class);
        if (change.amount() < 1) {
            throw new BadRequestResponse("The amount must be at least 1");
        }
        return change.amount();
    }

    public void restock(Context context) {
        String barcode = context.pathParam("barcode");
        int amount = requirePositiveAmount(context);
        Descriptor descriptor = descriptorService
                .restock(barcode, requireOfficeId(context), amount)
                .orElseThrow(() -> noSuchItemType(barcode));
        context.result("Restocked " + descriptor.name());
    }

    public void writeOff(Context context) {
        String barcode = context.pathParam("barcode");
        int amount = requirePositiveAmount(context);
        int officeId = requireOfficeId(context);
        try {
            Descriptor descriptor = descriptorService.writeOff(barcode, officeId, amount)
                    .orElseThrow(() -> noSuchItemType(barcode));
            context.result("Wrote off " + descriptor.name());
        } catch (QuantityException e) {
            String name = barcode;
            Optional<Descriptor> descriptor = descriptorService.findByBarcode(barcode, officeId);
            if (descriptor.isPresent()) {
                name = descriptor.get().name();
            }
            context.status(HttpStatus.CONFLICT).result("Not enough " + name + " in stock");
        }
    }
}
