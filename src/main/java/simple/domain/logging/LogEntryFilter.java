package simple.domain.logging;

/** Which of an office's log entries to show. type is null for every type, search is "" for no search. */
public record LogEntryFilter(int officeId, LogEntryType type, String search) {}
