package com.cinema.model;

public final class DocumentaryFilm extends Film {
    private final String topic;
    private final int releaseYear;

    public DocumentaryFilm(String title, int durationMinutes, String topic, int releaseYear) {
        super(title, durationMinutes);
        this.topic = topic;
        this.releaseYear = releaseYear;
    }

    public String getTopic() { return topic; }
    public int getReleaseYear() { return releaseYear; }

    @Override
    public FilmType getType() { return FilmType.DOCUMENTARY; }
}
