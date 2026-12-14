package com.cinema.mapper;

import com.cinema.dto.FilmDto;
import com.cinema.dto.ScreeningDto;
import com.cinema.model.Screening;

public final class ScreeningMapper {
    private ScreeningMapper() {
    }

    public static ScreeningDto toDto(Screening screening) {
        FilmDto filmDto = FilmMapper.toDto(screening.getFilm());
        return new ScreeningDto(
                screening.getId(),
                screening.getStartsAt(),
                screening.getTicketPrice(),
                screening.getHall().getId(),
                screening.getHall().getName(),
                filmDto.id(),
                filmDto.type(),
                filmDto.title(),
                filmDto.durationMinutes(),
                filmDto.genre(),
                filmDto.ageRating(),
                filmDto.topic(),
                filmDto.releaseYear(),
                filmDto.rating()
        );
    }
}
