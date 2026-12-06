package com.cinemamanager.api.dto;

import jakarta.validation.constraints.*;
import java.util.List;

public record CreationReservationRequest(
        @NotNull Long sessionId,
        @NotBlank @Size(max = 100) String nom,
        @NotBlank @Email @Size(max = 180) String email,
        @NotNull @Min(0) @Max(120) Integer age,
        boolean justificatifEtudiantValide,
        @NotEmpty @Size(max = 20) List<@NotNull @Positive Long> seatIds,
        @Size(max = 120) String acteur) { }
