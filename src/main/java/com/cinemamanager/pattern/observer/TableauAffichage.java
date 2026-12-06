package com.cinemamanager.pattern.observer;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

/** Publie l'événement applicatif pour les vues/tableaux de suivi. */
@Component
public class TableauAffichage implements ReservationObserver {
    private final ApplicationEventPublisher publisher;
    public TableauAffichage(ApplicationEventPublisher publisher) { this.publisher = publisher; }
    @Override public void onReservationChanged(ReservationEvenement event) { publisher.publishEvent(event); }
}
