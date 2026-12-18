package com.cinemamanager.service;

import com.cinemamanager.model.Movie;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDate;
import java.time.LocalDateTime;

/** Jeu de démonstration inséré seulement si le catalogue est vide. Les données existantes sont conservées. */
@Component
@Order(20)
@ConditionalOnProperty(name = "cinema.demo.seed", havingValue = "true")
public class DemoCatalogueInitializer implements ApplicationRunner {
    private final MovieService movies;
    private final RoomService rooms;
    private final SessionService sessions;

    public DemoCatalogueInitializer(MovieService movies, RoomService rooms, SessionService sessions) {
        this.movies = movies;
        this.rooms = rooms;
        this.sessions = sessions;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (!movies.findAll().isEmpty()) return;
        Movie metropolis = film("Metropolis", "Fritz Lang", 153, "Science-fiction", "Tous publics",
                LocalDate.of(1927, 1, 10),
                "Dans une cité futuriste, un amour impossible relie la ville haute et les travailleurs des machines.",
                "https://upload.wikimedia.org/wikipedia/commons/thumb/9/93/Metropolis-new-tower-of-babel.png/440px-Metropolis-new-tower-of-babel.png",
                "https://archive.org/download/Metropolis1927/Metropolis_512kb.mp4");
        Movie nosferatu = film("Nosferatu", "F. W. Murnau", 94, "Horreur", "Interdit aux moins de 12 ans",
                LocalDate.of(1922, 3, 15),
                "Une adaptation expressionniste de Dracula, où l'ombre du vampire s'avance dans une ville endormie.",
                "https://upload.wikimedia.org/wikipedia/commons/thumb/1/14/Nosferatu_poster.jpg/440px-Nosferatu_poster.jpg",
                "https://archive.org/download/nosferatu_1922/nosferatu_512kb.mp4");
        Movie caligari = film("Le Cabinet du docteur Caligari", "Robert Wiene", 76, "Fantastique", "Tous publics",
                LocalDate.of(1920, 2, 26),
                "Un hypnotiseur de foire et son somnambule entraînent une ville décorée d'angles impossibles.",
                "https://upload.wikimedia.org/wikipedia/commons/thumb/0/0a/The_Cabinet_of_Dr._Caligari_poster.jpg/440px-The_Cabinet_of_Dr._Caligari_poster.jpg",
                "https://archive.org/download/TheCabinetOfDrCaligari1920/Cabinet_of_Dr_Caligari_512kb.mp4");
        Movie nuit = film("La Nuit des morts-vivants", "George A. Romero", 96, "Horreur", "Interdit aux moins de 16 ans",
                LocalDate.of(1968, 10, 1),
                "Une poignée de survivants se barricade dans une ferme tandis que les morts se relèvent.",
                "https://upload.wikimedia.org/wikipedia/commons/thumb/8/8f/Night_of_the_Living_Dead_%281968%29_theatrical_poster.jpg/440px-Night_of_the_Living_Dead_%281968%29_theatrical_poster.jpg",
                "https://archive.org/download/night_of_the_living_dead/night_of_the_living_dead_512kb.mp4");
        if (!rooms.findAll().isEmpty() || !sessions.findAll().isEmpty()) return;
        var salle1 = rooms.create("Salle Lumière", 6, 8);
        var salle2 = rooms.create("Salle Méliès", 5, 8);
        LocalDateTime demain = LocalDate.now().plusDays(1).atTime(14, 0);
        sessions.schedule("VO", metropolis, salle1, demain);
        sessions.schedule("VF", caligari, salle2, demain.withHour(18));
        sessions.schedule("VF", nosferatu, salle1, demain.plusDays(1).withHour(20).withMinute(30));
        sessions.schedule("3D", nuit, salle2, demain.plusDays(1).withHour(21).withMinute(0));
    }

    private Movie film(String title, String director, int duration, String genre, String age, LocalDate release,
                       String description, String poster, String trailer) {
        return movies.create(title, director, duration, genre, age, release, description, poster, trailer);
    }
}
