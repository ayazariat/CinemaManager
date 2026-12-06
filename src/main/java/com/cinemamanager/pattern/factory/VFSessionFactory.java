package com.cinemamanager.pattern.factory;
import com.cinemamanager.model.*;
import org.springframework.stereotype.Component;
import java.time.LocalDateTime;
/** ConcreteCreator pour les séances VF. */
@Component public class VFSessionFactory extends SessionFactory {
    public FormatSeance getFormat() { return FormatSeance.VF; }
    protected Session buildSeance(Movie movie, Room room, LocalDateTime dateTime) { return new Session(null, movie, room, dateTime, getFormat()); }
}
