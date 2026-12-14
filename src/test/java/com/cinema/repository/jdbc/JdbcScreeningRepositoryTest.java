package com.cinema.repository.jdbc;

import org.junit.jupiter.api.Test;
import com.cinema.exception.ValidationException;
import com.cinema.model.FeatureFilm;
import com.cinema.model.Film;
import com.cinema.model.Hall;
import com.cinema.model.Screening;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertThrows;

class JdbcScreeningRepositoryTest extends JdbcTestSupport {

    private final JdbcHallRepository halls = new JdbcHallRepository(dataSource);
    private final JdbcFilmRepository films = new JdbcFilmRepository(dataSource);
    private final JdbcScreeningRepository repository = new JdbcScreeningRepository(dataSource, halls, films);

    @Test
    void saveThrowsValidationWhenTicketPriceOverflowsTheColumn() {
        Hall hall = halls.save(new Hall("Main Hall"));
        Film film = films.save(new FeatureFilm("Dune", 155, "Sci-Fi", 16));
        Screening screening = new Screening(LocalDateTime.now().plusDays(1),
                new BigDecimal("99999999999"), hall, film);

        assertThrows(ValidationException.class, () -> repository.save(screening));
    }
}
