package com.cinema.service;

import com.cinema.dto.FilmDto;
import com.cinema.exception.EntityNotFoundException;
import com.cinema.exception.ValidationException;
import com.cinema.mapper.FilmMapper;
import com.cinema.model.Film;
import com.cinema.repository.FilmRepository;

import java.math.BigDecimal;
import java.util.List;

public final class FilmService {
    private final FilmRepository repository;

    public FilmService(FilmRepository repository) {
        this.repository = repository;
    }

    public FilmDto create(FilmDto dto) {
        validate(dto);
        Film saved = repository.save(FilmMapper.toEntity(dto));
        return FilmMapper.toDto(saved);
    }

    public FilmDto update(long id, FilmDto dto) {
        Film existing = repository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Film not found: id=" + id));
        validate(dto);
        if (dto.type() != existing.getType()) {
            throw new ValidationException("Film type cannot be changed");
        }
        Film updated = FilmMapper.toEntity(dto);
        updated.setId(id);
        return FilmMapper.toDto(repository.save(updated));
    }

    public FilmDto getById(long id) {
        Film film = repository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Film not found: id=" + id));
        return FilmMapper.toDto(film);
    }

    public List<FilmDto> getAll() {
        return repository.findAll().stream().map(FilmMapper::toDto).toList();
    }

    public void delete(long id) {
        repository.findById(id).orElseThrow(() -> new EntityNotFoundException("Film not found: id=" + id));
        repository.deleteById(id);
    }

    private void validate(FilmDto dto) {
        if (dto.type() == null) {
            throw new ValidationException("Film type is required");
        }
        if (dto.title() == null || dto.title().isBlank()) {
            throw new ValidationException("Film title must not be blank");
        }
        if (dto.durationMinutes() == null || dto.durationMinutes() <= 0) {
            throw new ValidationException("Film durationMinutes must be positive");
        }
        switch (dto.type()) {
            case FEATURE -> {
                if (dto.genre() == null || dto.genre().isBlank() || dto.ageRating() == null) {
                    throw new ValidationException("Feature film requires genre and ageRating");
                }
            }
            case DOCUMENTARY -> {
                if (dto.topic() == null || dto.topic().isBlank() || dto.releaseYear() == null) {
                    throw new ValidationException("Documentary film requires topic and releaseYear");
                }
            }
            case SHORT -> {
                if (dto.rating() == null || dto.rating().compareTo(BigDecimal.ZERO) < 0) {
                    throw new ValidationException("Short film requires non-negative rating");
                }
            }
        }
    }
}
