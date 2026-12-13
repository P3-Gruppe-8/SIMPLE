package simple.domain.exception;

public class ImpossibleDateException extends RuntimeException {

    public ImpossibleDateException(String message) {
        super(message);
    }
}
