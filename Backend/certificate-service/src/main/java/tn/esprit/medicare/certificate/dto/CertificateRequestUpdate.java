package tn.esprit.medicare.certificate.dto;

import jakarta.validation.constraints.*;
import tn.esprit.medicare.certificate.enums.CertificateType;

public record CertificateRequestUpdate(@NotNull CertificateType type,
                                       @NotBlank @Size(max = 500) String reason) {}
