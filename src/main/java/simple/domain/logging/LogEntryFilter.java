package simple.domain.logging;

/** Which of an office's log entries to show. type and itStaffId are null to not filter by them. */
public record LogEntryFilter(int officeId, LogEntryType type, Integer itStaffId) {}
