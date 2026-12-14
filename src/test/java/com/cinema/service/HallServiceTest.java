package com.cinema.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import com.cinema.dto.HallDto;
import com.cinema.exception.EntityNotFoundException;
import com.cinema.exception.ValidationException;
import com.cinema.model.Hall;
import com.cinema.repository.HallRepository;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class HallServiceTest {

    @Mock
    private HallRepository repository;

    @Test
    void createRejectsBlankName() {
        HallService service = new HallService(repository);
        assertThrows(ValidationException.class, () -> service.create("   "));
    }

    @Test
    void createSavesAndReturnsDto() {
        when(repository.save(any(Hall.class))).thenAnswer(invocation -> {
            Hall hall = invocation.getArgument(0);
            hall.setId(1L);
            return hall;
        });

        HallService service = new HallService(repository);
        HallDto dto = service.create("Main Hall");

        assertEquals(1L, dto.id());
        assertEquals("Main Hall", dto.name());
    }

    @Test
    void updateFailsWhenHallDoesNotExist() {
        when(repository.findById(1L)).thenReturn(Optional.empty());

        HallService service = new HallService(repository);

        assertThrows(EntityNotFoundException.class, () -> service.update(1L, "VIP Hall"));
    }

    @Test
    void updateRejectsBlankName() {
        Hall hall = new Hall("Main Hall");
        hall.setId(1L);
        when(repository.findById(1L)).thenReturn(Optional.of(hall));

        HallService service = new HallService(repository);

        assertThrows(ValidationException.class, () -> service.update(1L, "   "));
    }

    @Test
    void updateSavesAndReturnsDto() {
        Hall hall = new Hall("Main Hall");
        hall.setId(1L);
        when(repository.findById(1L)).thenReturn(Optional.of(hall));
        when(repository.save(any(Hall.class))).thenAnswer(invocation -> invocation.getArgument(0));

        HallService service = new HallService(repository);
        HallDto updated = service.update(1L, "VIP Hall");

        assertEquals(1L, updated.id());
        assertEquals("VIP Hall", updated.name());
    }
}
