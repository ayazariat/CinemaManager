package com.cinemamanager.api.dto;

import java.util.List;

public record TableauDeBordResponse(long films, long salles, long seances, long reservations, long utilisateurs,
                                    long confirmees, long annulees, long enAttente, long remboursees,
                                    List<ReservationResponse> dernieres) { }
