package com.cinemamanager.pattern.observer;

import org.springframework.stereotype.Component;
import java.util.List;

@Component
public class ReservationNotifier {
    private final List<ReservationObserver> observers;
    public ReservationNotifier(List<ReservationObserver> observers) { this.observers = List.copyOf(observers); }
    public void publier(ReservationEvenement evenement) { observers.forEach(observer -> observer.onReservationChanged(evenement)); }
}
