package com.cinemamanager.service;

import com.cinemamanager.exception.EntityNotFoundException;
import com.cinemamanager.model.Room;
import com.cinemamanager.repository.RoomRepository;
import com.cinemamanager.repository.SessionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Service
@Transactional
public class RoomService {
    private final RoomRepository rooms;
    private final SessionRepository sessions;
    public RoomService(RoomRepository rooms, SessionRepository sessions) {
        this.rooms = rooms; this.sessions = sessions;
    }
    public Room add(Room room) {
        if (room == null) throw new IllegalArgumentException("La salle est obligatoire.");
        if (room.getId() != null && rooms.existsById(room.getId())) throw new IllegalArgumentException("Une salle utilise déjà cet identifiant.");
        ensureNameAvailable(room.getName(), null);
        return rooms.save(room);
    }
    public Room create(String name, int numberOfRows, int seatsPerRow) {
        return add(new Room(null, name, numberOfRows, seatsPerRow));
    }
    @Transactional(readOnly = true)
    public List<Room> findAll() { return rooms.findAll(); }
    @Transactional(readOnly = true)
    public Room findById(Long id) { return rooms.findById(id).orElseThrow(() -> new EntityNotFoundException("Salle introuvable : " + id)); }
    public Room update(Room room) {
        if (room == null) throw new IllegalArgumentException("La salle est obligatoire.");
        Room stored = findById(room.getId());
        ensureNameAvailable(room.getName(), room.getId());
        stored.setName(room.getName());
        stored.setDimensions(room.getNumberOfRows(), room.getSeatsPerRow());
        return rooms.save(stored);
    }
    private void ensureNameAvailable(String name, Long exceptId) {
        boolean duplicate = exceptId == null ? rooms.existsByNameIgnoreCase(name)
                : rooms.existsByNameIgnoreCaseAndIdNot(name, exceptId);
        if (duplicate) throw new IllegalArgumentException(name + " est déjà utilisée.");
    }
    public void delete(Long id) {
        Room room = findById(id);
        if (sessions.existsByRoom_Id(id)) throw new IllegalArgumentException("Impossible de supprimer cette salle : elle est associée à une ou plusieurs séances.");
        rooms.delete(room);
    }
}
