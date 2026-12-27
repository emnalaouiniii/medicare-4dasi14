package tn.esprit.medicare.user.dto;

/** Contenu binaire d'une photo + son type (image/jpeg...). */
public record PhotoFile(byte[] bytes, String contentType) {
}
