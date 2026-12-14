package com.cinema.repository;

import com.cinema.model.Film;
import com.cinema.model.FilmType;

import java.util.List;
import java.util.Optional;

public interface FilmRepository {
    Film save(Film film);
    Optional<Film> findById(long id);
    List<Film> findAll();
    List<Film> findByType(FilmType type);
    void deleteById(long id);
}
