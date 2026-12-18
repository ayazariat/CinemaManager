package com.cinemamanager.api.dto;

import com.cinemamanager.model.CategorieClient;
import com.cinemamanager.model.StatutPaiement;
import com.cinemamanager.model.StatutReservation;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record ReservationResponse(Long id, Long sessionId, String film, LocalDateTime dateSeance,
                                   String client, String email, int age, CategorieClient categorie,
                                   StatutReservation statut, StatutPaiement statutPaiement,
                                   BigDecimal montantTotal, String devise, LocalDateTime creeLe,
                                   LocalDateTime expireLe, List<SiegeTarifeResponse> sieges,
                                   String salle, String format) { }
