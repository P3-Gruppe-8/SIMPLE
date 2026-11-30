package simple.presentation;

/** One active loan in GET /loan-agreements. */
public record LoanAgreementDetails(
        int id,
        String itemType,
        int unitNumber,
        String barcode,
        String borrower,
        String lender,
        String loanTime,
        String agreedReturnDate,
        String note,
        boolean overdue) {}
