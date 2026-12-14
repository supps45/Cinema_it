package com.cinema.service;

import com.cinema.dto.ScreeningDto;
import com.cinema.exception.EntityNotFoundException;
import com.cinema.exception.ValidationException;
import com.cinema.mapper.ScreeningMapper;
import com.cinema.model.Film;
import com.cinema.model.FilmType;
import com.cinema.model.Hall;
import com.cinema.model.Screening;
import com.cinema.repository.FilmRepository;
import com.cinema.repository.HallRepository;
import com.cinema.repository.ScreeningRepository;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public final class ScreeningService {
    private final ScreeningRepository screeningRepository;
    private final HallRepository hallRepository;
    private final FilmRepository filmRepository;

    public ScreeningService(ScreeningRepository screeningRepository,
                            HallRepository hallRepository,
                            FilmRepository filmRepository) {
        this.screeningRepository = screeningRepository;
        this.hallRepository = hallRepository;
        this.filmRepository = filmRepository;
    }

    public ScreeningDto create(ScreeningDto dto) {
        validate(dto);
        Hall hall = resolveHall(dto.hallId());
        Film film = resolveFilm(dto.filmId());
        Screening screening = new Screening(dto.startsAt(), dto.ticketPrice(), hall, film);
        return ScreeningMapper.toDto(screeningRepository.save(screening));
    }

    public ScreeningDto update(long id, ScreeningDto dto) {
        Screening screening = screeningRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Screening not found: id=" + id));
        validate(dto);
        screening.setStartsAt(dto.startsAt());
        screening.setTicketPrice(dto.ticketPrice());
        screening.setHall(resolveHall(dto.hallId()));
        screening.setFilm(resolveFilm(dto.filmId()));
        return ScreeningMapper.toDto(screeningRepository.save(screening));
    }

    public ScreeningDto getById(long id) {
        Screening screening = screeningRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Screening not found: id=" + id));
        return ScreeningMapper.toDto(screening);
    }

    public List<ScreeningDto> getAll() {
        return screeningRepository.findAll().stream().map(ScreeningMapper::toDto).toList();
    }

    public List<ScreeningDto> getByHall(long hallId) {
        return screeningRepository.findByHallId(hallId).stream().map(ScreeningMapper::toDto).toList();
    }

    public List<ScreeningDto> getByFilmType(FilmType type) {
        return screeningRepository.findByFilmType(type).stream().map(ScreeningMapper::toDto).toList();
    }

    public void delete(long id) {
        screeningRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Screening not found: id=" + id));
        screeningRepository.deleteById(id);
    }

    private void validate(ScreeningDto dto) {
        if (dto.startsAt() == null) {
            throw new ValidationException("Screening startsAt is required");
        }
        if (dto.startsAt().isBefore(LocalDateTime.now())) {
            throw new ValidationException("Screening startsAt must not be in the past");
        }
        if (dto.ticketPrice() == null || dto.ticketPrice().compareTo(BigDecimal.ZERO) < 0) {
            throw new ValidationException("Screening ticketPrice must be zero or positive");
        }
    }

    private Hall resolveHall(Long hallId) {
        if (hallId == null) {
            throw new ValidationException("Screening hallId is required");
        }
        return hallRepository.findById(hallId)
                .orElseThrow(() -> new EntityNotFoundException("Hall not found: id=" + hallId));
    }

    private Film resolveFilm(Long filmId) {
        if (filmId == null) {
            throw new ValidationException("Screening filmId is required");
        }
        return filmRepository.findById(filmId)
                .orElseThrow(() -> new EntityNotFoundException("Film not found: id=" + filmId));
    }
}
