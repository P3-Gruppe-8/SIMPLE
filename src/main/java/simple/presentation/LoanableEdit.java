package simple.presentation;

/** JSON body of PUT /loanables/{barcode}. */
public record LoanableEdit(String barcode, String infoField) {}
