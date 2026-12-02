package simple.domain.exception;

public class UnknownStaffException extends RuntimeException {
    public UnknownStaffException(String username) {
        super("Unknown staff ID " + username + ", log in again");
    }
}
