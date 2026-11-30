package ro.receipt.backend.exceptions.anaf;

public class AnafNotFoundException extends RuntimeException {
    public AnafNotFoundException(String cui) {
        super("CUI not found at ANAF: " + cui);
    }
}
