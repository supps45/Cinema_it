package com.cinema.repository.jdbc;

import org.junit.jupiter.api.Test;
import com.cinema.model.Hall;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SchemaInitializerTest {

    @Test
    void appliesSchemaIdempotently() throws Exception {
        Path databaseFile = Files.createTempFile("cinema-schema-", ".db");
        databaseFile.toFile().deleteOnExit();
        var dataSource = DataSourceFactory.create("jdbc:sqlite:" + databaseFile.toAbsolutePath());

        SchemaInitializer.apply(dataSource);
        SchemaInitializer.apply(dataSource);

        JdbcHallRepository repository = new JdbcHallRepository(dataSource);
        Hall saved = repository.save(new Hall("Main Hall"));
        assertEquals("Main Hall", repository.findById(saved.getId()).orElseThrow().getName());
        try (Connection connection = dataSource.getConnection();
             Statement statement = connection.createStatement();
             ResultSet tables = statement.executeQuery(
                     "SELECT name FROM sqlite_master WHERE type = 'table' AND name = 'screenings'")) {
            assertTrue(tables.next());
        }
    }
}
