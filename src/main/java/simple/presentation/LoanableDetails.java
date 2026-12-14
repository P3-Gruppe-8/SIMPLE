package simple.presentation;

/** One loanable in GET /loanables. */
public record LoanableDetails(
        String barcode, String descriptorName, int descriptorId, int unitNumber, String infoField, int id) {}
