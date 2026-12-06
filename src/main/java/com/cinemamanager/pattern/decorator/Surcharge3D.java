package com.cinemamanager.pattern.decorator;
import com.cinemamanager.pattern.strategy.GrilleTarifaire;
import com.cinemamanager.pattern.strategy.TarifStrategy;
import java.math.BigDecimal;
public final class Surcharge3D extends TarifDecorateur {
    private final BigDecimal montant;
    public Surcharge3D(TarifStrategy tarif, GrilleTarifaire grille) { super(tarif); montant = grille.get("SURCHARGE_3D"); }
    public Surcharge3D(TarifStrategy tarif) { this(tarif, new GrilleTarifaire()); }
    @Override public BigDecimal calculerTarif() { return tarif.calculerTarif().add(montant); }
}
