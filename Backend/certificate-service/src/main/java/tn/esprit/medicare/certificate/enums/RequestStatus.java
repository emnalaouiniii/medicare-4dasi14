package tn.esprit.medicare.certificate.enums;

public enum RequestStatus {
    /** Envoyée par le patient, pas encore traitée */
    PENDING,
    /** Acceptée : le certificat a été délivré */
    APPROVED,
    /** Refusée par le médecin (avec un commentaire) */
    REJECTED
}
