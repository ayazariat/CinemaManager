package com.cinemamanager;

import com.cinemamanager.exception.EntityNotFoundException;
import com.cinemamanager.exception.ScheduleConflictException;
import com.cinemamanager.model.Movie;
import com.cinemamanager.model.Room;
import com.cinemamanager.model.Session;
import com.cinemamanager.repository.MovieRepository;
import com.cinemamanager.repository.RoomRepository;
import com.cinemamanager.repository.SessionRepository;
import com.cinemamanager.service.MovieService;
import com.cinemamanager.service.RoomService;
import com.cinemamanager.service.SessionService;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.NoSuchElementException;
import java.util.Scanner;

/** Point d'entrée de l'application console CinemaManager. */
public final class Main {
    private final Scanner scanner = new Scanner(System.in);
    private final MovieService movieService;
    private final RoomService roomService;
    private final SessionService sessionService;
    private long nextMovieId = 1;
    private long nextRoomId = 1;

    private Main() {
        MovieRepository movieRepository = new MovieRepository();
        RoomRepository roomRepository = new RoomRepository();
        SessionRepository sessionRepository = new SessionRepository();
        movieService = new MovieService(movieRepository);
        roomService = new RoomService(roomRepository);
        sessionService = new SessionService(movieRepository, roomRepository, sessionRepository);
    }

    public static void main(String[] args) {
        new Main().run();
    }

    private void run() {
        System.out.println("=== CinemaManager — gestion du cinéma ===");
        boolean running = true;
        while (running && scanner.hasNextLine()) {
            printMainMenu();
            int choice = readInt("Votre choix : ");
            try {
                switch (choice) {
                    case 1 -> manageMovies();
                    case 2 -> manageRooms();
                    case 3 -> manageSessions();
                    case 0 -> running = false;
                    default -> System.out.println("Choix inconnu.");
                }
            } catch (EntityNotFoundException | ScheduleConflictException | IllegalArgumentException
                     | DateTimeParseException exception) {
                System.out.println("Opération impossible : " + exception.getMessage());
            } catch (NoSuchElementException exception) {
                running = false;
            }
        }
        System.out.println("Au revoir.");
    }

    private void printMainMenu() {
        System.out.println("\n1. Gérer les films");
        System.out.println("2. Gérer les salles");
        System.out.println("3. Gérer les séances");
        System.out.println("0. Quitter");
    }

    private void manageMovies() {
        System.out.println("\n--- Films ---");
        System.out.println("1. Ajouter  2. Lister  3. Rechercher  4. Modifier  5. Supprimer  0. Retour");
        switch (readInt("Votre choix : ")) {
            case 1 -> addMovie();
            case 2 -> listMovies();
            case 3 -> searchMovies();
            case 4 -> updateMovie();
            case 5 -> deleteMovie();
            case 0 -> { }
            default -> System.out.println("Choix inconnu.");
        }
    }

    private void addMovie() {
        Movie movie = readMovie(nextMovieId);
        movieService.add(movie);
        nextMovieId++;
        System.out.println("Film ajouté avec l'identifiant " + movie.getId() + ".");
    }

    private Movie readMovie(long id) {
        String title = readText("Titre : ");
        String director = readText("Réalisateur : ");
        int duration = readPositiveInt("Durée en minutes : ");
        String genre = readText("Genre : ");
        String ageRating = readText("Classification d'âge : ");
        LocalDate releaseDate = readDate("Date de sortie (AAAA-MM-JJ) : ");
        return new Movie(id, title, director, duration, genre, ageRating, releaseDate);
    }

    private void listMovies() {
        if (movieService.findAll().isEmpty()) {
            System.out.println("Aucun film enregistré.");
            return;
        }
        movieService.findAll().forEach(this::printMovie);
    }

    private void searchMovies() {
        String query = readText("Titre à rechercher : ");
        var results = movieService.searchByTitle(query);
        if (results.isEmpty()) System.out.println("Aucun film correspondant.");
        else results.forEach(this::printMovie);
    }

    private void updateMovie() {
        long id = readLong("Identifiant du film à modifier : ");
        movieService.findById(id);
        movieService.update(readMovie(id));
        System.out.println("Film modifié.");
    }

    private void deleteMovie() {
        long id = readLong("Identifiant du film à supprimer : ");
        Movie movie = movieService.findById(id);
        if (!confirm("Supprimer « " + movie.getTitle() + " » ? (o/N) : ")) {
            System.out.println("Suppression annulée.");
            return;
        }
        movieService.delete(id);
        System.out.println("Film supprimé.");
    }

    private void printMovie(Movie movie) {
        System.out.printf("#%d | %s | %s | %d min | %s | %s | sortie %s%n",
                movie.getId(), movie.getTitle(), movie.getDirector(), movie.getDuration(),
                movie.getGenre(), movie.getAgeRating(), movie.getReleaseDate());
    }

    private void manageRooms() {
        System.out.println("\n--- Salles ---");
        System.out.println("1. Ajouter  2. Lister  3. Modifier  4. Supprimer  0. Retour");
        switch (readInt("Votre choix : ")) {
            case 1 -> addRoom();
            case 2 -> listRooms();
            case 3 -> updateRoom();
            case 4 -> deleteRoom();
            case 0 -> { }
            default -> System.out.println("Choix inconnu.");
        }
    }

    private void addRoom() {
        Room room = readRoom(nextRoomId);
        roomService.add(room);
        nextRoomId++;
        System.out.println("Salle ajoutée avec l'identifiant " + room.getId() + ".");
    }

    private Room readRoom(long id) {
        String name = readText("Nom de la salle : ");
        int rows = readPositiveInt("Nombre de rangées : ");
        int seats = readPositiveInt("Sièges par rangée : ");
        while ((long) rows * seats > Integer.MAX_VALUE) {
            System.out.println("La capacité calculée dépasse la limite autorisée.");
            rows = readPositiveInt("Nombre de rangées : ");
            seats = readPositiveInt("Sièges par rangée : ");
        }
        return new Room(id, name, rows, seats);
    }

    private void listRooms() {
        if (roomService.findAll().isEmpty()) {
            System.out.println("Aucune salle enregistrée.");
            return;
        }
        roomService.findAll().forEach(room -> System.out.printf("#%d | %s | %d rangées × %d sièges | capacité %d%n",
                room.getId(), room.getName(), room.getNumberOfRows(), room.getSeatsPerRow(), room.getCapacity()));
    }

    private void updateRoom() {
        long id = readLong("Identifiant de la salle à modifier : ");
        roomService.findById(id);
        roomService.update(readRoom(id));
        System.out.println("Salle modifiée.");
    }

    private void deleteRoom() {
        long id = readLong("Identifiant de la salle à supprimer : ");
        Room room = roomService.findById(id);
        if (!confirm("Supprimer « " + room.getName() + " » ? (o/N) : ")) {
            System.out.println("Suppression annulée.");
            return;
        }
        roomService.delete(id);
        System.out.println("Salle supprimée.");
    }

    private void manageSessions() {
        System.out.println("\n--- Séances ---");
        System.out.println("1. Programmer  2. Lister  0. Retour");
        switch (readInt("Votre choix : ")) {
            case 1 -> scheduleSession();
            case 2 -> listSessions();
            case 0 -> { }
            default -> System.out.println("Choix inconnu.");
        }
    }

    private void scheduleSession() {
        long movieId = readLong("Identifiant du film : ");
        Movie movie = movieService.findById(movieId);
        long roomId = readLong("Identifiant de la salle : ");
        Room room = roomService.findById(roomId);
        String format = readFormat();
        LocalDateTime dateTime = readDateTime("Date et heure (AAAA-MM-JJTHH:MM) : ");
        Session session = sessionService.schedule(format, movie, room, dateTime);
        System.out.printf("Séance #%d programmée. Fin d'occupation : %s%n",
                session.getId(), session.getEndDateTime());
    }

    private void listSessions() {
        var sessions = sessionService.findAll();
        if (sessions.isEmpty()) {
            System.out.println("Aucune séance programmée.");
            return;
        }
        sessions.forEach(session -> System.out.printf("#%d | %s | %s (%s) | %s | fin d'occupation %s%n",
                session.getId(), session.getDateTime(), session.getMovie().getTitle(), session.getFormat(),
                session.getRoom().getName(), session.getEndDateTime()));
    }

    private String readText(String prompt) {
        while (true) {
            System.out.print(prompt);
            if (!scanner.hasNextLine()) throw new NoSuchElementException("Fin de la saisie.");
            String value = scanner.nextLine().trim();
            if (!value.isEmpty()) return value;
            System.out.println("Cette valeur est obligatoire.");
        }
    }

    private int readInt(String prompt) {
        while (true) {
            try { return Integer.parseInt(readText(prompt)); }
            catch (NumberFormatException exception) { System.out.println("Saisissez un nombre entier valide."); }
        }
    }

    private int readPositiveInt(String prompt) {
        while (true) {
            int value = readInt(prompt);
            if (value > 0) return value;
            System.out.println("La valeur doit être supérieure à zéro.");
        }
    }

    private long readLong(String prompt) {
        while (true) {
            try { return Long.parseLong(readText(prompt)); }
            catch (NumberFormatException exception) { System.out.println("Saisissez un identifiant numérique valide."); }
        }
    }

    private LocalDate readDate(String prompt) {
        while (true) {
            try { return LocalDate.parse(readText(prompt)); }
            catch (DateTimeParseException exception) {
                System.out.println("Date invalide. Utilisez le format AAAA-MM-JJ, par exemple 2026-11-22.");
            }
        }
    }

    private LocalDateTime readDateTime(String prompt) {
        while (true) {
            try { return LocalDateTime.parse(readText(prompt)); }
            catch (DateTimeParseException exception) {
                System.out.println("Date/heure invalide. Exemple : 2026-11-22T18:30.");
            }
        }
    }

    private String readFormat() {
        while (true) {
            String format = readText("Format (VF, VO ou 3D) : ");
            if (format.equalsIgnoreCase("VF") || format.equalsIgnoreCase("VO")
                    || format.equalsIgnoreCase("3D")) return format.toUpperCase();
            System.out.println("Format invalide. Choisissez VF, VO ou 3D.");
        }
    }

    private boolean confirm(String prompt) {
        while (true) {
            String answer = readText(prompt);
            if (answer.equalsIgnoreCase("o") || answer.equalsIgnoreCase("oui")) return true;
            if (answer.equalsIgnoreCase("n") || answer.equalsIgnoreCase("non")) return false;
            System.out.println("Répondez par o/oui ou n/non.");
        }
    }
}
