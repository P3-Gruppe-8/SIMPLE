package simple.service;

import java.util.ArrayList;
import simple.dataaccess.dao.LogEntryDAO;
import simple.domain.logging.LogEntryFilter;
import simple.domain.logging.LogEntryPage;
import simple.domain.logging.LogEntryView;

public class LogService {
    public static final int PAGE_SIZE = 100;

    private final LogEntryDAO logEntryDAO;

    public LogService(LogEntryDAO logEntryDAO) {
        this.logEntryDAO = logEntryDAO;
    }

    // page starts at 1
    public LogEntryPage getPage(LogEntryFilter filter, int page) {
        if (page < 1) {
            throw new IllegalArgumentException("Page must be 1 or more, but was " + page);
        }
        // one extra entry tells whether there is a next page
        ArrayList<LogEntryView> entries = logEntryDAO.find(filter, PAGE_SIZE + 1, (page - 1) * PAGE_SIZE);
        boolean hasMore = entries.size() > PAGE_SIZE;
        if (hasMore) {
            entries.remove(PAGE_SIZE);
        }
        return new LogEntryPage(entries, hasMore);
    }
}
