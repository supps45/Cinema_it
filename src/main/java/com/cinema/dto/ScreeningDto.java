package com.cinema.dto;

import com.cinema.model.FilmType;

import java.math.BigDecimal;
import java.time.LocalDateTime;

// On create/update, only startsAt/ticketPrice/hallId/filmId are read;
// the remaining fields are denormalized data filled in on responses.
public record ScreeningDto(
        Long id,
        LocalDateTime startsAt,
        BigDecimal ticketPrice,
        Long hallId,
        String hallName,
        Long filmId,
        FilmType filmType,
        String filmTitle,
        Integer durationMinutes,
        String genre,
        Integer ageRating,
        String topic,
        Integer releaseYear,
        BigDecimal rating
) {
}
