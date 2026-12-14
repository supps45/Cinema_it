package com.cinema.mapper;

import org.junit.jupiter.api.Test;
import com.cinema.dto.ScreeningDto;
import com.cinema.model.DocumentaryFilm;
import com.cinema.model.FilmType;
import com.cinema.model.Hall;
import com.cinema.model.Screening;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ScreeningMapperTest {

    @Test
    void toDtoDenormalizesHallAndFilm() {
        Hall hall = new Hall("Main Hall");
        hall.setId(1L);
        DocumentaryFilm film = new DocumentaryFilm("Deep Sea", 90, "Ocean", 2024);
        film.setId(2L);
        Screening screening = new Screening(
                LocalDateTime.of(2026, 12, 20, 19, 0),
                new BigDecimal("12.50"),
                hall,
                film);
        screening.setId(3L);

        ScreeningDto dto = ScreeningMapper.toDto(screening);

        assertEquals(3L, dto.id());
        assertEquals("Main Hall", dto.hallName());
        assertEquals(FilmType.DOCUMENTARY, dto.filmType());
        assertEquals("Ocean", dto.topic());
        assertEquals(2024, dto.releaseYear());
    }
}
