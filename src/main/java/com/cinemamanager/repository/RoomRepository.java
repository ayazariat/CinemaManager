package com.cinemamanager.repository;

import com.cinemamanager.model.Room;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Stockage en mémoire des salles, indexé par identifiant. */
public class RoomRepository {
    private final Map<Long, Room> rooms = new LinkedHashMap<>();

    public Room save(Room room) {
        if (room == null) throw new IllegalArgumentException("La salle est obligatoire.");
        rooms.put(room.getId(), room);
        return room;
    }

    public Optional<Room> findById(Long id) {
        return Optional.ofNullable(rooms.get(id));
    }

    public List<Room> findAll() {
        return List.copyOf(new ArrayList<>(rooms.values()));
    }

    public boolean deleteById(Long id) {
        return rooms.remove(id) != null;
    }

    public boolean existsById(Long id) {
        return rooms.containsKey(id);
    }
}
