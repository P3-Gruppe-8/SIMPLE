package simple.domain.alert;

public record StockAlertLogEntry(int id, Urgency urgency, boolean active, boolean muted, int minQuantity,
        int descriptorId) {

}
