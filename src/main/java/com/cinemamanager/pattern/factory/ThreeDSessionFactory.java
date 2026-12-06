package com.cinemamanager.pattern.factory;
import com.cinemamanager.model.*;
import org.springframework.stereotype.Component;
import java.time.LocalDateTime;
/** ConcreteCreator pour les séances 3D. */
@Component public class ThreeDSessionFactory extends SessionFactory {
    public FormatSeance getFormat() { return FormatSeance.FORMAT_3D; }
    protected Session buildSeance(Movie movie, Room room, LocalDateTime dateTime) { return new Session(null, movie, room, dateTime, getFormat()); }
}
