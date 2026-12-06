package com.cinemamanager.pattern;

import com.cinemamanager.model.*;
import com.cinemamanager.pattern.decorator.*;
import com.cinemamanager.pattern.strategy.*;
import com.cinemamanager.service.CatalogueService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import static org.junit.jupiter.api.Assertions.*;

class TarifPatternsTest {
    private final GrilleTarifaire grille = new GrilleTarifaire();
    private final TarifStrategyResolver resolver = new TarifStrategyResolver(grille);

    @Test void tarifsDeBaseDuTableau3() {
        assertEquals(new BigDecimal("4.00"), new TarifEnfant(grille).calculerTarif());
        assertEquals(new BigDecimal("6.00"), new TarifEtudiant(grille).calculerTarif());
        assertEquals(new BigDecimal("9.00"), new TarifAdulte(grille).calculerTarif());
        assertEquals(new BigDecimal("7.00"), new TarifSenior(grille).calculerTarif());
    }

    @Test void leResolveurAssocieLaCategorieAttendue() {
        assertInstanceOf(TarifEnfant.class, resolver.resoudre(CategorieClient.ENFANT));
        assertInstanceOf(TarifEtudiant.class, resolver.resoudre(CategorieClient.ETUDIANT));
        assertInstanceOf(TarifAdulte.class, resolver.resoudre(CategorieClient.ADULTE));
        assertInstanceOf(TarifSenior.class, resolver.resoudre(CategorieClient.SENIOR));
    }

    @ParameterizedTest(name = "{0}, {1} = {2} DT")
    @CsvSource({
        "ENFANT,aucune,4.00", "ENFANT,3D,6.00", "ENFANT,VIP,7.00", "ENFANT,weekend,5.00", "ENFANT,3D+VIP,9.00", "ENFANT,3D+weekend,7.00", "ENFANT,VIP+weekend,8.00", "ENFANT,toutes,10.00",
        "ETUDIANT,aucune,6.00", "ETUDIANT,3D,8.00", "ETUDIANT,VIP,9.00", "ETUDIANT,weekend,7.00", "ETUDIANT,3D+VIP,11.00", "ETUDIANT,3D+weekend,9.00", "ETUDIANT,VIP+weekend,10.00", "ETUDIANT,toutes,12.00",
        "ADULTE,aucune,9.00", "ADULTE,3D,11.00", "ADULTE,VIP,12.00", "ADULTE,weekend,10.00", "ADULTE,3D+VIP,14.00", "ADULTE,3D+weekend,12.00", "ADULTE,VIP+weekend,13.00", "ADULTE,toutes,15.00",
        "SENIOR,aucune,7.00", "SENIOR,3D,9.00", "SENIOR,VIP,10.00", "SENIOR,weekend,8.00", "SENIOR,3D+VIP,12.00", "SENIOR,3D+weekend,10.00", "SENIOR,VIP+weekend,11.00", "SENIOR,toutes,13.00"
    })
    void tarifsParametresPourCategoriesEtToutesCombinaisons(String categorie, String options, String attendu) {
        TarifStrategy tarif = resolver.resoudre(CategorieClient.valueOf(categorie));
        if (options.contains("3D") || options.equals("toutes")) tarif = new Surcharge3D(tarif, grille);
        if (options.contains("VIP") || options.equals("toutes")) tarif = new SurchargeVIP(tarif, grille);
        if (options.contains("weekend") || options.equals("toutes")) tarif = new SurchargeWeekend(tarif, grille);
        assertEquals(new BigDecimal(attendu), tarif.calculerTarif());
    }

    @Test void lOrdreDesDecorateursNeChangePasLeTotal() {
        TarifStrategy premier = new Surcharge3D(new SurchargeVIP(new TarifAdulte(grille), grille), grille);
        TarifStrategy second = new SurchargeVIP(new Surcharge3D(new TarifAdulte(grille), grille), grille);
        assertEquals(new BigDecimal("14.00"), premier.calculerTarif());
        assertEquals(premier.calculerTarif(), second.calculerTarif());
    }

    @Test void calculeSiegeVipEn3DLeSamediSansDoubleFacturation() {
        Room room = new Room(null, "Salle", 1, 1);
        Seat vip = new Seat(null, "A", 1, true, room);
        Movie movie = new Movie(null, "Film", "Réalisateur", 90, "Drame", "Tous publics", LocalDate.of(2020, 1, 1));
        Session seance = new Session(null, movie, room, LocalDateTime.of(2026, 11, 28, 18, 0), FormatSeance.FORMAT_3D);
        Client adulte = new Client(1L, "A", "a@example.test", 30, CategorieClient.ADULTE);
        assertEquals(new BigDecimal("15.00"), new CatalogueService().calculerTarifSiege(adulte, seance, vip, seance.getDateTime()));
    }
}
