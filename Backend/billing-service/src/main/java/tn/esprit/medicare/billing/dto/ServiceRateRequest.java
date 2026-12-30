package tn.esprit.medicare.billing.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;

public record ServiceRateRequest(
    @NotBlank @Size(max=100) @Schema(example="Consultation") String label,
    @NotNull @DecimalMin("0.01") @Digits(integer=8, fraction=2) @Schema(example="60.00") java.math.BigDecimal amount
) {}
