package com.cinemamanager.pattern.strategy;

import java.math.BigDecimal;

/** Calcule le tarif de base associé à une catégorie de client. */
@FunctionalInterface
public interface TarifStrategy {
    BigDecimal calculerTarif();
}
