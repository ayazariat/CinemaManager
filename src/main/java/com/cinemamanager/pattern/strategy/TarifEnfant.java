package com.cinemamanager.pattern.strategy;
import java.math.BigDecimal;
public final class TarifEnfant implements TarifStrategy {
    private final BigDecimal montant;
    public TarifEnfant(GrilleTarifaire grille) { montant = grille.get("ENFANT"); }
    public TarifEnfant() { this(new GrilleTarifaire()); }
    @Override public BigDecimal calculerTarif() { return montant; }
}
