package simple.dataaccess.fake;

import java.util.ArrayList;
import simple.domain.transactionmanagement.LoanAgreement;

// The loans, shared like the loan_agreements table: FakeLoanAgreementRepository reads and writes them,
// and FakeLoanableDAO reads them to count the units on the shelf.
public class FakeLoanTable {
    private final ArrayList<LoanAgreement> loans = new ArrayList<>();

    public ArrayList<LoanAgreement> all() {
        return loans;
    }

    public boolean hasActiveLoan(int loanableId) {
        for (LoanAgreement loan : loans) {
            if (loan.loanable().id() == loanableId && loan.actualReturnDate() == null) {
                return true;
            }
        }
        return false;
    }
}
