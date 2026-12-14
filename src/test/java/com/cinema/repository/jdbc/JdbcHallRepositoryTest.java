package com.cinema.repository.jdbc;

import org.junit.jupiter.api.Test;
import com.cinema.exception.ConflictException;
import com.cinema.exception.ValidationException;
import com.cinema.model.FeatureFilm;
import com.cinema.model.Film;
import com.cinema.model.Hall;
import com.cinema.model.Screening;
import com.cinema.repository.HallRepository;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JdbcHallRepositoryTest extends JdbcTestSupport {

    private final HallRepository repository = new JdbcHallRepository(dataSource);

    @Test
    void savingAssignsAnId() {
        Hall saved = repository.save(new Hall("Main Hall"));
        assertNotNull(saved.getId());
    }

    @Test
    void findByIdReturnsSavedHall() {
        Hall saved = repository.save(new Hall("Main Hall"));
        Optional<Hall> found = repository.findById(saved.getId());
        assertTrue(found.isPresent());
        assertEquals("Main Hall", found.get().getName());
    }

    @Test
    void updateChangesTheStoredName() {
        Hall saved = repository.save(new Hall("Main Hall"));
        saved.setName("Grand Hall");
        repository.save(saved);

        Optional<Hall> found = repository.findById(saved.getId());
        assertEquals("Grand Hall", found.get().getName());
    }

    @Test
    void deleteByIdRemovesTheRow() {
        Hall saved = repository.save(new Hall("Main Hall"));
        repository.deleteById(saved.getId());
        assertTrue(repository.findById(saved.getId()).isEmpty());
    }

    @Test
    void deleteByIdThrowsConflictWhenScreeningsReferenceTheHall() {
        JdbcFilmRepository films = new JdbcFilmRepository(dataSource);
        Hall hall = repository.save(new Hall("Main Hall"));
        Film film = films.save(new FeatureFilm("Dune", 155, "Sci-Fi", 16));
        new JdbcScreeningRepository(dataSource, repository, films)
                .save(new Screening(LocalDateTime.now().plusDays(1), new BigDecimal("12.50"), hall, film));

        assertThrows(ConflictException.class, () -> repository.deleteById(hall.getId()));
    }

    @Test
    void saveThrowsValidationWhenNameIsTooLong() {
        assertThrows(ValidationException.class, () -> repository.save(new Hall("x".repeat(300))));
    }

    @Test
    void saveThrowsValidationWhenNameContainsNulCharacter() {
        assertThrows(ValidationException.class, () -> repository.save(new Hall("a\u0000b")));
    }
}
