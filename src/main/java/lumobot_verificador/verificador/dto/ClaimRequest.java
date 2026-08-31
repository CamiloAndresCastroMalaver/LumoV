package lumobot_verificador.verificador.dto;

import jakarta.validation.constraints.NotBlank;

    public record ClaimRequest(
    @NotBlank String claim
) {}

