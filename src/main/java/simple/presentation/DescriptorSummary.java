package simple.presentation;

/** One item type in GET /descriptors. */
public record DescriptorSummary(
        int id,
        boolean loanable,
        String barcode,
        String name,
        Integer quantity,
        Integer minQuantity,
        String infoTemplate) {}
