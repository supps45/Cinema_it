package com.cinema.mapper;

import org.junit.jupiter.api.Test;
import com.cinema.dto.FilmDto;
import com.cinema.model.FeatureFilm;
import com.cinema.model.Film;
import com.cinema.model.FilmType;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;

class FilmMapperTest {

    @Test
    void roundTripsFeatureFilm() {
        FeatureFilm original = new FeatureFilm("Dune", 155, "Sci-Fi", 16);
        original.setId(1L);

        FilmDto dto = FilmMapper.toDto(original);
        assertEquals(FilmType.FEATURE, dto.type());
        assertEquals("Sci-Fi", dto.genre());
        assertEquals(16, dto.ageRating());
        assertNull(dto.topic());
        assertNull(dto.rating());

        Film rebuilt = FilmMapper.toEntity(dto);
        assertInstanceOf(FeatureFilm.class, rebuilt);
        assertEquals(1L, rebuilt.getId());
        assertEquals("Sci-Fi", ((FeatureFilm) rebuilt).getGenre());
    }
}
