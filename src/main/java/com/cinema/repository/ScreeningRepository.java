package com.cinema.repository;

import com.cinema.model.FilmType;
import com.cinema.model.Screening;

import java.util.List;
import java.util.Optional;

public interface ScreeningRepository {
    Screening save(Screening screening);
    Optional<Screening> findById(long id);
    List<Screening> findAll();
    List<Screening> findByHallId(long hallId);
    List<Screening> findByFilmType(FilmType type);
    void deleteById(long id);
}
