package com.cinema.repository.jdbc;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;

import javax.sql.DataSource;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.Statement;

public abstract class JdbcTestSupport {

    protected static DataSource dataSource;

    @BeforeAll
    static void initDatabase() throws Exception {
        if (dataSource != null) {
            return;
        }
        Path databaseFile = Files.createTempFile("cinema-test-", ".db");
        databaseFile.toFile().deleteOnExit();
        dataSource = DataSourceFactory.create("jdbc:sqlite:" + databaseFile.toAbsolutePath());
        SchemaInitializer.apply(dataSource);
    }

    @AfterEach
    void cleanTables() throws Exception {
        try (Connection connection = dataSource.getConnection();
             Statement statement = connection.createStatement()) {
            statement.executeUpdate("DELETE FROM screenings");
            statement.executeUpdate("DELETE FROM feature_films");
            statement.executeUpdate("DELETE FROM documentary_films");
            statement.executeUpdate("DELETE FROM short_films");
            statement.executeUpdate("DELETE FROM films");
            statement.executeUpdate("DELETE FROM halls");
            statement.executeUpdate("DELETE FROM sqlite_sequence");
        }
    }
}
