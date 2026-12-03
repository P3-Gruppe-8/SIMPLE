package simple.presentation;

import java.util.List;

/** JSON body of GET /descriptors/{barcode}. {@code barcode} is the one that was looked up. */
public record DescriptorDetails(String barcode, String name, int quantity, List<String> barcodes) {}
