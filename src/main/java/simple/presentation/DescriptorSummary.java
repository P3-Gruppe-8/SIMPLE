package simple.presentation;

/** One descriptor in GET /descriptors. Only consumables have a quantity. */
public record DescriptorSummary(int id, boolean loanable, String name, Integer quantity, String infoTemplate) {
}
