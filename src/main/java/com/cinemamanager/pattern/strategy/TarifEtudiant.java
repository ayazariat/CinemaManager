package com.cinemamanager.pattern.strategy;
import java.math.BigDecimal;
public final class TarifEtudiant implements TarifStrategy {
    private final BigDecimal montant;
    public TarifEtudiant(GrilleTarifaire grille) { montant = grille.get("ETUDIANT"); }
    public TarifEtudiant() { this(new GrilleTarifaire()); }
    @Override public BigDecimal calculerTarif() { return montant; }
}
