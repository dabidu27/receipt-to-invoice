package ro.receipt.backend.exceptions.anaf;

public class AnafUnavailableException extends RuntimeException {
    public AnafUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }
}
