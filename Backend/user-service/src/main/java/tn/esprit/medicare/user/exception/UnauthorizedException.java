package tn.esprit.medicare.user.exception;

/** Identifiants faux ou token invalide : renvoie 401. */
public class UnauthorizedException extends RuntimeException {
    public UnauthorizedException(String message) {
        super(message);
    }
}
