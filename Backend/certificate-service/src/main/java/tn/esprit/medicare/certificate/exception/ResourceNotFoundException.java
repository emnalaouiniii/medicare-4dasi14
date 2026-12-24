package tn.esprit.medicare.certificate.exception;

/** Ressource absente : renvoie 404. */
public class ResourceNotFoundException extends RuntimeException {
    public ResourceNotFoundException(String message) {
        super(message);
    }
}
