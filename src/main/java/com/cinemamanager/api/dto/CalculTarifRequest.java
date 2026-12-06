package com.cinemamanager.api.dto;

import jakarta.validation.constraints.*;
import java.util.List;

public record CalculTarifRequest(
        @NotNull Long sessionId,
        @NotNull @Min(0) @Max(120) Integer age,
        boolean justificatifEtudiantValide,
        @NotEmpty @Size(max = 20) List<@NotNull @Positive Long> seatIds) { }
