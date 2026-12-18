package com.cinemamanager.api.dto;

public record RemplissageResponse(Long sessionId, int capacite, int occupees, int disponibles,
                                  int tauxRemplissage, boolean complete) { }
