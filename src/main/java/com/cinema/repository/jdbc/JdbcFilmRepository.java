package com.cinema.repository.jdbc;

import com.cinema.model.DocumentaryFilm;
import com.cinema.model.FeatureFilm;
import com.cinema.model.Film;
import com.cinema.model.FilmType;
import com.cinema.model.ShortFilm;
import com.cinema.repository.FilmRepository;

import javax.sql.DataSource;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class JdbcFilmRepository implements FilmRepository {
    private final DataSource dataSource;

    public JdbcFilmRepository(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public Film save(Film film) {
        try (Connection connection = dataSource.getConnection()) {
            connection.setAutoCommit(false);
            try {
                if (film.getId() == null) {
                    insert(connection, film);
                } else {
                    update(connection, film);
                }
                connection.commit();
            } catch (SQLException e) {
                connection.rollback();
                throw e;
            } finally {
                connection.setAutoCommit(true);
            }
        } catch (SQLException e) {
            throw SqlErrors.translate(e, "Failed to save film");
        }
        return film;
    }

    private void insert(Connection connection, Film film) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "INSERT INTO films (type, title, duration_minutes) VALUES (?, ?, ?) RETURNING id")) {
            statement.setString(1, film.getType().name());
            statement.setString(2, film.getTitle());
            statement.setInt(3, film.getDurationMinutes());
            try (ResultSet resultSet = statement.executeQuery()) {
                resultSet.next();
                film.setId(resultSet.getLong("id"));
            }
        }
        insertSubtype(connection, film);
    }

    private void update(Connection connection, Film film) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "UPDATE films SET title = ?, duration_minutes = ? WHERE id = ?")) {
            statement.setString(1, film.getTitle());
            statement.setInt(2, film.getDurationMinutes());
            statement.setLong(3, film.getId());
            statement.executeUpdate();
        }
        updateSubtype(connection, film);
    }

    private void insertSubtype(Connection connection, Film film) throws SQLException {
        if (film instanceof FeatureFilm f) {
            try (PreparedStatement statement = connection.prepareStatement(
                    "INSERT INTO feature_films (film_id, genre, age_rating) VALUES (?, ?, ?)")) {
                statement.setLong(1, f.getId());
                statement.setString(2, f.getGenre());
                statement.setInt(3, f.getAgeRating());
                statement.executeUpdate();
            }
        } else if (film instanceof DocumentaryFilm d) {
            try (PreparedStatement statement = connection.prepareStatement(
                    "INSERT INTO documentary_films (film_id, topic, release_year) VALUES (?, ?, ?)")) {
                statement.setLong(1, d.getId());
                statement.setString(2, d.getTopic());
                statement.setInt(3, d.getReleaseYear());
                statement.executeUpdate();
            }
        } else if (film instanceof ShortFilm s) {
            try (PreparedStatement statement = connection.prepareStatement(
                    "INSERT INTO short_films (film_id, rating) VALUES (?, ?)")) {
                statement.setLong(1, s.getId());
                statement.setBigDecimal(2, s.getRating());
                statement.executeUpdate();
            }
        }
    }

    private void updateSubtype(Connection connection, Film film) throws SQLException {
        if (film instanceof FeatureFilm f) {
            try (PreparedStatement statement = connection.prepareStatement(
                    "UPDATE feature_films SET genre = ?, age_rating = ? WHERE film_id = ?")) {
                statement.setString(1, f.getGenre());
                statement.setInt(2, f.getAgeRating());
                statement.setLong(3, f.getId());
                statement.executeUpdate();
            }
        } else if (film instanceof DocumentaryFilm d) {
            try (PreparedStatement statement = connection.prepareStatement(
                    "UPDATE documentary_films SET topic = ?, release_year = ? WHERE film_id = ?")) {
                statement.setString(1, d.getTopic());
                statement.setInt(2, d.getReleaseYear());
                statement.setLong(3, d.getId());
                statement.executeUpdate();
            }
        } else if (film instanceof ShortFilm s) {
            try (PreparedStatement statement = connection.prepareStatement(
                    "UPDATE short_films SET rating = ? WHERE film_id = ?")) {
                statement.setBigDecimal(1, s.getRating());
                statement.setLong(2, s.getId());
                statement.executeUpdate();
            }
        }
    }

    @Override
    public Optional<Film> findById(long id) {
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     "SELECT id, type, title, duration_minutes FROM films WHERE id = ?")) {
            statement.setLong(1, id);
            try (ResultSet resultSet = statement.executeQuery()) {
                if (!resultSet.next()) {
                    return Optional.empty();
                }
                return Optional.of(loadWithSubtype(connection, resultSet));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to find film", e);
        }
    }

    @Override
    public List<Film> findAll() {
        return runQuery("SELECT id, type, title, duration_minutes FROM films ORDER BY id", null);
    }

    @Override
    public List<Film> findByType(FilmType type) {
        return runQuery("SELECT id, type, title, duration_minutes FROM films WHERE type = ? ORDER BY id", type.name());
    }

    private List<Film> runQuery(String sql, String typeParam) {
        List<Film> result = new ArrayList<>();
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            if (typeParam != null) {
                statement.setString(1, typeParam);
            }
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    result.add(loadWithSubtype(connection, resultSet));
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to query films", e);
        }
        return result;
    }

    private Film loadWithSubtype(Connection connection, ResultSet baseRow) throws SQLException {
        long id = baseRow.getLong("id");
        FilmType type = FilmType.valueOf(baseRow.getString("type"));
        String title = baseRow.getString("title");
        int durationMinutes = baseRow.getInt("duration_minutes");

        Film film = switch (type) {
            case FEATURE -> {
                try (PreparedStatement statement = connection.prepareStatement(
                        "SELECT genre, age_rating FROM feature_films WHERE film_id = ?")) {
                    statement.setLong(1, id);
                    try (ResultSet subRow = statement.executeQuery()) {
                        subRow.next();
                        yield new FeatureFilm(title, durationMinutes, subRow.getString("genre"), subRow.getInt("age_rating"));
                    }
                }
            }
            case DOCUMENTARY -> {
                try (PreparedStatement statement = connection.prepareStatement(
                        "SELECT topic, release_year FROM documentary_films WHERE film_id = ?")) {
                    statement.setLong(1, id);
                    try (ResultSet subRow = statement.executeQuery()) {
                        subRow.next();
                        yield new DocumentaryFilm(title, durationMinutes, subRow.getString("topic"), subRow.getInt("release_year"));
                    }
                }
            }
            case SHORT -> {
                try (PreparedStatement statement = connection.prepareStatement(
                        "SELECT rating FROM short_films WHERE film_id = ?")) {
                    statement.setLong(1, id);
                    try (ResultSet subRow = statement.executeQuery()) {
                        subRow.next();
                        BigDecimal rating = subRow.getBigDecimal("rating");
                        yield new ShortFilm(title, durationMinutes, rating);
                    }
                }
            }
        };
        film.setId(id);
        return film;
    }

    @Override
    public void deleteById(long id) {
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement("DELETE FROM films WHERE id = ?")) {
            statement.setLong(1, id);
            statement.executeUpdate();
        } catch (SQLException e) {
            throw SqlErrors.translate(e, "Failed to delete film");
        }
    }
}
