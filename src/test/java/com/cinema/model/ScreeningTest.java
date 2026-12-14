package com.cinema.model;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ScreeningTest {

    @Test
    void exposesHallAndConcreteFilmType() {
        Hall hall = new Hall("Main Hall");
        FeatureFilm film = new FeatureFilm("Dune", 155, "Sci-Fi", 16);
        Screening screening = new Screening(
                LocalDateTime.of(2026, 12, 20, 19, 0),
                new BigDecimal("12.50"),
                hall,
                film);

        assertEquals(LocalDateTime.of(2026, 12, 20, 19, 0), screening.getStartsAt());
        assertEquals(hall, screening.getHall());
        assertEquals(FilmType.FEATURE, screening.getFilm().getType());
        assertEquals("Sci-Fi", ((FeatureFilm) screening.getFilm()).getGenre());
    }
}
