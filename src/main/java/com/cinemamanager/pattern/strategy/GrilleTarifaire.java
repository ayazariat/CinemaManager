package com.cinemamanager.pattern.strategy;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.util.Collections;
import java.util.Map;
import org.springframework.stereotype.Component;

/** Charge les tarifs depuis la configuration classpath tarifs.json. */
@Component
public final class GrilleTarifaire {
    private final Map<String, BigDecimal> montants;

    public GrilleTarifaire() {
        try (InputStream input = GrilleTarifaire.class.getResourceAsStream("/tarifs.json")) {
            if (input == null) throw new IllegalStateException("Configuration tarifs.json introuvable.");
            montants = new ObjectMapper().readValue(input, new TypeReference<>() {});
        } catch (IOException e) {
            throw new IllegalStateException("Impossible de charger tarifs.json.", e);
        }
    }

    public BigDecimal get(String cle) {
        BigDecimal montant = montants.get(cle);
        if (montant == null || montant.signum() < 0) throw new IllegalArgumentException("Tarif absent ou invalide : " + cle);
        return montant.setScale(2, java.math.RoundingMode.UNNECESSARY);
    }

    public Map<String, BigDecimal> tousLesTarifs() { return Collections.unmodifiableMap(montants); }
}
