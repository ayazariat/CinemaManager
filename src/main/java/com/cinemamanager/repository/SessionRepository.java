package com.cinemamanager.repository;

import com.cinemamanager.model.Session;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Stockage en mémoire des séances, indexé par identifiant. */
public class SessionRepository {
    private final Map<Long, Session> sessions = new LinkedHashMap<>();

    public Session save(Session session) {
        if (session == null) throw new IllegalArgumentException("La séance est obligatoire.");
        sessions.put(session.getId(), session);
        return session;
    }

    public Optional<Session> findById(Long id) {
        return Optional.ofNullable(sessions.get(id));
    }

    public List<Session> findAll() {
        return List.copyOf(new ArrayList<>(sessions.values()));
    }

    public boolean deleteById(Long id) {
        return sessions.remove(id) != null;
    }

    public boolean existsById(Long id) {
        return sessions.containsKey(id);
    }
}
