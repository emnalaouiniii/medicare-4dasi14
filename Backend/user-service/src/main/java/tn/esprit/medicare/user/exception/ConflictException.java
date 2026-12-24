package tn.esprit.medicare.user.exception;

/** Règle métier violée (doublon, état incompatible) : renvoie 409. */
public class ConflictException extends RuntimeException {
    public ConflictException(String message) {
        super(message);
    }
}
