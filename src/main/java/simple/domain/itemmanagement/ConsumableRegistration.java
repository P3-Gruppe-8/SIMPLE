package simple.domain.itemmanagement;

public record ConsumableRegistration(String name, String barcode, int minQuantity) {
    public ConsumableRegistration {
        barcode = Barcodes.normalize(barcode);
    }
}
