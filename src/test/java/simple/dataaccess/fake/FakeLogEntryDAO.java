package simple.dataaccess.fake;

import simple.domain.dao.LogEntryDAO;
import simple.domain.logging.LogEntry;

// Unit tests don't check logging, so entries are thrown away.
public class FakeLogEntryDAO implements LogEntryDAO {

    @Override
    public void insert(LogEntry entry) {}
}
