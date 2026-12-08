package simple.domain.logging;

import java.util.ArrayList;

/** One page of the log, and whether there are more entries after it. */
public record LogEntryPage(ArrayList<LogEntryView> entries, boolean hasMore) {}
