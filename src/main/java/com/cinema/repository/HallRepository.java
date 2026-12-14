package com.cinema.repository;

import com.cinema.model.Hall;

import java.util.List;
import java.util.Optional;

public interface HallRepository {
    Hall save(Hall hall);
    Optional<Hall> findById(long id);
    List<Hall> findAll();
    void deleteById(long id);
}
