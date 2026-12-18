package com.cinemamanager.service;

import com.cinemamanager.api.dto.TableauDeBordResponse;
import com.cinemamanager.model.StatutReservation;
import com.cinemamanager.repository.MovieRepository;
import com.cinemamanager.repository.ReservationRepository;
import com.cinemamanager.repository.RoomRepository;
import com.cinemamanager.repository.SessionRepository;
import com.cinemamanager.repository.UserAccountRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class TableauDeBordService {
    private final MovieRepository movies;
    private final RoomRepository rooms;
    private final SessionRepository sessions;
    private final ReservationRepository reservations;
    private final UserAccountRepository users;
    private final ReservationService reservationService;

    public TableauDeBordService(MovieRepository movies, RoomRepository rooms, SessionRepository sessions,
                                ReservationRepository reservations, UserAccountRepository users,
                                ReservationService reservationService) {
        this.movies = movies;
        this.rooms = rooms;
        this.sessions = sessions;
        this.reservations = reservations;
        this.users = users;
        this.reservationService = reservationService;
    }

    public TableauDeBordResponse synthese() {
        return new TableauDeBordResponse(
                movies.count(), rooms.count(), sessions.count(), reservations.count(), users.count(),
                reservations.countByStatut(StatutReservation.CONFIRMEE),
                reservations.countByStatut(StatutReservation.ANNULEE),
                reservations.countByStatut(StatutReservation.EN_ATTENTE),
                reservations.countByStatut(StatutReservation.REMBOURSEE),
                reservationService.recentes(8));
    }
}
