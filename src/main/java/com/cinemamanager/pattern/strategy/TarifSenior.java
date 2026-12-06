package com.cinemamanager.pattern.strategy;
import java.math.BigDecimal;
public final class TarifSenior implements TarifStrategy {
    private final BigDecimal montant;
    public TarifSenior(GrilleTarifaire grille) { montant = grille.get("SENIOR"); }
    public TarifSenior() { this(new GrilleTarifaire()); }
    @Override public BigDecimal calculerTarif() { return montant; }
}
