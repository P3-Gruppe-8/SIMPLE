package simple.domain.alert;

import java.time.OffsetDateTime;
import simple.domain.itemmanagement.Descriptor;

public record StockAlert(
        int id, Urgency urgency, OffsetDateTime active, boolean muted, int minQuantity, Descriptor descriptor) {

    public StockAlert withDescriptor(Descriptor descriptor) {
        return new StockAlert(id, urgency, active, muted, minQuantity, descriptor);
    }
}
