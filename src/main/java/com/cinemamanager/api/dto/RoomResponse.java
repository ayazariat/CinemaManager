package com.cinemamanager.api.dto;

public record RoomResponse(Long id, String name, int numberOfRows, int seatsPerRow, int capacity) { }
