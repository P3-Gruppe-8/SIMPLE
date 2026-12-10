package simple.dataaccess.dao;

import java.util.ArrayList;
import simple.domain.logging.LogEntry;
import simple.domain.logging.LogEntryFilter;
import simple.domain.logging.LogEntryView;

public interface LogEntryDAO {
    public void insert(LogEntry entry);

    // at most limit entries matching the filter, skipping the first offset
    public ArrayList<LogEntryView> find(LogEntryFilter filter, int limit, int offset);
}
