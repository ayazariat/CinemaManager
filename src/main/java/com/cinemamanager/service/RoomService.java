package com.cinemamanager.service;

import com.cinemamanager.exception.EntityNotFoundException;
import com.cinemamanager.model.Room;
import com.cinemamanager.repository.RoomRepository;

import java.util.List;

/** Logique métier de gestion des salles. */
public class RoomService {
    private final RoomRepository rooms;

    public RoomService(RoomRepository rooms) {
        if (rooms == null) throw new IllegalArgumentException("Le repository des salles est obligatoire.");
        this.rooms = rooms;
    }

    public synchronized Room add(Room room) {
        if (room == null) throw new IllegalArgumentException("La salle est obligatoire.");
        if (rooms.existsById(room.getId())) throw new IllegalArgumentException("Une salle utilise déjà cet identifiant.");
        return rooms.save(room);
    }

    /** Creates a room and assigns the next available in-memory identifier. */
    public synchronized Room create(String name, int numberOfRows, int seatsPerRow) {
        long nextId = rooms.findAll().stream().mapToLong(Room::getId).max().orElse(0L) + 1;
        return add(new Room(nextId, name, numberOfRows, seatsPerRow));
    }

    public List<Room> findAll() { return rooms.findAll(); }

    public Room findById(Long id) {
        return rooms.findById(id).orElseThrow(() -> new EntityNotFoundException("Salle introuvable : " + id));
    }

    public Room update(Room room) {
        if (room == null) throw new IllegalArgumentException("La salle est obligatoire.");
        findById(room.getId());
        return rooms.save(room);
    }

    public void delete(Long id) {
        findById(id);
        rooms.deleteById(id);
    }
}
