package simple.domain.itemmanagement;

public record LoanableRegistration(String barcode, String infoField, int descriptorId, int shelfId) {
    public LoanableRegistration {
        barcode = Barcodes.normalize(barcode);
    }
}
