package com.cinemamanager.pattern.strategy;
import java.math.BigDecimal;
public final class TarifAdulte implements TarifStrategy {
    private final BigDecimal montant;
    public TarifAdulte(GrilleTarifaire grille) { montant = grille.get("ADULTE"); }
    public TarifAdulte() { this(new GrilleTarifaire()); }
    @Override public BigDecimal calculerTarif() { return montant; }
}
