package simple.domain.logging;

import java.time.OffsetDateTime;

/**
 * Read model for displaying a log entry, with its staff member, item type and unit looked up by name.
 * Every field except entryId, type and time may be null depending on the entry type.
 */
public record LogEntryView(
        int entryId,
        LogEntryType type,
        OffsetDateTime time,
        String staffUsername,
        String descriptorName,
        Integer unitNumber,
        Integer quantityDelta,
        String borrower,
        String info) {}
