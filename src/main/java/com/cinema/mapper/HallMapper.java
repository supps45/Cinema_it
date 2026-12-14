package com.cinema.mapper;

import com.cinema.dto.HallDto;
import com.cinema.model.Hall;

public final class HallMapper {
    private HallMapper() {
    }

    public static HallDto toDto(Hall hall) {
        return new HallDto(hall.getId(), hall.getName());
    }

    public static Hall toEntity(HallDto dto) {
        Hall hall = new Hall(dto.name());
        hall.setId(dto.id());
        return hall;
    }
}
