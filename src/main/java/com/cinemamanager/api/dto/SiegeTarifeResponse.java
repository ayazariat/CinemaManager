package com.cinemamanager.api.dto;

import java.math.BigDecimal;

public record SiegeTarifeResponse(Long seatId, String rangee, int numero, boolean vip,
                                   BigDecimal tarifBase, BigDecimal surcharge3D,
                                   BigDecimal surchargeVIP, BigDecimal surchargeWeekend,
                                   BigDecimal total) { }
