package tn.esprit.medicare.certificate.enums;

/** Types de certificat qu'un patient peut demander. */
public enum CertificateType {
    /** Certificat médical simple (état de santé) */
    MEDICAL,
    /** Arrêt de travail / repos (nombre de jours) */
    ARRET_TRAVAIL,
    /** Aptitude à la pratique du sport */
    APTITUDE_SPORT,
    /** Attestation de présence à une consultation */
    PRESENCE
}
