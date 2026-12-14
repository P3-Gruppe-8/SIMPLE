package simple.presentation;

import static simple.presentation.RequestBody.requireNotBlank;
import static simple.presentation.RequestHeaders.requireOfficeId;
import static simple.presentation.RequestHeaders.requireStaffId;

import io.javalin.http.ConflictResponse;
import io.javalin.http.Context;
import io.javalin.http.HttpStatus;
import simple.domain.exception.AlreadyExistsException;
import simple.domain.itemmanagement.Office;
import simple.domain.itemmanagement.OfficeRegistration;
import simple.service.OfficeService;

/** Handles the /offices routes. */
public class OfficeController {
    private final OfficeService officeService;

    public OfficeController(OfficeService officeService) {
        this.officeService = officeService;
    }

    public void getAll(Context context) {
        context.json(officeService.getAll());
    }

    public void create(Context context) {
        String staffId = requireStaffId(context);
        OfficeRegistration registration = context.bodyAsClass(OfficeRegistration.class);
        requireNotBlank(registration.name(), "name");
        requireNotBlank(registration.address(), "address");
        Office office;
        try {
            office = officeService.create(registration, requireOfficeId(context), staffId);
        } catch (AlreadyExistsException e) {
            throw new ConflictResponse(e.getMessage());
        }
        context.status(HttpStatus.CREATED).result("Created the office " + office.name());
    }
}
