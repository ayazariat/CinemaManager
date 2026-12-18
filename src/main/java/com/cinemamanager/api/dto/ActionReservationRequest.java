package com.cinemamanager.api.dto;

import jakarta.validation.constraints.Size;

public record ActionReservationRequest(@Size(max = 120) String acteur, Boolean simulerAcceptation) { }
