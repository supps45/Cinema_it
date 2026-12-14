package com.cinema.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import com.cinema.dto.FilmDto;
import com.cinema.exception.EntityNotFoundException;
import com.cinema.exception.ValidationException;
import com.cinema.model.DocumentaryFilm;
import com.cinema.model.FeatureFilm;
import com.cinema.model.Film;
import com.cinema.model.FilmType;
import com.cinema.repository.FilmRepository;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FilmServiceTest {

    @Mock
    private FilmRepository repository;

    @Test
    void createFeatureWithoutGenreFailsValidation() {
        FilmService service = new FilmService(repository);
        FilmDto invalid = new FilmDto(null, FilmType.FEATURE, "Dune", 155,
                null, 16, null, null, null);

        assertThrows(ValidationException.class, () -> service.create(invalid));
    }

    @Test
    void createFeatureWithRequiredFieldsSucceeds() {
        when(repository.save(any(Film.class))).thenAnswer(invocation -> {
            Film film = invocation.getArgument(0);
            film.setId(1L);
            return film;
        });

        FilmService service = new FilmService(repository);
        FilmDto valid = new FilmDto(null, FilmType.FEATURE, "Dune", 155,
                "Sci-Fi", 16, null, null, null);

        FilmDto created = service.create(valid);

        assertEquals(1L, created.id());
        assertEquals("Sci-Fi", created.genre());
    }

    @Test
    void updateFailsWhenFilmDoesNotExist() {
        when(repository.findById(1L)).thenReturn(Optional.empty());

        FilmService service = new FilmService(repository);
        FilmDto input = new FilmDto(null, FilmType.FEATURE, "Dune", 155,
                "Sci-Fi", 16, null, null, null);

        assertThrows(EntityNotFoundException.class, () -> service.update(1L, input));
    }

    @Test
    void updateRejectsTypeChange() {
        Film existing = new FeatureFilm("Dune", 155, "Sci-Fi", 16);
        existing.setId(1L);
        when(repository.findById(1L)).thenReturn(Optional.of(existing));

        FilmService service = new FilmService(repository);
        FilmDto input = new FilmDto(null, FilmType.DOCUMENTARY, "Dune", 155,
                null, null, "Ocean", 2024, null);

        assertThrows(ValidationException.class, () -> service.update(1L, input));
    }

    @Test
    void updateRejectsInvalidSubtypeFields() {
        Film existing = new DocumentaryFilm("Deep Sea", 90, "Ocean", 2024);
        existing.setId(1L);
        when(repository.findById(1L)).thenReturn(Optional.of(existing));

        FilmService service = new FilmService(repository);
        FilmDto input = new FilmDto(null, FilmType.DOCUMENTARY, "Deep Sea", 90,
                null, null, null, null, null);

        assertThrows(ValidationException.class, () -> service.update(1L, input));
    }

    @Test
    void updateSavesAndReturnsDto() {
        Film existing = new FeatureFilm("Dune", 155, "Sci-Fi", 16);
        existing.setId(1L);
        when(repository.findById(1L)).thenReturn(Optional.of(existing));
        when(repository.save(any(Film.class))).thenAnswer(invocation -> invocation.getArgument(0));

        FilmService service = new FilmService(repository);
        FilmDto input = new FilmDto(1L, FilmType.FEATURE, "Dune: Part Two", 166,
                "Sci-Fi", 16, null, null, null);

        FilmDto updated = service.update(1L, input);

        assertEquals(1L, updated.id());
        assertEquals("Dune: Part Two", updated.title());
        assertEquals("Sci-Fi", updated.genre());
        assertEquals(16, updated.ageRating());
    }
}
