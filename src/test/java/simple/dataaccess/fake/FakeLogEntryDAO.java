package simple.dataaccess.fake;

import java.util.ArrayList;
import simple.dataaccess.dao.LogEntryDAO;
import simple.domain.logging.LogEntry;
import simple.domain.logging.LogEntryFilter;
import simple.domain.logging.LogEntryView;

// Unit tests don't check logging, so entries are thrown away.
public class FakeLogEntryDAO implements LogEntryDAO {

    @Override
    public void insert(LogEntry entry) {}

    @Override
    public ArrayList<LogEntryView> find(LogEntryFilter filter, int limit, int offset) {
        return new ArrayList<>();
    }
}
