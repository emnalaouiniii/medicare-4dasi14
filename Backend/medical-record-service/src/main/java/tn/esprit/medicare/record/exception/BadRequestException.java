package tn.esprit.medicare.record.exception;

/** Donnée invalide (400), par exemple un fichier d'un format non accepté. */
public class BadRequestException extends RuntimeException {

    public BadRequestException(String message) {
        super(message);
    }
}
