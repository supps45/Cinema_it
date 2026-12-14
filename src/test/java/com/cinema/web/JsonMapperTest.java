package com.cinema.web;

import org.junit.jupiter.api.Test;
import com.cinema.dto.HallDto;
import com.cinema.exception.ValidationException;

import static org.junit.jupiter.api.Assertions.assertThrows;

class JsonMapperTest {

    @Test
    void fromJsonRejectsLiteralNullBody() {
        assertThrows(ValidationException.class, () -> JsonMapper.fromJson("null", HallDto.class));
    }
}
