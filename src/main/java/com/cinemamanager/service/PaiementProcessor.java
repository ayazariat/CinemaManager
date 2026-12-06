package com.cinemamanager.service;

import java.math.BigDecimal;

/** Port remplaçable du prestataire de paiement simulé. */
public interface PaiementProcessor {
    boolean encaisser(BigDecimal montant);
    boolean rembourser(BigDecimal montant);
}
