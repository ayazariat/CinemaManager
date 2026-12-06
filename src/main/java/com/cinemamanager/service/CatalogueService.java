package com.cinemamanager.service;

import com.cinemamanager.api.dto.SiegeTarifeResponse;
import com.cinemamanager.api.dto.TarifReservationResponse;
import com.cinemamanager.model.*;
import com.cinemamanager.pattern.decorator.Surcharge3D;
import com.cinemamanager.pattern.decorator.SurchargeVIP;
import com.cinemamanager.pattern.decorator.SurchargeWeekend;
import com.cinemamanager.pattern.strategy.GrilleTarifaire;
import com.cinemamanager.pattern.strategy.TarifStrategy;
import com.cinemamanager.pattern.strategy.TarifStrategyResolver;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

/** Calcule les tarifs détaillés avec Strategy et Decorator, selon la date de la séance. */
@Service
public class CatalogueService {
    private static final String DEVISE = "DT";
    private final GrilleTarifaire grille;
    private final TarifStrategyResolver resolver;

    @Autowired
    public CatalogueService(GrilleTarifaire grille) {
        this.grille = grille;
        this.resolver = new TarifStrategyResolver(grille);
    }

    public CatalogueService() { this(new GrilleTarifaire()); }

    public BigDecimal calculerTarifSiege(Client client, Session seance, Seat siege, LocalDateTime date) {
        Objects.requireNonNull(client, "Le client est obligatoire.");
        Objects.requireNonNull(seance, "La séance est obligatoire.");
        Objects.requireNonNull(siege, "Le siège est obligatoire.");
        Objects.requireNonNull(date, "La date est obligatoire.");
        return calculerTarifSiegeDetail(client.categorie(), seance, siege, date).total();
    }

    public TarifReservationResponse calculerTarifReservation(Client client, Session seance, List<Seat> sieges) {
        Objects.requireNonNull(client, "Le client est obligatoire.");
        Objects.requireNonNull(seance, "La séance est obligatoire.");
        if (sieges == null || sieges.isEmpty()) throw new IllegalArgumentException("Sélectionnez au moins un siège.");
        List<SiegeTarifeResponse> details = sieges.stream()
                .map(siege -> calculerTarifSiegeDetail(client.categorie(), seance, siege, seance.getDateTime()))
                .toList();
        BigDecimal base = somme(details, SiegeTarifeResponse::tarifBase);
        BigDecimal troisD = somme(details, SiegeTarifeResponse::surcharge3D);
        BigDecimal vip = somme(details, SiegeTarifeResponse::surchargeVIP);
        BigDecimal weekend = somme(details, SiegeTarifeResponse::surchargeWeekend);
        BigDecimal total = somme(details, SiegeTarifeResponse::total);
        return new TarifReservationResponse(seance.getId(), client.categorie(), DEVISE,
                base, troisD, vip, weekend, total, details);
    }

    public BigDecimal calculerTarifSiege(CategorieClient categorie, Session seance, Seat siege, LocalDateTime date) {
        return calculerTarifSiegeDetail(categorie, seance, siege, date).total();
    }

    public SiegeTarifeResponse calculerTarifSiegeDetail(CategorieClient categorie, Session seance, Seat siege, LocalDateTime date) {
        Objects.requireNonNull(categorie, "La catégorie client est obligatoire.");
        Objects.requireNonNull(seance, "La séance est obligatoire.");
        Objects.requireNonNull(siege, "Le siège est obligatoire.");
        Objects.requireNonNull(date, "La date est obligatoire.");
        BigDecimal base = resolver.resoudre(categorie).calculerTarif();
        BigDecimal surcharge3D = seance.getFormat() == FormatSeance.FORMAT_3D ? grille.get("SURCHARGE_3D") : zero();
        BigDecimal surchargeVip = siege.isVip() ? grille.get("SURCHARGE_VIP") : zero();
        DayOfWeek day = date.getDayOfWeek();
        BigDecimal surchargeWeekend = day == DayOfWeek.SATURDAY || day == DayOfWeek.SUNDAY
                ? grille.get("SURCHARGE_WEEKEND") : zero();
        TarifStrategy tarif = resolver.resoudre(categorie);
        if (surcharge3D.signum() > 0) tarif = new Surcharge3D(tarif, grille);
        if (surchargeVip.signum() > 0) tarif = new SurchargeVIP(tarif, grille);
        if (surchargeWeekend.signum() > 0) tarif = new SurchargeWeekend(tarif, grille);
        BigDecimal total = tarif.calculerTarif().setScale(2, RoundingMode.UNNECESSARY);
        return new SiegeTarifeResponse(siege.getId(), siege.getRow(), siege.getNumber(), siege.isVip(),
                base, surcharge3D, surchargeVip, surchargeWeekend, total);
    }

    public java.util.Map<String, BigDecimal> grilleTarifaire() { return grille.tousLesTarifs(); }

    private static BigDecimal somme(List<SiegeTarifeResponse> details,
                                     java.util.function.Function<SiegeTarifeResponse, BigDecimal> montant) {
        return details.stream().map(montant).reduce(zero(), BigDecimal::add).setScale(2, RoundingMode.UNNECESSARY);
    }
    private static BigDecimal zero() { return BigDecimal.ZERO.setScale(2); }
}
