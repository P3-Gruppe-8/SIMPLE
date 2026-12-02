package simple.domain.exception;

public class ActiveLoanException extends RuntimeException {
    public ActiveLoanException(int activeLoans) {
        super(activeLoans == 1 ? "1 unit is still on loan" : activeLoans + " units are still on loan");
    }
}
