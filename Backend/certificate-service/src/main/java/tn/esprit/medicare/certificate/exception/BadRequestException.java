package tn.esprit.medicare.certificate.exception;

/** Données incohérentes détectées par le service : renvoie 400. */
public class BadRequestException extends RuntimeException {
    public BadRequestException(String message) {
        super(message);
    }
}
