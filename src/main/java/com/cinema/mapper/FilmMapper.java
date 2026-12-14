package com.cinema.mapper;

import com.cinema.dto.FilmDto;
import com.cinema.model.DocumentaryFilm;
import com.cinema.model.FeatureFilm;
import com.cinema.model.Film;
import com.cinema.model.FilmType;
import com.cinema.model.ShortFilm;

public final class FilmMapper {
    private FilmMapper() {
    }

    public static FilmDto toDto(Film film) {
        if (film instanceof FeatureFilm f) {
            return new FilmDto(f.getId(), FilmType.FEATURE, f.getTitle(), f.getDurationMinutes(),
                    f.getGenre(), f.getAgeRating(), null, null, null);
        }
        if (film instanceof DocumentaryFilm d) {
            return new FilmDto(d.getId(), FilmType.DOCUMENTARY, d.getTitle(), d.getDurationMinutes(),
                    null, null, d.getTopic(), d.getReleaseYear(), null);
        }
        if (film instanceof ShortFilm s) {
            return new FilmDto(s.getId(), FilmType.SHORT, s.getTitle(), s.getDurationMinutes(),
                    null, null, null, null, s.getRating());
        }
        throw new IllegalArgumentException("Unsupported film type: " + film.getClass().getName());
    }

    public static Film toEntity(FilmDto dto) {
        Film film = switch (dto.type()) {
            case FEATURE -> new FeatureFilm(dto.title(), dto.durationMinutes(), dto.genre(), dto.ageRating());
            case DOCUMENTARY -> new DocumentaryFilm(dto.title(), dto.durationMinutes(), dto.topic(), dto.releaseYear());
            case SHORT -> new ShortFilm(dto.title(), dto.durationMinutes(), dto.rating());
        };
        film.setId(dto.id());
        return film;
    }
}
