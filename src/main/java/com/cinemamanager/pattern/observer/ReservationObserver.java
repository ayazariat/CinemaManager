package com.cinemamanager.pattern.observer;

@FunctionalInterface
public interface ReservationObserver {
    void onReservationChanged(ReservationEvenement evenement);
}
