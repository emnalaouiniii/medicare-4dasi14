package tn.esprit.medicare.prescription.exception;

/** Requête valide mais en conflit avec l'état actuel (doublon, statut incompatible) : renvoie 409. */
public class ConflictException extends RuntimeException {
    public ConflictException(String message) {
        super(message);
    }
}
