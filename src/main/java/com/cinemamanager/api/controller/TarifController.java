package com.cinemamanager.api.controller;

import com.cinemamanager.api.dto.CalculTarifRequest;
import com.cinemamanager.api.dto.TarifReservationResponse;
import com.cinemamanager.service.CatalogueService;
import com.cinemamanager.service.ReservationService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;
import java.math.BigDecimal;
import java.util.Map;

@RestController
@RequestMapping("/api/tarifs")
public class TarifController {
    private final CatalogueService catalogue;
    private final ReservationService reservations;
    public TarifController(CatalogueService catalogue, ReservationService reservations) {
        this.catalogue = catalogue;
        this.reservations = reservations;
    }
    @GetMapping public Map<String, BigDecimal> grille() { return catalogue.grilleTarifaire(); }
    @PostMapping("/estimation") public TarifReservationResponse estimer(@Valid @RequestBody CalculTarifRequest request) {
        return reservations.devis(request);
    }
}
