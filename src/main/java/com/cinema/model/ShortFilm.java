package com.cinema.model;

import java.math.BigDecimal;

public final class ShortFilm extends Film {
    private final BigDecimal rating;

    public ShortFilm(String title, int durationMinutes, BigDecimal rating) {
        super(title, durationMinutes);
        this.rating = rating;
    }

    public BigDecimal getRating() { return rating; }

    @Override
    public FilmType getType() { return FilmType.SHORT; }
}
