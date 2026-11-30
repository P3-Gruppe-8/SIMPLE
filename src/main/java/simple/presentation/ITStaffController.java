package simple.presentation;

import static simple.presentation.RequestHeaders.requireOfficeId;
import static simple.presentation.RequestHeaders.requireStaffId;

import io.javalin.http.Context;
import io.javalin.http.HttpStatus;
import io.javalin.http.NotFoundResponse;
import java.util.ArrayList;
import java.util.List;
import simple.domain.employee.ITStaff;
import simple.domain.employee.ITStaffRegistration;
import simple.domain.exception.AlreadyExistsException;
import simple.service.ITStaffService;

/** Handles the /staff routes. */
public class ITStaffController {
    private final ITStaffService itStaffService;

    public ITStaffController(ITStaffService itStaffService) {
        this.itStaffService = itStaffService;
    }

    public void getAll(Context context) {
        List<ITStaffDetails> staff = new ArrayList<>();
        for (ITStaff member : itStaffService.getAll(requireOfficeId(context))) {
            staff.add(new ITStaffDetails(member.userName(), member.firstName(), member.lastName()));
        }
        context.json(staff);
    }

    public void create(Context context) {
        requireStaffId(context);
        ITStaffDetails details = context.bodyAsClass(ITStaffDetails.class);
        ITStaffRegistration registration = new ITStaffRegistration(
                details.username(), details.firstName(), details.lastName(), requireOfficeId(context));
        try {
            itStaffService.create(registration);
        } catch (AlreadyExistsException e) {
            context.status(HttpStatus.CONFLICT).result(e.getMessage());
            return;
        }
        context.status(HttpStatus.CREATED).result("Added " + details.username() + " as IT staff");
    }

    // TODO: call the service
    public void update(Context context) {
        requireStaffId(context);
        context.result("Dummy: " + context.pathParam("username") + " was not saved");
    }

    public void delete(Context context) {
        requireStaffId(context);
        String username = context.pathParam("username");
        for (ITStaff member : itStaffService.getAll(requireOfficeId(context))) {
            if (member.userName().equals(username)) {
                itStaffService.delete(member.id());
                context.result("Deleted " + username + " from IT staff");
                return;
            }
        }
        throw new NotFoundResponse("Unknown staff ID " + username);
    }

    public void checkExists(Context context) {
        String username = context.pathParam("username");
        if (itStaffService.existsByUsername(username, requireOfficeId(context))) {
            context.result(username);
        } else {
            context.status(HttpStatus.NOT_FOUND).result("Unknown staff ID " + username);
        }
    }
}
