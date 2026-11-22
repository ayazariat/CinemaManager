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

    public Room add(Room room) {
        if (room == null) throw new IllegalArgumentException("La salle est obligatoire.");
        if (rooms.existsById(room.getId())) throw new IllegalArgumentException("Une salle utilise déjà cet identifiant.");
        return rooms.save(room);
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
