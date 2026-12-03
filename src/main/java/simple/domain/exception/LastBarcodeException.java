package simple.domain.exception;

/** A consumable item type needs at least one barcode, or it can't be scanned. */
public class LastBarcodeException extends RuntimeException {
    public LastBarcodeException(String message) {
        super(message);
    }
}
