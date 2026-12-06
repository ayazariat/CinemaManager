package com.cinemamanager.service;

import org.springframework.stereotype.Component;
import java.math.BigDecimal;

@Component
public class PaiementSimule implements PaiementProcessor {
    @Override public boolean encaisser(BigDecimal montant) { return montant != null && montant.signum() > 0; }
    @Override public boolean rembourser(BigDecimal montant) { return montant != null && montant.signum() > 0; }
}
