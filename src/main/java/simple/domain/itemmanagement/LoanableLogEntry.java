package simple.domain.itemmanagement;

import java.time.OffsetDateTime;

public record LoanableLogEntry(int id, String barcode, int unitNumber, String infoField, OffsetDateTime deleted,
        int descriptorId) {

}
