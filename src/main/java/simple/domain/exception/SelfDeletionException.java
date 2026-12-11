package simple.domain.exception;

/** IT staff can't delete themselves, so nobody is logged out by a misclick. */
public class SelfDeletionException extends RuntimeException {
    public SelfDeletionException(String message) {
        super(message);
    }
}
