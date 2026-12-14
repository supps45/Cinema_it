package com.cinema.dto;

import com.cinema.model.FilmType;

import java.math.BigDecimal;

public record FilmDto(
        Long id,
        FilmType type,
        String title,
        Integer durationMinutes,
        String genre,
        Integer ageRating,
        String topic,
        Integer releaseYear,
        BigDecimal rating
) {
}
