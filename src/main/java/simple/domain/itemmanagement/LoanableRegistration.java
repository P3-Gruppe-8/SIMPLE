package simple.domain.itemmanagement;

public record LoanableRegistration(String barcode, String infoField, int descriptorId) {
    public LoanableRegistration {
        barcode = Barcodes.normalize(barcode);
    }
}
