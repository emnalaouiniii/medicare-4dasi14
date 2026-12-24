package tn.esprit.medicare.appointment.exception;

/** Ressource introuvable : renvoie 404. */
public class ResourceNotFoundException extends RuntimeException {
    public ResourceNotFoundException(String message) {
        super(message);
    }
}
