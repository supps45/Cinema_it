package com.cinema.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import com.cinema.dto.ScreeningDto;
import com.cinema.exception.EntityNotFoundException;
import com.cinema.exception.ValidationException;
import com.cinema.model.FeatureFilm;
import com.cinema.model.FilmType;
import com.cinema.model.Hall;
import com.cinema.model.Screening;
import com.cinema.repository.FilmRepository;
import com.cinema.repository.HallRepository;
import com.cinema.repository.ScreeningRepository;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ScreeningServiceTest {

    @Mock private ScreeningRepository screeningRepository;
    @Mock private HallRepository hallRepository;
    @Mock private FilmRepository filmRepository;

    private ScreeningService service() {
        return new ScreeningService(screeningRepository, hallRepository, filmRepository);
    }

    private ScreeningDto input(LocalDateTime startsAt, BigDecimal ticketPrice) {
        return new ScreeningDto(null, startsAt, ticketPrice,
                1L, null, 2L, null, null, null, null, null, null, null, null);
    }

    @Test
    void createFailsWhenHallDoesNotExist() {
        when(hallRepository.findById(1L)).thenReturn(Optional.empty());

        ScreeningDto input = input(LocalDateTime.now().plusDays(1), new BigDecimal("12.50"));

        assertThrows(EntityNotFoundException.class, () -> service().create(input));
    }

    @Test
    void createFailsWhenStartsAtIsInThePast() {
        ScreeningDto input = input(LocalDateTime.now().minusDays(1), new BigDecimal("12.50"));

        assertThrows(ValidationException.class, () -> service().create(input));
    }

    @Test
    void createFailsWhenTicketPriceIsNegative() {
        ScreeningDto input = input(LocalDateTime.now().plusDays(1), new BigDecimal("-1.00"));

        assertThrows(ValidationException.class, () -> service().create(input));
    }

    @Test
    void createSavesScreeningWhenReferencesAreValid() {
        Hall hall = new Hall("Main Hall");
        hall.setId(1L);
        FeatureFilm film = new FeatureFilm("Dune", 155, "Sci-Fi", 16);
        film.setId(2L);

        when(hallRepository.findById(1L)).thenReturn(Optional.of(hall));
        when(filmRepository.findById(2L)).thenReturn(Optional.of(film));
        when(screeningRepository.save(any(Screening.class))).thenAnswer(invocation -> {
            Screening screening = invocation.getArgument(0);
            screening.setId(10L);
            return screening;
        });

        LocalDateTime startsAt = LocalDateTime.now().plusDays(1).withNano(0);
        ScreeningDto created = service().create(input(startsAt, new BigDecimal("12.50")));

        assertEquals(10L, created.id());
        assertEquals("Main Hall", created.hallName());
        assertEquals(FilmType.FEATURE, created.filmType());
    }
}
