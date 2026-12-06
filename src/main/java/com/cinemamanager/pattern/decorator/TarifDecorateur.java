package com.cinemamanager.pattern.decorator;

import com.cinemamanager.pattern.strategy.TarifStrategy;
import java.util.Objects;

/** Base des suppléments composables autour d'une stratégie tarifaire. */
public abstract class TarifDecorateur implements TarifStrategy {
    protected final TarifStrategy tarif;
    protected TarifDecorateur(TarifStrategy tarif) { this.tarif = Objects.requireNonNull(tarif, "Le tarif enveloppé est obligatoire."); }
}
