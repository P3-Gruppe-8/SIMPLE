package simple.presentation;

/** JSON body of PUT /descriptors/{barcode} and PUT /descriptors/id/{id}. */
public record DescriptorEdit(
        String name, boolean loanable, Integer quantity, Integer minQuantity, String infoTemplate) {}
