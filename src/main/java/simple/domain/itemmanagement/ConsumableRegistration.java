package simple.domain.itemmanagement;

public record ConsumableRegistration(String name, String barcode, String shelf, int minQuantity) {
    public ConsumableRegistration {
        barcode = Barcodes.normalize(barcode);
    }
}
