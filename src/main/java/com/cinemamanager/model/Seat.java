package com.cinemamanager.model;

import jakarta.persistence.*;

/** Siège appartenant à une salle. Sa disponibilité varie selon la séance. */
@Entity
@Table(name = "seats")
public class Seat {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(name = "row_label", nullable = false, length = 8) private String row;
    @Column(name = "seat_number", nullable = false) private int number;
    @Column(nullable = false) private boolean vip;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "room_id", nullable = false) private Room room;
    protected Seat() { }
    public Seat(Long id, String row, int number, boolean vip, Room room) {
        this.id = id;
        if (row == null || row.isBlank() || number < 1) throw new IllegalArgumentException("La rangée et un numéro positif sont obligatoires.");
        this.row = row; this.number = number; this.vip = vip; this.room = room;
    }
    public Long getId() { return id; }
    public String getRow() { return row; }
    public int getNumber() { return number; }
    public boolean isVip() { return vip; }
    public Room getRoom() { return room; }
}
