package simple.domain.logging;

import java.time.OffsetDateTime;

/**
 * Read model for displaying a log entry, with referenced keys resolved to readable values.
 * Every field except entryId, type and time may be null depending on the entry type.
 */
public record LogEntryView(
        int entryId,
        LogEntryType type,
        OffsetDateTime time,
        String staffUsername,
        String descriptorName,
        Integer quantityDelta,
        Integer unitNumber,
        String loanableBarcode,
        OffsetDateTime agreedReturnDate,
        OffsetDateTime actualReturnDate,
        String lenderUsername,
        Integer stockAlertMinQuantity,
        String alertUrgency,
        String borrower,
        String info) {}
