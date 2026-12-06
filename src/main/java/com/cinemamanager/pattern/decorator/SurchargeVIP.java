package com.cinemamanager.pattern.decorator;
import com.cinemamanager.pattern.strategy.GrilleTarifaire;
import com.cinemamanager.pattern.strategy.TarifStrategy;
import java.math.BigDecimal;
public final class SurchargeVIP extends TarifDecorateur {
    private final BigDecimal montant;
    public SurchargeVIP(TarifStrategy tarif, GrilleTarifaire grille) { super(tarif); montant = grille.get("SURCHARGE_VIP"); }
    public SurchargeVIP(TarifStrategy tarif) { this(tarif, new GrilleTarifaire()); }
    @Override public BigDecimal calculerTarif() { return tarif.calculerTarif().add(montant); }
}
