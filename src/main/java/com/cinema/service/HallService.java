package com.cinema.service;

import com.cinema.dto.HallDto;
import com.cinema.exception.EntityNotFoundException;
import com.cinema.exception.ValidationException;
import com.cinema.mapper.HallMapper;
import com.cinema.model.Hall;
import com.cinema.repository.HallRepository;

import java.util.List;

public final class HallService {
    private final HallRepository repository;

    public HallService(HallRepository repository) {
        this.repository = repository;
    }

    public HallDto create(String name) {
        validateName(name);
        Hall saved = repository.save(new Hall(name));
        return HallMapper.toDto(saved);
    }

    public HallDto update(long id, String name) {
        Hall hall = repository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Hall not found: id=" + id));
        validateName(name);
        hall.setName(name);
        return HallMapper.toDto(repository.save(hall));
    }

    public HallDto getById(long id) {
        Hall hall = repository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Hall not found: id=" + id));
        return HallMapper.toDto(hall);
    }

    public List<HallDto> getAll() {
        return repository.findAll().stream().map(HallMapper::toDto).toList();
    }

    public void delete(long id) {
        repository.findById(id).orElseThrow(() -> new EntityNotFoundException("Hall not found: id=" + id));
        repository.deleteById(id);
    }

    private void validateName(String name) {
        if (name == null || name.isBlank()) {
            throw new ValidationException("Hall name must not be blank");
        }
    }
}
