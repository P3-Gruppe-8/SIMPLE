package simple.presentation;

import static simple.presentation.RequestBody.requireNotBlank;
import static simple.presentation.RequestHeaders.requireOfficeId;
import static simple.presentation.RequestHeaders.requireStaffId;

import io.javalin.http.Context;
import io.javalin.http.HttpStatus;
import io.javalin.http.NotFoundResponse;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import simple.domain.employee.ITStaff;
import simple.domain.employee.ITStaffRegistration;
import simple.domain.exception.AffectedRowsException;
import simple.domain.exception.AlreadyExistsException;
import simple.domain.exception.SelfDeletionException;
import simple.service.ITStaffService;

/** Handles the /staff routes. */
public class ITStaffController {
    private final ITStaffService itStaffService;

    public ITStaffController(ITStaffService itStaffService) {
        this.itStaffService = itStaffService;
    }

    public void getAll(Context context) {
        List<ITStaffDetails> staff = new ArrayList<>();
        // the admin Log tab can ask for another office's staff
        int officeId = context.queryParam("officeId") == null
                ? requireOfficeId(context)
                : context.queryParamAsClass("officeId", Integer.class).get();
        for (ITStaff member : itStaffService.getAll(officeId)) {
            staff.add(new ITStaffDetails(
                    member.id(), member.userName(), member.firstName(), member.lastName(), !member.isDefault()));
        }
        context.json(staff);
    }

    public void create(Context context) {
        String staffId = requireStaffId(context);
        ITStaffRegistration registration = context.bodyAsClass(ITStaffRegistration.class);
        requireNotBlank(registration.username(), "username");
        try {
            itStaffService.create(registration, requireOfficeId(context), staffId);
        } catch (AlreadyExistsException e) {
            context.status(HttpStatus.CONFLICT).result(e.getMessage());
            return;
        }
        context.status(HttpStatus.CREATED).result("Added " + displayed(registration.username()) + " as IT staff");
    }

    private static String displayed(String username) {
        return username.toUpperCase(Locale.ROOT);
    }

    public void delete(Context context) {
        String staffId = requireStaffId(context);
        int id = context.pathParamAsClass("id", Integer.class).get();
        try {
            itStaffService.delete(id, requireOfficeId(context), staffId);
        } catch (AffectedRowsException e) {
            throw new NotFoundResponse("No such IT staff, they may already be deleted");
        } catch (SelfDeletionException e) {
            context.status(HttpStatus.CONFLICT).result(e.getMessage());
            return;
        }
        context.result("Deleted from IT staff");
    }

    public void checkExists(Context context) {
        String username = context.pathParam("username");
        if (itStaffService.existsByUsername(username, requireOfficeId(context))) {
            context.result(username);
        } else {
            context.status(HttpStatus.NOT_FOUND).result("Unknown staff ID " + displayed(username));
        }
    }
}
