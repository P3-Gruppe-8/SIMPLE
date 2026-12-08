package simple.presentation;

/** One log entry in GET /log-entries. Every field except id, type and time may be null. */
public record LogEntryDetails(
        int id,
        String type,
        String time,
        String staffUsername,
        String descriptorName,
        Integer unitNumber,
        Integer quantityDelta,
        String borrower,
        String info) {}
