package simple.presentation;

import static simple.presentation.RequestHeaders.requireOfficeId;

import io.javalin.http.BadRequestResponse;
import io.javalin.http.Context;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import simple.domain.logging.LogEntryFilter;
import simple.domain.logging.LogEntryPage;
import simple.domain.logging.LogEntryType;
import simple.domain.logging.LogEntryView;
import simple.service.LogService;

/** Handles the /log-entries routes. */
public class LogController {
    private final LogService logService;

    public LogController(LogService logService) {
        this.logService = logService;
    }

    // Query parameters, all optional:
    // officeId (default: the tablet's office), page (from 1), type (a LogEntryType),
    // and search (text the entry must contain). Newest entries come first.
    public void getPage(Context context) {
        int officeId = context.queryParam("officeId") == null
                ? requireOfficeId(context)
                : context.queryParamAsClass("officeId", Integer.class).get();
        int page = context.queryParamAsClass("page", Integer.class).getOrDefault(1);
        if (page < 1) {
            throw new BadRequestResponse("Page must be 1 or more");
        }
        LogEntryFilter filter = new LogEntryFilter(
                officeId,
                parseType(context.queryParam("type")),
                context.queryParamAsClass("search", String.class).getOrDefault(""));

        LogEntryPage logPage = logService.getPage(filter, page);

        List<LogEntryDetails> entries = new ArrayList<>();
        for (LogEntryView entry : logPage.entries()) {
            entries.add(new LogEntryDetails(
                    entry.entryId(),
                    entry.type().name(),
                    entry.time().toString(),
                    entry.staffUsername(),
                    entry.descriptorName(),
                    entry.quantityDelta(),
                    entry.unitNumber(),
                    entry.loanableBarcode(),
                    entry.borrower(),
                    entry.lenderUsername(),
                    toText(entry.agreedReturnDate()),
                    toText(entry.actualReturnDate()),
                    entry.stockAlertMinQuantity(),
                    entry.alertUrgency(),
                    entry.info()));
        }
        context.json(new LogEntryPageDetails(entries, logPage.hasMore()));
    }

    // null, meaning every type, when no type is given
    private static LogEntryType parseType(String type) {
        if (type == null || type.isEmpty()) {
            return null;
        }
        try {
            return LogEntryType.valueOf(type);
        } catch (IllegalArgumentException e) {
            throw new BadRequestResponse("Unknown log entry type: " + type);
        }
    }

    private static String toText(OffsetDateTime time) {
        return time == null ? null : time.toString();
    }
}
