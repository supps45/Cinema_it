package com.cinema.repository.jdbc;

import org.junit.jupiter.api.Test;
import com.cinema.exception.ConflictException;
import com.cinema.exception.ValidationException;
import com.cinema.model.DocumentaryFilm;
import com.cinema.model.FeatureFilm;
import com.cinema.model.Film;
import com.cinema.model.FilmType;
import com.cinema.model.Hall;
import com.cinema.model.Screening;
import com.cinema.model.ShortFilm;
import com.cinema.repository.FilmRepository;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JdbcFilmRepositoryTest extends JdbcTestSupport {

    private final FilmRepository repository = new JdbcFilmRepository(dataSource);

    @Test
    void savesAndReloadsFeatureFilmWithItsOwnFields() {
        Film saved = repository.save(new FeatureFilm("Dune", 155, "Sci-Fi", 16));

        Optional<Film> found = repository.findById(saved.getId());

        assertTrue(found.isPresent());
        assertInstanceOf(FeatureFilm.class, found.get());
        assertEquals("Sci-Fi", ((FeatureFilm) found.get()).getGenre());
        assertEquals(16, ((FeatureFilm) found.get()).getAgeRating());
    }

    @Test
    void savesAndReloadsDocumentaryAndShortFilms() {
        Film documentary = repository.save(new DocumentaryFilm("Deep Sea", 90, "Ocean", 2024));
        Film shortFilm = repository.save(new ShortFilm("Last Light", 15, new BigDecimal("7.50")));

        assertEquals(2024, ((DocumentaryFilm) repository.findById(documentary.getId()).get()).getReleaseYear());
        assertEquals(0, new BigDecimal("7.50").compareTo(
                ((ShortFilm) repository.findById(shortFilm.getId()).get()).getRating()));
    }

    @Test
    void findByTypeReturnsOnlyMatchingSubtype() {
        repository.save(new FeatureFilm("Dune", 155, "Sci-Fi", 16));
        repository.save(new DocumentaryFilm("Deep Sea", 90, "Ocean", 2024));

        List<Film> features = repository.findByType(FilmType.FEATURE);

        assertEquals(1, features.size());
        assertInstanceOf(FeatureFilm.class, features.get(0));
    }

    @Test
    void deleteByIdCascadesToTheSubtypeTable() {
        Film saved = repository.save(new FeatureFilm("Dune", 155, "Sci-Fi", 16));
        repository.deleteById(saved.getId());
        assertTrue(repository.findById(saved.getId()).isEmpty());
    }

    @Test
    void deleteByIdThrowsConflictWhenScreeningsReferenceTheFilm() {
        JdbcHallRepository halls = new JdbcHallRepository(dataSource);
        Hall hall = halls.save(new Hall("Main Hall"));
        Film film = repository.save(new FeatureFilm("Dune", 155, "Sci-Fi", 16));
        new JdbcScreeningRepository(dataSource, halls, repository)
                .save(new Screening(LocalDateTime.now().plusDays(1), new BigDecimal("12.50"), hall, film));

        assertThrows(ConflictException.class, () -> repository.deleteById(film.getId()));
    }

    @Test
    void saveThrowsValidationWhenTitleIsTooLong() {
        assertThrows(ValidationException.class,
                () -> repository.save(new FeatureFilm("x".repeat(300), 155, "Sci-Fi", 16)));
    }

    @Test
    void saveThrowsValidationWhenRatingOverflowsTheColumn() {
        assertThrows(ValidationException.class,
                () -> repository.save(new ShortFilm("Last Light", 15, new BigDecimal("12345.67"))));
    }
}
