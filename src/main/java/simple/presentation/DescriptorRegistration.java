package simple.presentation;

/** JSON body of POST /descriptors. */
public record DescriptorRegistration(
        String name, String barcode, String shelf, int minQuantity, boolean loanable, String infoTemplate) {}
