package simple.presentation;

/** One loanable in GET /loanables. */
public record LoanableDetails(String barcode, int descriptorId, int unitNumber, String infoField) {}
