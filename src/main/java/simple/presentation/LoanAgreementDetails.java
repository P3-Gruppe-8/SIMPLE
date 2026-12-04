package simple.presentation;

/** One active loan in GET /loan-agreements. */
public record LoanAgreementDetails(
        int id,
        String descriptorName,
        int unitNumber,
        String barcode,
        String borrower,
        String lender,
        String loanTime,
        String agreedReturnDate,
        String note,
        boolean overdue) {}
