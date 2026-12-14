package com.cinema.model;

public final class FeatureFilm extends Film {
    private final String genre;
    private final int ageRating;

    public FeatureFilm(String title, int durationMinutes, String genre, int ageRating) {
        super(title, durationMinutes);
        this.genre = genre;
        this.ageRating = ageRating;
    }

    public String getGenre() { return genre; }
    public int getAgeRating() { return ageRating; }

    @Override
    public FilmType getType() { return FilmType.FEATURE; }
}
