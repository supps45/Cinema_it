package com.cinema.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public final class Screening {
    private Long id;
    private LocalDateTime startsAt;
    private BigDecimal ticketPrice;
    private Hall hall;
    private Film film;

    public Screening(LocalDateTime startsAt, BigDecimal ticketPrice, Hall hall, Film film) {
        this.startsAt = startsAt;
        this.ticketPrice = ticketPrice;
        this.hall = hall;
        this.film = film;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public LocalDateTime getStartsAt() { return startsAt; }
    public void setStartsAt(LocalDateTime startsAt) { this.startsAt = startsAt; }
    public BigDecimal getTicketPrice() { return ticketPrice; }
    public void setTicketPrice(BigDecimal ticketPrice) { this.ticketPrice = ticketPrice; }
    public Hall getHall() { return hall; }
    public void setHall(Hall hall) { this.hall = hall; }
    public Film getFilm() { return film; }
    public void setFilm(Film film) { this.film = film; }
}
