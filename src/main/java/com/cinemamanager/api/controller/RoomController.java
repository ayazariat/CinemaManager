package com.cinemamanager.api.controller;

import com.cinemamanager.api.dto.RoomRequest;
import com.cinemamanager.api.dto.RoomResponse;
import com.cinemamanager.model.Room;
import com.cinemamanager.service.RoomService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.security.access.prepost.PreAuthorize;

import java.util.List;

@RestController
@RequestMapping("/api/rooms")
public class RoomController {
    private final RoomService rooms;

    public RoomController(RoomService rooms) { this.rooms = rooms; }

    @GetMapping
    public List<RoomResponse> getRooms() { return rooms.findAll().stream().map(this::response).toList(); }

    @GetMapping("/{id}")
    public RoomResponse getRoom(@PathVariable("id") Long id) { return response(rooms.findById(id)); }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    public RoomResponse createRoom(@Valid @RequestBody RoomRequest request) {
        return response(rooms.create(request.name(), request.numberOfRows().intValueExact(), request.seatsPerRow().intValueExact()));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public RoomResponse updateRoom(@PathVariable("id") Long id, @Valid @RequestBody RoomRequest request) {
        rooms.findById(id);
        return response(rooms.update(new Room(id, request.name(), request.numberOfRows().intValueExact(), request.seatsPerRow().intValueExact())));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteRoom(@PathVariable("id") Long id) { rooms.delete(id); }

    private RoomResponse response(Room room) {
        return new RoomResponse(room.getId(), room.getName(), room.getNumberOfRows(),
                room.getSeatsPerRow(), room.getCapacity());
    }
}
