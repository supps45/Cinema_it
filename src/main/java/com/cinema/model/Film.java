package com.cinema.model;

public abstract sealed class Film
        permits FeatureFilm, DocumentaryFilm, ShortFilm {

    private Long id;
    private final String title;
    private final int durationMinutes;

    protected Film(String title, int durationMinutes) {
        this.title = title;
        this.durationMinutes = durationMinutes;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getTitle() { return title; }
    public int getDurationMinutes() { return durationMinutes; }
    public abstract FilmType getType();
}
