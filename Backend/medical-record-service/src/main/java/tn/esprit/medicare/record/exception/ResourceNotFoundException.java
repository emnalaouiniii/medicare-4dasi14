package tn.esprit.medicare.record.exception;

/** Ressource introuvable : renvoie 404. */
public class ResourceNotFoundException extends RuntimeException {
    public ResourceNotFoundException(String message) {
        super(message);
    }
}
