package tn.esprit.medicare.form.exception;

/** Ressource absente : renvoie 404. */
public class ResourceNotFoundException extends RuntimeException {
    public ResourceNotFoundException(String message) {
        super(message);
    }
}
