package com.cinemamanager.api.dto;

import com.cinemamanager.model.CategorieClient;
import java.math.BigDecimal;
import java.util.List;

public record TarifReservationResponse(Long sessionId, CategorieClient categorieClient, String devise,
                                        BigDecimal totalBase, BigDecimal totalSurcharge3D,
                                        BigDecimal totalSurchargeVIP, BigDecimal totalSurchargeWeekend,
                                        BigDecimal total, List<SiegeTarifeResponse> sieges) { }
