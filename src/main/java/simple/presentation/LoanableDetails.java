package simple.presentation;

/** One loanable in GET /loanables and GET /loanables/{barcode}. */
public record LoanableDetails(
        String barcode, String descriptorName, int descriptorId, int unitNumber, String infoField, int id) {}
