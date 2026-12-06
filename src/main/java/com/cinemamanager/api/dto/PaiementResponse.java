package com.cinemamanager.api.dto;

import com.cinemamanager.model.StatutPaiement;
import com.cinemamanager.model.StatutReservation;
import java.math.BigDecimal;
import java.time.LocalDateTime;

public record PaiementResponse(Long id, Long reservationId, BigDecimal montant, String devise,
                              StatutPaiement statut, StatutReservation statutReservation,
                              LocalDateTime payeLe, LocalDateTime rembourseLe,
                              String reference) { }
