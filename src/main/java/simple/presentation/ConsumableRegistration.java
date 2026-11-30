package simple.presentation;

/**
 * JSON body of POST /descriptors, as sent by the register dialog form.
 */
public record ConsumableRegistration(String name, String barcode, String shelf, int minQuantity) {
}
