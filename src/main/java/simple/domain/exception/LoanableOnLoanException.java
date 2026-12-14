package simple.domain.exception;

public class LoanableOnLoanException extends RuntimeException {
    public LoanableOnLoanException(String message) {
        super(message);
    }
}
