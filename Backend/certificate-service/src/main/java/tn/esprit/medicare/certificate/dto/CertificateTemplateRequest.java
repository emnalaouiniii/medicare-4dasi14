package tn.esprit.medicare.certificate.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;

public record CertificateTemplateRequest(
    @NotBlank @Size(max=100) @Schema(example="Présence") String label,
    @NotBlank @Size(max=1000) @Schema(example="Attestation fictive AWD") String content
) {}
