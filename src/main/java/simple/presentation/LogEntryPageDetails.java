package simple.presentation;

import java.util.List;

/** The response of GET /log-entries: one page of entries, and whether a next page exists. */
public record LogEntryPageDetails(List<LogEntryDetails> entries, boolean hasMore) {}
