package com.cinemamanager.pattern.strategy;

import com.cinemamanager.model.CategorieClient;
import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;

/** Associe chaque catégorie à sa stratégie tarifaire. */
public final class TarifStrategyResolver {
    private final Map<CategorieClient, TarifStrategy> strategies;

    public TarifStrategyResolver(GrilleTarifaire grille) {
        Objects.requireNonNull(grille, "La grille tarifaire est obligatoire.");
        EnumMap<CategorieClient, TarifStrategy> map = new EnumMap<>(CategorieClient.class);
        map.put(CategorieClient.ENFANT, new TarifEnfant(grille));
        map.put(CategorieClient.ETUDIANT, new TarifEtudiant(grille));
        map.put(CategorieClient.ADULTE, new TarifAdulte(grille));
        map.put(CategorieClient.SENIOR, new TarifSenior(grille));
        strategies = Map.copyOf(map);
    }

    public TarifStrategy resoudre(CategorieClient categorie) {
        TarifStrategy result = strategies.get(Objects.requireNonNull(categorie, "La catégorie est obligatoire."));
        if (result == null) throw new IllegalArgumentException("Aucune stratégie pour la catégorie " + categorie);
        return result;
    }
}
