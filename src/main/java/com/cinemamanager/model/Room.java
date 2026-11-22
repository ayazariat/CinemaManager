package com.cinemamanager.model;

import java.util.Objects;

/** Représente une salle; sa capacité découle de sa disposition. */
public class Room {
    private Long id;
    private String name;
    private int numberOfRows;
    private int seatsPerRow;

    public Room(Long id, String name, int numberOfRows, int seatsPerRow) {
        setId(id);
        setName(name);
        setNumberOfRows(numberOfRows);
        setSeatsPerRow(seatsPerRow);
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = Objects.requireNonNull(id, "L'identifiant de la salle est obligatoire."); }
    public String getName() { return name; }
    public void setName(String name) {
        if (name == null || name.isBlank()) throw new IllegalArgumentException("Le nom de la salle est obligatoire.");
        this.name = name.trim();
    }
    public int getCapacity() { return Math.multiplyExact(numberOfRows, seatsPerRow); }
    public int getNumberOfRows() { return numberOfRows; }
    public void setNumberOfRows(int numberOfRows) {
        if (numberOfRows <= 0) throw new IllegalArgumentException("Le nombre de rangées doit être positif.");
        if (seatsPerRow > 0 && (long) numberOfRows * seatsPerRow > Integer.MAX_VALUE) {
            throw new IllegalArgumentException("La capacité calculée dépasse la limite autorisée.");
        }
        this.numberOfRows = numberOfRows;
    }
    public int getSeatsPerRow() { return seatsPerRow; }
    public void setSeatsPerRow(int seatsPerRow) {
        if (seatsPerRow <= 0) throw new IllegalArgumentException("Le nombre de sièges par rangée doit être positif.");
        if (numberOfRows > 0 && (long) numberOfRows * seatsPerRow > Integer.MAX_VALUE) {
            throw new IllegalArgumentException("La capacité calculée dépasse la limite autorisée.");
        }
        this.seatsPerRow = seatsPerRow;
    }
}
