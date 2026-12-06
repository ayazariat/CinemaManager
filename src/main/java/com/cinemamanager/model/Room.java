package com.cinemamanager.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "rooms")
public class Room {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(nullable = false, unique = true, length = 80) private String name;
    @Column(nullable = false) private int numberOfRows;
    @Column(nullable = false) private int seatsPerRow;
    @OneToMany(mappedBy = "room", cascade = jakarta.persistence.CascadeType.ALL, orphanRemoval = true)
    private List<Seat> seats = new ArrayList<>();
    @OneToMany(mappedBy = "room") private List<Session> sessions = new ArrayList<>();

    protected Room() { }
    public Room(Long id, String name, int numberOfRows, int seatsPerRow) {
        this.id = id; setName(name); setDimensions(numberOfRows, seatsPerRow);
    }
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) {
        if (name == null || name.isBlank()) throw new IllegalArgumentException("Le nom de la salle est obligatoire.");
        String normalized = name.trim();
        if (normalized.length() > 80) throw new IllegalArgumentException("Le nom de la salle ne peut pas dépasser 80 caractères.");
        this.name = normalized;
    }
    public int getCapacity() { return seats.size(); }
    public List<Seat> getSeats() { return seats; }
    public int getNumberOfRows() { return numberOfRows; }
    public int getSeatsPerRow() { return seatsPerRow; }
    public List<Session> getSessions() { return sessions; }
    public void setDimensions(int numberOfRows, int seatsPerRow) {
        if (numberOfRows <= 0) throw new IllegalArgumentException("Le nombre de rangées doit être un entier strictement positif.");
        if (seatsPerRow <= 0) throw new IllegalArgumentException("Le nombre de sièges par rangée doit être un entier strictement positif.");
        try { Math.multiplyExact(numberOfRows, seatsPerRow); }
        catch (ArithmeticException exception) { throw new IllegalArgumentException("La capacité totale dépasse la limite autorisée."); }
        this.numberOfRows = numberOfRows; this.seatsPerRow = seatsPerRow;
        seats.clear();
        for (int row = 1; row <= numberOfRows; row++) for (int number = 1; number <= seatsPerRow; number++)
            seats.add(new Seat(null, String.valueOf((char) ('A' + (row - 1) % 26)), number, row == numberOfRows, this));
    }
    public void setNumberOfRows(int numberOfRows) { setDimensions(numberOfRows, seatsPerRow); }
    public void setSeatsPerRow(int seatsPerRow) { setDimensions(numberOfRows, seatsPerRow); }
}
